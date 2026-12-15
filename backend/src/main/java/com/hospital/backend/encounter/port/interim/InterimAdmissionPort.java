package com.hospital.backend.encounter.port.interim;

import com.hospital.backend.encounter.port.AdmissionPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * 임시 구현. 김지원님의 입원 기능에 같은 조회가 생기면 그쪽 구현으로 바꾸고 이 클래스는 지운다.
 * admission 테이블은 읽기만 한다.
 */
@Component
public class InterimAdmissionPort implements AdmissionPort {
    private final JdbcClient jdbc;

    public InterimAdmissionPort(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ActiveAdmission> findActiveByPatient(int patientId) {
        return jdbc.sql("""
                SELECT a.admission_id, a.room_no FROM admission a
                JOIN encounter e ON e.encounter_id = a.decision_encounter_id
                WHERE e.patient_id = ? AND a.discharged_at IS NULL
                """).param(patientId)
                .query((rs, row) -> new ActiveAdmission(rs.getInt("admission_id"), rs.getInt("room_no"))).optional();
    }

    @Override
    public Optional<AdmissionInfo> find(int admissionId) {
        return jdbc.sql("""
                SELECT a.admission_id, e.patient_id, a.admitted_at, a.discharged_at FROM admission a
                JOIN encounter e ON e.encounter_id = a.decision_encounter_id
                WHERE a.admission_id = ?
                """).param(admissionId)
                .query((rs, row) -> new AdmissionInfo(rs.getInt("admission_id"), rs.getInt("patient_id"),
                        rs.getObject("admitted_at", LocalDateTime.class),
                        rs.getObject("discharged_at", LocalDateTime.class))).optional();
    }

    @Override
    public Set<Integer> decisionEncountersWithAdmission(Collection<Integer> encounterIds) {
        if (encounterIds.isEmpty()) return Set.of();
        return new HashSet<>(jdbc.sql("SELECT decision_encounter_id FROM admission WHERE decision_encounter_id IN (:ids)")
                .param("ids", encounterIds).query(Integer.class).list());
    }
}
