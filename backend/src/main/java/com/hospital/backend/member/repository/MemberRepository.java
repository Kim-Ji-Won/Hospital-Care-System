package com.hospital.backend.member.repository;

import com.hospital.backend.member.dto.DepartmentView;
import com.hospital.backend.member.dto.LoginUser;
import com.hospital.backend.member.dto.PatientDetail.CurrentAdmission;
import com.hospital.backend.member.dto.PatientDetail.LastEncounter;
import com.hospital.backend.member.dto.PatientDetail.NextReservation;
import com.hospital.backend.member.dto.PatientProfile;
import com.hospital.backend.member.dto.SignupRequest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class MemberRepository {
    private static final String PATIENT_USER = """
            SELECT '환자' AS role, patient_id, NULL AS staff_id, login_id, name,
                   NULL AS position, NULL AS department_code,
                   NULL AS department_name
            FROM patient
            """;
    private static final String STAFF_USER = """
            SELECT s.job_type AS role, NULL AS patient_id, s.staff_id, s.login_id, s.name,
                   s.position, s.department_code, d.name AS department_name
            FROM staff s LEFT JOIN department d ON d.department_code = s.department_code
            """;

    private final JdbcClient jdbc;

    public MemberRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public record Account(LoginUser user, String passwordHash) {}

    public Optional<Account> findPatientAccount(String loginId) {
        return jdbc.sql("SELECT patient_id FROM patient WHERE login_id = ?").param(loginId)
                .query(Integer.class).optional()
                .flatMap(id -> findPatientUser(id).map(u -> new Account(u, passwordHash("patient", "patient_id", id))));
    }

    public Optional<Account> findStaffAccount(String loginId) {
        return jdbc.sql("SELECT staff_id FROM staff WHERE login_id = ?").param(loginId)
                .query(Integer.class).optional()
                .flatMap(id -> findStaffUser(id).map(u -> new Account(u, passwordHash("staff", "staff_id", id))));
    }

    // table, idColumn은 위 두 메서드의 상수만 들어온다
    private String passwordHash(String table, String idColumn, int id) {
        return jdbc.sql("SELECT password_hash FROM " + table + " WHERE " + idColumn + " = ?")
                .param(id).query(String.class).single();
    }

    public Optional<LoginUser> findPatientUser(int patientId) {
        return jdbc.sql(PATIENT_USER + " WHERE patient_id = ?").param(patientId).query(LoginUser.class).optional();
    }

    public Optional<LoginUser> findStaffUser(int staffId) {
        return jdbc.sql(STAFF_USER + " WHERE s.staff_id = ?").param(staffId).query(LoginUser.class).optional();
    }

    public boolean existsSamePerson(SignupRequest r) {
        // 하이픈 유무만 다른 번호도 같은 사람으로 본다
        return jdbc.sql("""
                SELECT COUNT(*) FROM patient
                WHERE name = ? AND birth_date = ? AND REPLACE(phone, '-', '') = REPLACE(?, '-', '')""")
                .params(r.name(), r.birthDate(), r.phone()).query(Integer.class).single() > 0;
    }

    public boolean existsPatientLoginId(String loginId) {
        return jdbc.sql("SELECT COUNT(*) FROM patient WHERE login_id = ?")
                .param(loginId).query(Integer.class).single() > 0;
    }

    /** 주소·혈액형은 NULL로 둔다. 새 환자번호를 돌려준다. */
    public int insertPatient(SignupRequest r, String passwordHash) {
        var keys = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO patient (name, birth_date, gender, phone, login_id, password_hash)
                VALUES (?, ?, ?, ?, ?, ?)
                """).params(r.name(), r.birthDate(), r.gender(), r.phone(), r.loginId(), passwordHash)
                .update(keys, "patient_id");
        return keys.getKey().intValue();
    }

    public Optional<PatientProfile> findProfile(int patientId) {
        return jdbc.sql("""
                SELECT patient_id, name, birth_date, gender, phone, address, blood_type, login_id
                FROM patient WHERE patient_id = ?
                """).param(patientId).query(PatientProfile.class).optional();
    }

    public Optional<LastEncounter> findLastEncounter(int patientId) {
        return jdbc.sql("""
                SELECT e.encounter_id, e.encounter_at, e.encounter_type, d.name AS department_name,
                       (SELECT ds.name FROM diagnosis dg JOIN disease ds ON ds.disease_code = dg.disease_code
                        WHERE dg.encounter_id = e.encounter_id AND dg.is_primary = 'Y' LIMIT 1) AS primary_disease_name
                FROM encounter e
                JOIN staff s ON s.staff_id = e.doctor_id
                LEFT JOIN department d ON d.department_code = s.department_code
                WHERE e.patient_id = ?
                ORDER BY e.encounter_at DESC, e.encounter_id DESC LIMIT 1
                """).param(patientId).query(LastEncounter.class).optional();
    }

    public Optional<NextReservation> findNextReservation(int patientId, LocalDateTime now) {
        return jdbc.sql("""
                SELECT r.reservation_id, r.appointment_at, d.name AS department_name, s.name AS doctor_name
                FROM reservation r
                JOIN schedule sc ON sc.schedule_id = r.schedule_id
                JOIN staff s ON s.staff_id = sc.doctor_id
                LEFT JOIN department d ON d.department_code = s.department_code
                WHERE r.patient_id = ? AND r.status = '예약' AND r.appointment_at > ?
                ORDER BY r.appointment_at LIMIT 1
                """).params(patientId, now).query(NextReservation.class).optional();
    }

    /** 입원에는 환자번호가 없어 결정진료번호 → 진료.환자번호로 찾는다. */
    public Optional<CurrentAdmission> findCurrentAdmission(int patientId) {
        return jdbc.sql("""
                SELECT a.admission_id, a.room_no, rm.ward, a.admitted_at
                FROM admission a
                JOIN encounter e ON e.encounter_id = a.decision_encounter_id
                JOIN room rm ON rm.room_no = a.room_no
                WHERE e.patient_id = ? AND a.discharged_at IS NULL
                ORDER BY a.admitted_at DESC LIMIT 1
                """).param(patientId).query(CurrentAdmission.class).optional();
    }

    public List<DepartmentView> findDepartments() {
        return jdbc.sql("""
                SELECT d.department_code, d.name, d.location, d.phone,
                       (SELECT COUNT(*) FROM staff s WHERE s.department_code = d.department_code) AS staff_count
                FROM department d ORDER BY d.name
                """).query(DepartmentView.class).list();
    }
}
