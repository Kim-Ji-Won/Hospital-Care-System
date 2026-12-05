package com.hospital.backend.encounter.port.interim;

import com.hospital.backend.encounter.dto.PatientSummary;
import com.hospital.backend.encounter.port.PeopleDirectory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * 임시 구현. 배성진님의 회원 서비스가 생기면 그쪽 구현으로 바꾸고 이 클래스는 지운다.
 * patient·staff·department 테이블을 읽기만 한다.
 */
@Component
public class InterimPeopleDirectory implements PeopleDirectory {
    private final JdbcClient jdbc;

    public InterimPeopleDirectory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<Integer, PatientSummary> patients(Collection<Integer> patientIds) {
        Map<Integer, PatientSummary> result = new HashMap<>();
        if (patientIds.isEmpty()) return result;
        jdbc.sql("SELECT patient_id, name, birth_date, gender FROM patient WHERE patient_id IN (:ids)")
                .param("ids", patientIds)
                .query((rs, row) -> new PatientSummary(rs.getInt("patient_id"), rs.getString("name"),
                        rs.getObject("birth_date", LocalDate.class), rs.getString("gender")))
                .list().forEach(p -> result.put(p.patientId(), p));
        return result;
    }

    @Override
    public Map<Integer, StaffInfo> staff(Collection<Integer> staffIds) {
        Map<Integer, StaffInfo> result = new HashMap<>();
        if (staffIds.isEmpty()) return result;
        jdbc.sql("""
                SELECT s.staff_id, s.name, s.department_code, d.name AS department_name
                FROM staff s LEFT JOIN department d ON d.department_code = s.department_code
                WHERE s.staff_id IN (:ids)
                """).param("ids", staffIds)
                .query((rs, row) -> new StaffInfo(rs.getInt("staff_id"), rs.getString("name"),
                        rs.getString("department_code"), rs.getString("department_name")))
                .list().forEach(s -> result.put(s.staffId(), s));
        return result;
    }

    @Override
    public Optional<String> departmentOf(int staffId) {
        return jdbc.sql("SELECT department_code FROM staff WHERE staff_id = ?").param(staffId)
                .query(String.class).list().stream().filter(Objects::nonNull).findFirst();
    }

    @Override
    public List<Integer> staffIdsInDepartment(String departmentCode) {
        return jdbc.sql("SELECT staff_id FROM staff WHERE department_code = ?").param(departmentCode)
                .query(Integer.class).list();
    }
}
