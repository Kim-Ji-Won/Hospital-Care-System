package com.hospital.backend.order.service;

import com.hospital.backend.encounter.common.ClinicalException;
import com.hospital.backend.encounter.common.ClinicalException.Field;
import com.hospital.backend.encounter.common.KoreanEnum;
import com.hospital.backend.encounter.port.PeopleDirectory;
import com.hospital.backend.order.dto.CompleteExamRequest;
import com.hospital.backend.order.dto.ExamView;
import com.hospital.backend.order.dto.MyExamView;
import com.hospital.backend.order.entity.Exam;
import com.hospital.backend.order.entity.ExamCategory;
import com.hospital.backend.order.entity.ExamStatus;
import com.hospital.backend.order.entity.ResultFlag;
import com.hospital.backend.order.repository.ExamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 4-1~4-4 검사 목록·시행·판독·내 결과. 검사 상태는 요청 → 시행 → 완료 순서로만 바뀐다. */
@Service
@Transactional(readOnly = true)
public class ExamService {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final BigDecimal MAX_RESULT = new BigDecimal("99999999.99");

    private final ExamRepository exams;
    private final PeopleDirectory people;

    public ExamService(ExamRepository exams, PeopleDirectory people) {
        this.exams = exams;
        this.people = people;
    }

    /** 4-1. 로그인한 의료진의 진료과에서(요청한 진료의 의사 진료과 기준) 요청된 검사. 요청일시 오름차순. */
    public List<ExamView> listForDepartment(int staffId, String status) {
        ExamStatus filter = null;
        if (status != null) {
            filter = KoreanEnum.find(ExamStatus.class, status)
                    .orElseThrow(() -> ClinicalException.invalid("status", "요청, 시행, 완료 중 하나를 입력하세요."));
        }
        var doctors = people.departmentOf(staffId).map(people::staffIdsInDepartment).orElse(List.of());
        if (doctors.isEmpty()) return List.of();
        var found = filter == null ? exams.findByRequestDoctors(doctors)
                : exams.findByRequestDoctorsAndStatus(doctors, filter);
        return toViews(found);
    }

    /** 4-2. '요청' → '시행', 시행일시는 지금. */
    @Transactional
    public ExamView perform(int examId) {
        if (exams.markPerformed(examId, ExamStatus.REQUESTED, ExamStatus.PERFORMED, now()) == 0) {
            find(examId); // 없으면 404
            throw ClinicalException.invalidStatus("'요청' 상태인 검사만 시행 처리할 수 있습니다.", null);
        }
        return toView(find(examId));
    }

    /** 4-3. '시행' → '완료'. 판독자는 로그인한 의사. */
    @Transactional
    public ExamView complete(int examId, int readerId, CompleteExamRequest request) {
        Exam exam = find(examId);
        String note = request.readingNote() == null ? null : request.readingNote().strip();
        ResultFlag flag = validateResult(exam.getItem().getCategory(), request, note);

        // 두 의사가 동시에 판독해도 '시행'에서 바꾼 한 요청만 성공한다.
        int updated = exams.markCompleted(examId, ExamStatus.PERFORMED, ExamStatus.COMPLETED,
                request.resultValue(), flag, note, readerId);
        if (updated == 0) {
            Exam current = find(examId);
            if (current.getStatus() == ExamStatus.COMPLETED) {
                String readerName = people.staff(List.of(current.getReaderId())).get(current.getReaderId()).name();
                throw ClinicalException.invalidStatus("이미 판독이 끝난 검사입니다.", Map.of("readerName", readerName));
            }
            throw ClinicalException.invalidStatus("'시행' 상태인 검사만 결과를 입력할 수 있습니다.", null);
        }
        return toView(find(examId));
    }

    /** 4-4. 로그인한 환자의 '완료' 검사만. 시행일시 내림차순. */
    public List<MyExamView> listCompletedForPatient(int patientId) {
        var found = exams.findByPatientAndStatus(patientId, ExamStatus.COMPLETED);
        var readers = people.staff(found.stream().map(Exam::getReaderId).distinct().toList());
        return found.stream().map(x -> new MyExamView(x.getId(), x.getItem().getCode(), x.getItem().getName(),
                x.getItem().getCategory().label(), x.getItem().getReferenceRange(), x.getItem().getUnit(),
                x.getResultValue(), label(x.getResultFlag()), x.getReadingNote(),
                readers.containsKey(x.getReaderId()) ? readers.get(x.getReaderId()).name() : null,
                x.getPerformedAt(), x.getEncounter().getId(), x.getEncounter().getEncounterAt())).toList();
    }

    private Exam find(int examId) {
        return exams.findDetail(examId).orElseThrow(() -> ClinicalException.notFound("없는 검사번호입니다."));
    }

    private ExamView toView(Exam exam) {
        return toViews(List.of(exam)).getFirst();
    }

    /** 환자·의사 이름은 회원 쪽에서 한 번에 모아 읽는다. */
    private List<ExamView> toViews(List<Exam> found) {
        Set<Integer> staffIds = new HashSet<>();
        found.forEach(x -> {
            staffIds.add(x.getEncounter().getDoctorId());
            if (x.getReaderId() != null) staffIds.add(x.getReaderId());
        });
        var patients = people.patients(found.stream().map(x -> x.getEncounter().getPatientId()).distinct().toList());
        var staff = people.staff(staffIds);
        return found.stream().map(x -> {
            var doctor = staff.get(x.getEncounter().getDoctorId());
            var reader = x.getReaderId() == null ? null : staff.get(x.getReaderId());
            return new ExamView(x.getId(), x.getStatus().label(), x.getItem().getCode(), x.getItem().getName(),
                    x.getItem().getCategory().label(), x.getItem().getReferenceRange(), x.getItem().getUnit(),
                    patients.get(x.getEncounter().getPatientId()), x.getEncounter().getId(),
                    x.getEncounter().getDoctorId(), doctor == null ? null : doctor.name(),
                    x.getRequestedAt(), x.getPerformedAt(), x.getResultValue(), label(x.getResultFlag()),
                    x.getReadingNote(), x.getReaderId(), reader == null ? null : reader.name());
        }).toList();
    }

    private static ResultFlag validateResult(ExamCategory category, CompleteExamRequest request, String note) {
        List<Field> fields = new ArrayList<>();
        ResultFlag flag = request.resultFlag() == null ? null
                : KoreanEnum.find(ResultFlag.class, request.resultFlag()).orElse(null);
        if (flag == null) {
            fields.add(new Field("resultFlag", "정상 또는 이상을 고르세요."));
        }
        if (note == null || note.isEmpty() || note.length() > 2000) {
            fields.add(new Field("readingNote", "판독소견을 1~2,000자로 입력하세요."));
        }
        BigDecimal value = request.resultValue();
        if (value != null) {
            if (category != ExamCategory.BLOOD) {
                fields.add(new Field("resultValue", "영상·기능 검사는 결과값을 넣지 않습니다."));
            } else if (value.stripTrailingZeros().scale() > 2 || value.abs().compareTo(MAX_RESULT) > 0) {
                fields.add(new Field("resultValue", "소수 둘째 자리까지, ±99,999,999.99 이내로 입력하세요."));
            }
        }
        if (!fields.isEmpty()) throw ClinicalException.invalid(fields);
        return flag;
    }

    private static String label(KoreanEnum value) {
        return value == null ? null : value.label();
    }

    private static LocalDateTime now() {
        return LocalDateTime.now(SEOUL).withNano(0);
    }
}
