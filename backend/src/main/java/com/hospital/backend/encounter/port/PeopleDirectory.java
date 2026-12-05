package com.hospital.backend.encounter.port;

import com.hospital.backend.encounter.dto.PatientSummary;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 환자·의료진·진료과 조회 (docs/api/README.md 6장 '환자 요약', '로그인 사용자 확인'). 구현: 배성진님(회원).
 * 화면에 보여 줄 이름과 4-1의 진료과 필터에 쓴다.
 */
public interface PeopleDirectory {
    Map<Integer, PatientSummary> patients(Collection<Integer> patientIds);

    Map<Integer, StaffInfo> staff(Collection<Integer> staffIds);

    /** 그 직원의 진료과 코드. 원무는 empty. */
    Optional<String> departmentOf(int staffId);

    /** 그 진료과에 속한 의료진 번호. */
    List<Integer> staffIdsInDepartment(String departmentCode);

    record StaffInfo(int staffId, String name, String departmentCode, String departmentName) {}
}
