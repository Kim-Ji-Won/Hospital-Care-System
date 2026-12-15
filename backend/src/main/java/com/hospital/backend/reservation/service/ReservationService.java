package com.hospital.backend.reservation.service;

import com.hospital.backend.global.auth.SessionUser;
import com.hospital.backend.global.error.ApiException;
import com.hospital.backend.reservation.dto.ReservationDtos.*;
import com.hospital.backend.reservation.repository.ReservationRepository;
import com.hospital.backend.reservation.repository.ReservationRepository.Booked;
import com.hospital.backend.reservation.repository.ReservationRepository.DayOff;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

@Service
public class ReservationService {
    private static final String DAYS = "월화수목금토일";

    private final ReservationRepository repo;
    private final Clock clock;

    public ReservationService(ReservationRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    // ---- 2-1, 2-2 ----

    public List<BookingDate> dates(String departmentCode, YearMonth month) {
        var from = month.atDay(1);
        var to = month.plusMonths(1).atDay(1);
        var now = now();
        var open = new HashSet<LocalDate>();
        freeSlots(departmentCode, from, to).forEach((at, free) -> {
            if (!free.isEmpty() && at.isAfter(now)) open.add(at.toLocalDate());
        });
        return from.datesUntil(to).map(d -> new BookingDate(d, open.contains(d))).toList();
    }

    public List<BookingSlot> slots(String departmentCode, LocalDate date, int patientId) {
        var now = now();
        var mine = new HashSet<>(repo.patientTimes(patientId, date, date.plusDays(1)));
        return freeSlots(departmentCode, date, date.plusDays(1)).entrySet().stream()
                .map(e -> new BookingSlot(e.getKey().toLocalTime(),
                        !e.getValue().isEmpty() && e.getKey().isAfter(now), mine.contains(e.getKey())))
                .toList();
    }

    // ---- 2-3 ----

    public MyReservation create(int patientId, CreateReservationRequest req) {
        var at = req.appointmentAt();
        if (!at.isAfter(now())) throw ApiException.invalid("appointmentAt", "지난 시각은 예약할 수 없습니다.");
        var date = at.toLocalDate();
        var free = freeSlots(req.departmentCode(), date, date.plusDays(1)).get(at);
        if (free == null) throw ApiException.invalid("appointmentAt", "진료 일정의 시간 칸에 맞지 않는 시각입니다.");
        if (repo.patientTimes(patientId, date, date.plusDays(1)).contains(at)) throw patientTimeConflict();

        var note = req.symptomNote() == null || req.symptomNote().isBlank() ? null : req.symptomNote().strip();
        var candidates = new ArrayList<>(free);
        Collections.shuffle(candidates);
        for (int scheduleId : candidates) {
            try {
                int id = repo.insert(patientId, scheduleId, at, note, now());
                return repo.findMine(id).orElseThrow();
            } catch (DuplicateKeyException e) {
                // (환자, 일시) 위반이면 끝, (일정, 일시) 위반이면 누가 먼저 잡은 것이니 다음 후보
                if (String.valueOf(e.getMessage()).toLowerCase().contains("uk_reservation_patient_at"))
                    throw patientTimeConflict();
            }
        }
        // 같은 환자의 중복 요청이 (일정, 일시) 위반으로 먼저 걸렸을 수 있다
        if (repo.patientTimes(patientId, date, date.plusDays(1)).contains(at)) throw patientTimeConflict();
        throw ApiException.conflict("SLOT_TAKEN", "그 시각의 예약이 모두 찼습니다. 다른 시각을 고르세요.");
    }

    // ---- 2-4 ----

    public List<MyReservation> mine(int patientId) {
        return repo.listMine(patientId);
    }

    // ---- 2-5, 2-6, 2-7 ----

    public DailyReservations daily(SessionUser user, LocalDate date) {
        var day = date != null ? date : now().toLocalDate();
        Integer doctorId = "의사".equals(user.role()) ? user.staffId() : null;
        return new DailyReservations(day, repo.listDayOffs(day, doctorId, user.departmentCode()),
                repo.listItems(day, doctorId, user.departmentCode()));
    }

    public ReservationItem item(int reservationId) {
        return repo.findItem(reservationId).orElseThrow(() -> ApiException.notFound("없는 예약번호입니다."));
    }

    public ReservationItem noShow(SessionUser user, int reservationId) {
        var item = item(reservationId);
        boolean mine = "의사".equals(user.role())
                ? Objects.equals(item.doctorId(), user.staffId())
                : user.departmentCode() != null && user.departmentCode().equals(item.departmentCode());
        if (!mine) throw ApiException.forbidden();
        if (!"예약".equals(item.status()) || repo.changeStatus(reservationId, "예약", "노쇼") == 0)
            throw invalidStatus();
        return item(reservationId);
    }

    // ---- 박지수(3-1 외래)가 부르는 기능 ----

    /** 진료용 예약 확인. 2-6과 같은 내용. 없으면 404. */
    public ReservationItem findForEncounter(int reservationId) {
        return item(reservationId);
    }

    /** 예약 완료 처리. 진료 저장 트랜잭션 안에서만 부른다 (진료 저장이 실패하면 함께 되돌림). */
    @Transactional(propagation = Propagation.MANDATORY)
    public void complete(int reservationId) {
        if (repo.changeStatus(reservationId, "예약", "완료") == 0) {
            item(reservationId); // 없으면 404
            throw invalidStatus();
        }
    }

    // ---- 슬롯 계산 (02-reservation.md "예약 슬롯 규칙") ----

    /** [from, to)의 모든 칸 → 그 칸이 빈 일정번호들. 휴진·예약된 일정은 빠지지만 칸 자체는 남는다. */
    private SortedMap<LocalDateTime, List<Integer>> freeSlots(String departmentCode, LocalDate from, LocalDate to) {
        if (departmentCode.isBlank()) throw ApiException.invalid("departmentCode", "필수값입니다.");
        if (!repo.departmentExists(departmentCode)) throw ApiException.notFound("없는 진료과코드입니다.");
        var schedules = repo.doctorSchedules(departmentCode);
        var offs = new HashSet<>(repo.dayOffs(departmentCode, from, to));
        var booked = new HashSet<>(repo.booked(departmentCode, from, to));
        var slots = new TreeMap<LocalDateTime, List<Integer>>();
        for (var d = from; d.isBefore(to); d = d.plusDays(1)) {
            var dow = String.valueOf(DAYS.charAt(d.getDayOfWeek().getValue() - 1));
            for (var s : schedules) {
                if (!s.dayOfWeek().equals(dow)) continue;
                boolean off = offs.contains(new DayOff(s.scheduleId(), d));
                int end = s.endTime().toSecondOfDay() / 60;
                // 분 단위 정수로 센다 (LocalTime은 자정을 넘으면 되돌아감)
                for (int m = s.startTime().toSecondOfDay() / 60; m < end; m += s.slotMinutes()) {
                    var at = d.atStartOfDay().plusMinutes(m);
                    var free = slots.computeIfAbsent(at, k -> new ArrayList<>());
                    if (!off && !booked.contains(new Booked(s.scheduleId(), at))) free.add(s.scheduleId());
                }
            }
        }
        return slots;
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock);
    }

    private static ApiException patientTimeConflict() {
        return ApiException.conflict("PATIENT_TIME_CONFLICT", "같은 일시에 이미 다른 예약이 있습니다.");
    }

    private static ApiException invalidStatus() {
        return ApiException.conflict("INVALID_STATUS", "예약 상태가 '예약'이 아닙니다.");
    }
}
