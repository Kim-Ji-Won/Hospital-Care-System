package com.hospital.backend.global.auth;

import com.hospital.backend.global.error.ApiException;
import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;

/**
 * 로그인 사용자 확인·직종 확인 (docs/api/01-member.md "다른 담당자가 쓰는 기능").
 * 세션 키 "role", "patientId"(Integer)는 팀원 코드가 이미 직접 읽으므로 이름과 타입을 바꾸지 않는다.
 */
public final class Auth {
    public static final String ROLE = "role";
    public static final String PATIENT_ID = "patientId";
    public static final String STAFF_ID = "staffId";
    public static final String DEPARTMENT_CODE = "departmentCode";

    private Auth() {}

    /** 로그인하지 않았으면 401 UNAUTHENTICATED. */
    public static SessionUser current(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session == null || session.getAttribute(ROLE) == null) throw ApiException.unauthenticated();
        return new SessionUser((String) session.getAttribute(ROLE), (Integer) session.getAttribute(PATIENT_ID),
                (Integer) session.getAttribute(STAFF_ID), (String) session.getAttribute(DEPARTMENT_CODE));
    }

    /** 로그인 확인 후 허용한 role이 아니면 403 FORBIDDEN. */
    public static SessionUser require(HttpServletRequest request, String... roles) {
        var user = current(request);
        if (!Arrays.asList(roles).contains(user.role())) throw ApiException.forbidden();
        return user;
    }

    /** 기존 세션을 끝내고 새 세션을 만든다 (세션 고정 공격 방지). */
    public static void login(HttpServletRequest request, SessionUser user) {
        var old = request.getSession(false);
        if (old != null) old.invalidate();
        var session = request.getSession(true);
        session.setAttribute(ROLE, user.role());
        session.setAttribute(PATIENT_ID, user.patientId());
        session.setAttribute(STAFF_ID, user.staffId());
        session.setAttribute(DEPARTMENT_CODE, user.departmentCode());
    }

    public static void logout(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) session.invalidate();
    }

}
