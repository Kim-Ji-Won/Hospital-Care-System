package com.hospital.backend.reservation.repository;

import com.hospital.backend.reservation.dto.ReservationDtos.*;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public class ReservationRepository {
    // 예약에는 의사번호가 없다. 예약 → 진료일정 → 의료진 → 진료과로 찾는다
    private static final String JOINS = """
            FROM reservation r
            JOIN schedule sc ON sc.schedule_id = r.schedule_id
            JOIN staff s ON s.staff_id = sc.doctor_id
            LEFT JOIN department d ON d.department_code = s.department_code
            LEFT JOIN encounter e ON e.reservation_id = r.reservation_id AND r.status = '완료'
            """;
    private static final String MY_RESERVATION = """
            SELECT r.reservation_id, r.appointment_at, r.status, r.symptom_note, r.created_at,
                   s.department_code, d.name AS department_name, d.location AS department_location,
                   s.staff_id AS doctor_id, s.name AS doctor_name, e.encounter_id
            """ + JOINS;
    private static final String ITEM = """
            SELECT r.reservation_id, r.appointment_at, r.status, r.symptom_note,
                   p.patient_id, p.name AS patient_name, p.birth_date, p.gender, r.schedule_id,
                   s.staff_id AS doctor_id, s.name AS doctor_name, s.department_code, d.name AS department_name,
                   e.encounter_id
            """ + JOINS + " JOIN patient p ON p.patient_id = r.patient_id ";

    private final JdbcClient jdbc;

    public ReservationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record Schedule(int scheduleId, String dayOfWeek, LocalTime startTime, LocalTime endTime, int slotMinutes) {}

    public record Booked(int scheduleId, LocalDateTime appointmentAt) {}

    public record DayOff(int scheduleId, LocalDate offDate) {}

    public boolean departmentExists(String departmentCode) {
        return jdbc.sql("SELECT COUNT(*) FROM department WHERE department_code = ?")
                .param(departmentCode).query(Integer.class).single() > 0;
    }

    public List<Schedule> doctorSchedules(String departmentCode) {
        return jdbc.sql("""
                SELECT sc.schedule_id, sc.day_of_week, sc.start_time, sc.end_time, sc.slot_minutes
                FROM schedule sc JOIN staff s ON s.staff_id = sc.doctor_id
                WHERE s.department_code = ? AND s.job_type = '의사'
                """).param(departmentCode).query(Schedule.class).list();
    }

    /** [from, to) 사이 그 진료과 일정의 '취소' 아닌 예약. */
    public List<Booked> booked(String departmentCode, LocalDate from, LocalDate to) {
        return jdbc.sql("""
                SELECT r.schedule_id, r.appointment_at
                FROM reservation r JOIN schedule sc ON sc.schedule_id = r.schedule_id
                JOIN staff s ON s.staff_id = sc.doctor_id
                WHERE s.department_code = ? AND r.status <> '취소' AND r.appointment_at >= ? AND r.appointment_at < ?
                """).params(departmentCode, from.atStartOfDay(), to.atStartOfDay()).query(Booked.class).list();
    }

    public List<DayOff> dayOffs(String departmentCode, LocalDate from, LocalDate to) {
        return jdbc.sql("""
                SELECT o.schedule_id, o.off_date
                FROM day_off o JOIN schedule sc ON sc.schedule_id = o.schedule_id
                JOIN staff s ON s.staff_id = sc.doctor_id
                WHERE s.department_code = ? AND o.off_date >= ? AND o.off_date < ?
                """).params(departmentCode, from, to).query(DayOff.class).list();
    }

    /** 이 환자가 [from, to)에 가진 '취소' 아닌 예약 일시 (진료과 무관). */
    public List<LocalDateTime> patientTimes(int patientId, LocalDate from, LocalDate to) {
        return jdbc.sql("""
                SELECT appointment_at FROM reservation
                WHERE patient_id = ? AND status <> '취소' AND appointment_at >= ? AND appointment_at < ?
                """).params(patientId, from.atStartOfDay(), to.atStartOfDay()).query(LocalDateTime.class).list();
    }

    /** UNIQUE 위반이면 DuplicateKeyException. */
    public int insert(int patientId, int scheduleId, LocalDateTime appointmentAt, String symptomNote, LocalDateTime now) {
        var keys = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO reservation (patient_id, schedule_id, appointment_at, status, created_at, symptom_note)
                VALUES (?, ?, ?, '예약', ?, ?)
                """).params(patientId, scheduleId, appointmentAt, now, symptomNote).update(keys, "reservation_id");
        return keys.getKey().intValue();
    }

    public Optional<MyReservation> findMine(int reservationId) {
        return jdbc.sql(MY_RESERVATION + " WHERE r.reservation_id = ?").param(reservationId)
                .query(MyReservation.class).optional();
    }

    public List<MyReservation> listMine(int patientId) {
        return jdbc.sql(MY_RESERVATION + " WHERE r.patient_id = ? ORDER BY r.appointment_at DESC, r.reservation_id DESC")
                .param(patientId).query(MyReservation.class).list();
    }

    public Optional<ReservationItem> findItem(int reservationId) {
        return jdbc.sql(ITEM + " WHERE r.reservation_id = ?").param(reservationId)
                .query(ReservationRepository::item).optional();
    }

    /** doctorId가 있으면 그 의사 일정만, 없으면 departmentCode 진료과 전체. '취소'는 뺀다. */
    public List<ReservationItem> listItems(LocalDate date, Integer doctorId, String departmentCode) {
        return jdbc.sql(ITEM + """
                 WHERE r.status <> '취소' AND r.appointment_at >= ? AND r.appointment_at < ?
                   AND (sc.doctor_id = ? OR (? IS NULL AND s.department_code = ?))
                 ORDER BY r.appointment_at, r.reservation_id
                """).params(date.atStartOfDay(), date.plusDays(1).atStartOfDay(), doctorId, doctorId, departmentCode)
                .query(ReservationRepository::item).list();
    }

    public List<DayOffView> listDayOffs(LocalDate date, Integer doctorId, String departmentCode) {
        return jdbc.sql("""
                SELECT o.day_off_id, o.schedule_id, o.off_date, o.reason, s.staff_id AS doctor_id,
                       s.name AS doctor_name, sc.day_of_week, sc.start_time, sc.end_time
                FROM day_off o JOIN schedule sc ON sc.schedule_id = o.schedule_id
                JOIN staff s ON s.staff_id = sc.doctor_id
                WHERE o.off_date = ? AND (sc.doctor_id = ? OR (? IS NULL AND s.department_code = ?))
                ORDER BY sc.start_time, o.day_off_id
                """).params(date, doctorId, doctorId, departmentCode).query(DayOffView.class).list();
    }

    /** 상태가 from일 때만 to로 바꾼다. 바뀐 행 수(0 또는 1). */
    public int changeStatus(int reservationId, String from, String to) {
        return jdbc.sql("UPDATE reservation SET status = ? WHERE reservation_id = ? AND status = ?")
                .params(to, reservationId, from).update();
    }

    private static ReservationItem item(ResultSet rs, int row) throws SQLException {
        var patient = new PatientSummary(rs.getInt("patient_id"), rs.getString("patient_name"),
                rs.getObject("birth_date", LocalDate.class), rs.getString("gender"));
        return new ReservationItem(rs.getInt("reservation_id"), rs.getObject("appointment_at", LocalDateTime.class),
                rs.getString("status"), rs.getString("symptom_note"), patient, rs.getInt("schedule_id"),
                rs.getInt("doctor_id"), rs.getString("doctor_name"), rs.getString("department_code"),
                rs.getString("department_name"), rs.getObject("encounter_id", Integer.class));
    }
}
