package com.hospital.backend.member;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MemberApiTest extends ApiTestBase {

    private ResultActions login(String accountType, String loginId, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"accountType":"%s","loginId":"%s","password":"%s"}""".formatted(accountType, loginId, password)));
    }

    private ResultActions signup(String json) throws Exception {
        return mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static final String NEW_PATIENT = """
            {"name":"박새봄","birthDate":"2001-05-06","gender":"여","phone":"010-1111-2222",
             "loginId":"saebom01","password":"spring2026"}""";

    @Test
    void patientLoginReturnsLoginUserAndStoresSession() throws Exception {
        login("환자", "seoyeon01", PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("환자")).andExpect(jsonPath("$.patientId").value(1))
                .andExpect(jsonPath("$.staffId", nullValue())).andExpect(jsonPath("$.loginId").value("seoyeon01"))
                .andExpect(jsonPath("$.name").value("김서연")).andExpect(jsonPath("$.departmentName", nullValue()))
                .andExpect(request().sessionAttribute("role", "환자"))
                .andExpect(request().sessionAttribute("patientId", 1));
    }

    @Test
    void staffLoginCarriesJobTypeAndDepartment() throws Exception {
        login("의료진", "jhpark", PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("의사")).andExpect(jsonPath("$.staffId").value(11))
                .andExpect(jsonPath("$.patientId", nullValue())).andExpect(jsonPath("$.position").value("전문의"))
                .andExpect(jsonPath("$.departmentCode").value("IM")).andExpect(jsonPath("$.departmentName").value("내과"))
                .andExpect(request().sessionAttribute("staffId", 11))
                .andExpect(request().sessionAttribute("departmentCode", "IM"));
        login("의료진", "smlee", PASSWORD).andExpect(jsonPath("$.role").value("원무"))
                .andExpect(jsonPath("$.departmentCode", nullValue()));
    }

    @Test
    void wrongPasswordUnknownIdAndWrongAccountTypeAllFailTheSameWay() throws Exception {
        for (var r : new ResultActions[]{login("환자", "seoyeon01", "wrong1234"), login("환자", "nobody", PASSWORD),
                login("의료진", "seoyeon01", PASSWORD)}) {
            r.andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("LOGIN_FAILED"))
                    .andExpect(jsonPath("$.fields", nullValue()));
        }
        login("관리자", "seoyeon01", PASSWORD).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fields[0].field").value("accountType"));
    }

    @Test
    void logoutAlwaysSucceedsAndMeNeedsSession() throws Exception {
        mvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        jdbc.sql("UPDATE staff SET name = '박지훈2' WHERE staff_id = 11").update();
        mvc.perform(get("/api/auth/me").sessionAttr("role", "의사").sessionAttr("staffId", 11))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("박지훈2"));
    }

    @Test
    void signupCreatesPatientAndLogsIn() throws Exception {
        signup(NEW_PATIENT).andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("환자")).andExpect(jsonPath("$.patientId").value(100))
                .andExpect(jsonPath("$.loginId").value("saebom01"))
                .andExpect(request().sessionAttribute("patientId", 100));
        assertEquals(1, jdbc.sql("SELECT COUNT(*) FROM patient WHERE patient_id = 100 AND address IS NULL "
                + "AND blood_type IS NULL AND password_hash LIKE '$2%'").query(Integer.class).single());
        login("환자", "saebom01", "spring2026").andExpect(status().isOk());
    }

    @Test
    void signupConflicts() throws Exception {
        // 같은 사람이면서 아이디도 겹치면 ALREADY_REGISTERED가 이긴다
        signup("""
                {"name":"김서연","birthDate":"1994-03-12","gender":"여","phone":"010-5550-4821",
                 "loginId":"seoyeon01","password":"spring2026"}""")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_REGISTERED"));
        // 하이픈만 빼고 다시 가입해도 같은 사람
        signup("""
                {"name":"김서연","birthDate":"1994-03-12","gender":"여","phone":"01055504821",
                 "loginId":"seoyeon02","password":"spring2026"}""")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALREADY_REGISTERED"));
        signup(NEW_PATIENT.replace("saebom01", "jiwoo99"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LOGIN_ID_TAKEN"));
    }

    @Test
    void signupValidatesFields() throws Exception {
        signup(NEW_PATIENT.replace("spring2026", "onlyletters"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("password"));
        signup(NEW_PATIENT.replace("saebom01", "a!"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("loginId"));
        signup(NEW_PATIENT.replace("2001-05-06", "2026-11-27"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("birthDate"));
        signup(NEW_PATIENT.replace("2001-05-06", "1899-12-31"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("birthDate"));
        signup("{bad json").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        // 32자지만 92바이트: BCrypt 72바이트 제한 전에 400으로 막는다
        signup(NEW_PATIENT.replace("spring2026", "a1" + "가".repeat(30)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("password"));
        signup(NEW_PATIENT.replace("010-1111-2222", "-"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("phone"));
        signup(NEW_PATIENT.replace("2001-05-06", "2001/05/06"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("birthDate"));
    }

    @Test
    void myProfileIsPatientOnly() throws Exception {
        mvc.perform(get("/api/me/profile").sessionAttr("role", "환자").sessionAttr("patientId", 1))
                .andExpect(status().isOk()).andExpect(jsonPath("$.birthDate").value("1994-03-12"))
                .andExpect(jsonPath("$.bloodType").value("A형 (Rh+)")).andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(get("/api/me/profile").sessionAttr("role", "의사").sessionAttr("staffId", 11))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void patientDetailForStaffHasSummary() throws Exception {
        mvc.perform(get("/api/patients/1").sessionAttr("role", "원무"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.patientId").value(1))
                .andExpect(jsonPath("$.loginId").value("seoyeon01"))
                .andExpect(jsonPath("$.lastEncounter.encounterId").value(101))
                .andExpect(jsonPath("$.lastEncounter.encounterAt").value("2026-11-20T09:10:00"))
                .andExpect(jsonPath("$.lastEncounter.departmentName").value("내과"))
                .andExpect(jsonPath("$.lastEncounter.primaryDiseaseName").value("위염"))
                .andExpect(jsonPath("$.nextReservation.reservationId").value(2))
                .andExpect(jsonPath("$.nextReservation.doctorName").value("최민아"))
                .andExpect(jsonPath("$.currentAdmission.roomNo").value(502))
                .andExpect(jsonPath("$.currentAdmission.ward").value("5층"));
        mvc.perform(get("/api/patients/2").sessionAttr("role", "의사"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.address", nullValue()))
                .andExpect(jsonPath("$.lastEncounter", nullValue())).andExpect(jsonPath("$.currentAdmission", nullValue()))
                .andExpect(jsonPath("$.nextReservation.reservationId").value(5));
        mvc.perform(get("/api/patients/999").sessionAttr("role", "간호사"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(get("/api/patients/1").sessionAttr("role", "환자").sessionAttr("patientId", 1))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/patients/abc").sessionAttr("role", "의사"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("patientId"));
    }

    @Test
    void departmentsSortedByNameWithStaffCount() throws Exception {
        mvc.perform(get("/api/departments").sessionAttr("role", "환자").sessionAttr("patientId", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("내과", "소아청소년과", "외과")))
                .andExpect(jsonPath("$[0].staffCount").value(3)).andExpect(jsonPath("$[1].staffCount").value(0))
                .andExpect(jsonPath("$[1].location", nullValue()));
        mvc.perform(get("/api/departments")).andExpect(status().isUnauthorized());
    }
}
