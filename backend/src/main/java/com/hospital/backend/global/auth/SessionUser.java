package com.hospital.backend.global.auth;

/** 세션에 들어 있는 로그인 정보. 환자는 patientId, 의료진은 staffId가 채워진다. */
public record SessionUser(String role, Integer patientId, Integer staffId, String departmentCode) {
    public boolean isPatient() { return "환자".equals(role); }
}
