package com.hospital.backend.encounter.common;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Set;

/**
 * 세션의 로그인 사용자. 속성 이름은 docs/api/01-member.md(로그인 사용자 확인)를 따른다:
 * role, patientId(환자), staffId(의료진), departmentCode(의사·간호사).
 * 배성진님의 공통 로그인 확인 기능이 생기면 이 클래스 대신 그 기능을 쓴다.
 */
public record LoginUser(String role, Integer patientId, Integer staffId, String departmentCode) {
    public static final String PATIENT = "환자";
    public static final String DOCTOR = "의사";
    public static final String NURSE = "간호사";

    /** 로그인하지 않았으면 401, 허용한 role이 아니면 403. */
    public static LoginUser require(HttpServletRequest request, String... allowedRoles) {
        var session = request.getSession(false);
        if (session == null || !(session.getAttribute("role") instanceof String role)) {
            throw ClinicalException.unauthenticated();
        }
        if (!Set.of(allowedRoles).contains(role)) {
            throw ClinicalException.forbidden("이 기능을 쓸 권한이 없습니다.");
        }
        return new LoginUser(role,
                session.getAttribute("patientId") instanceof Integer p ? p : null,
                session.getAttribute("staffId") instanceof Integer s ? s : null,
                session.getAttribute("departmentCode") instanceof String d ? d : null);
    }

    public static LoginUser requireClinicalStaff(HttpServletRequest request) {
        return require(request, DOCTOR, NURSE);
    }
}
