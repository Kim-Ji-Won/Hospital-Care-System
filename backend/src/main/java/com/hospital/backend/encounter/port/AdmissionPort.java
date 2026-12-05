package com.hospital.backend.encounter.port;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;

/**
 * 입원 결정 → 재입원 막기, 회진 기록 → 입원 확인 연결 지점 (docs/api/README.md 6장). 구현: 김지원님(입원).
 */
public interface AdmissionPort {
    /** 환자가 지금 입원 중(퇴원 전)이면 그 입원. */
    Optional<ActiveAdmission> findActiveByPatient(int patientId);

    /** 회진할 입원. 환자번호는 결정 진료의 환자. 없으면 empty. */
    Optional<AdmissionInfo> find(int admissionId);

    /** 주어진 진료 중 입원의 결정진료로 연결된 것 (진료 상세의 admissionDecided 계산). */
    Set<Integer> decisionEncountersWithAdmission(Collection<Integer> encounterIds);

    record ActiveAdmission(int admissionId, int roomNo) {}

    record AdmissionInfo(int admissionId, int patientId, LocalDateTime admittedAt, LocalDateTime dischargedAt) {}
}
