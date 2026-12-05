package com.hospital.backend.order;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 4-1 검사 목록, 4-2 시행, 4-3 판독, 4-4 내 검사 결과 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:order_exam;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.sql.init.schema-locations=classpath:clinical-schema.sql"
})
@Sql({"/clinical-clean.sql", "/order/exam-fixture.sql"})
class ExamApiTest {
    @Autowired WebApplicationContext context;
    @Autowired JdbcClient jdbc;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private static MockHttpServletRequestBuilder asStaff(MockHttpServletRequestBuilder b, String role, int staffId) {
        return b.sessionAttr("role", role).sessionAttr("staffId", staffId);
    }

    private static MockHttpServletRequestBuilder complete(int examId, String body) {
        return post("/api/exams/" + examId + "/complete").contentType("application/json").content(body);
    }

    // ── 4-1 ──

    @Test
    void listsOwnDepartmentExamsOldestRequestFirst() throws Exception {
        mvc.perform(asStaff(get("/api/exams"), "간호사", 20))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].examId").value(contains(5, 4, 2, 1)))
                .andExpect(jsonPath("$[3].status").value("요청"))
                .andExpect(jsonPath("$[3].examName").value("일반혈액검사"))
                .andExpect(jsonPath("$[3].referenceRange").value("4.0~10.0"))
                .andExpect(jsonPath("$[3].patient.name").value("김서연"))
                .andExpect(jsonPath("$[3].patient.birthDate").value("1994-03-12"))
                .andExpect(jsonPath("$[3].encounterId").value(100))
                .andExpect(jsonPath("$[3].requestDoctorName").value("박지훈"))
                .andExpect(jsonPath("$[3].requestedAt").value("2026-11-11T10:18:00"))
                .andExpect(jsonPath("$[3].performedAt").value(nullValue()))
                .andExpect(jsonPath("$[3].readerId").value(nullValue()));
    }

    @Test
    void filtersByStatusAndRejectsUnknownStatus() throws Exception {
        mvc.perform(asStaff(get("/api/exams?status=시행"), "의사", 12))
                .andExpect(jsonPath("$[*].examId").value(contains(2)));
        mvc.perform(asStaff(get("/api/exams?status=요청"), "의사", 30))
                .andExpect(jsonPath("$[*].examId").value(contains(3)));
        mvc.perform(asStaff(get("/api/exams?status=취소"), "의사", 12))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fields[0].field").value("status"));
    }

    // ── 4-2 ──

    @Test
    void performsRequestedExamOnce() throws Exception {
        mvc.perform(asStaff(post("/api/exams/1/perform"), "간호사", 20))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("시행"))
                .andExpect(jsonPath("$.performedAt").value(notNullValue()));
        mvc.perform(asStaff(post("/api/exams/1/perform"), "간호사", 20))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));
        mvc.perform(asStaff(post("/api/exams/999/perform"), "의사", 12))
                .andExpect(status().isNotFound());
    }

    // ── 4-3 ──

    @Test
    void completesPerformedExamWithLoggedInDoctorAsReader() throws Exception {
        mvc.perform(asStaff(post("/api/exams/1/perform"), "간호사", 20));
        mvc.perform(asStaff(complete(1, """
                        {"resultValue": 11.8, "resultFlag": "이상", "readingNote": "  염증 반응 의심.  "}
                        """), "의사", 12))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("완료"))
                .andExpect(jsonPath("$.resultValue").value(11.8))
                .andExpect(jsonPath("$.resultFlag").value("이상"))
                .andExpect(jsonPath("$.readingNote").value("염증 반응 의심."))
                .andExpect(jsonPath("$.readerId").value(12))
                .andExpect(jsonPath("$.readerName").value("박지훈"));
    }

    @Test
    void imagingExamCompletesWithoutValueButRejectsValue() throws Exception {
        mvc.perform(asStaff(complete(2, """
                        {"resultValue": 1, "resultFlag": "정상", "readingNote": "특이 소견 없음."}
                        """), "의사", 12))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[*].field").value(contains("resultValue")));
        mvc.perform(asStaff(complete(2, """
                        {"resultValue": null, "resultFlag": "정상", "readingNote": "특이 소견 없음."}
                        """), "의사", 12))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultValue").value(nullValue()));
    }

    @Test
    void rejectsMissingReadingInformation() throws Exception {
        mvc.perform(asStaff(complete(2, """
                        {"resultFlag": "보통", "readingNote": "   "}
                        """), "의사", 12))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[*].field").value(containsInAnyOrder("resultFlag", "readingNote")));
        assertEquals("시행", jdbc.sql("SELECT status FROM exam WHERE exam_id = 2").query(String.class).single());
    }

    @Test
    void rejectsOutOfRangeBloodValue() throws Exception {
        mvc.perform(asStaff(post("/api/exams/1/perform"), "간호사", 20));
        for (String value : new String[]{"1.234", "100000000"}) {
            mvc.perform(asStaff(complete(1, """
                            {"resultValue": %s, "resultFlag": "정상", "readingNote": "확인"}
                            """.formatted(value)), "의사", 12))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fields[0].field").value("resultValue"));
        }
    }

    @Test
    void secondReaderGetsConflictWithFirstReaderName() throws Exception {
        String body = """
                {"resultFlag": "정상", "readingNote": "특이 소견 없음."}
                """;
        mvc.perform(asStaff(complete(2, body), "의사", 13)).andExpect(status().isOk());
        mvc.perform(asStaff(complete(2, body), "의사", 12))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"))
                .andExpect(jsonPath("$.details.readerName").value("이도윤"));
        // '요청' 상태는 바로 완료할 수 없다
        mvc.perform(asStaff(complete(1, body), "의사", 12))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.details").value(nullValue()));
    }

    @Test
    void onlyDoctorsCanComplete() throws Exception {
        mvc.perform(asStaff(complete(2, "{}"), "간호사", 20)).andExpect(status().isForbidden());
    }

    // ── 4-4 ──

    @Test
    void patientSeesOnlyOwnCompletedExamsNewestFirst() throws Exception {
        mvc.perform(get("/api/me/exams").sessionAttr("role", "환자").sessionAttr("patientId", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].examId").value(4))
                .andExpect(jsonPath("$[0].resultValue").value(11.8))
                .andExpect(jsonPath("$[0].readerName").value("이도윤"))
                .andExpect(jsonPath("$[0].performedAt").value("2026-11-11T10:20:00"))
                .andExpect(jsonPath("$[0].encounterAt").value("2026-11-11T10:14:00"))
                .andExpect(jsonPath("$[0].patient").doesNotExist());
        mvc.perform(get("/api/me/exams").sessionAttr("role", "환자").sessionAttr("patientId", 2))
                .andExpect(jsonPath("$[*].examId").value(contains(5)));
    }

    // ── 권한 ──

    @Test
    void checksLoginAndRoles() throws Exception {
        mvc.perform(get("/api/exams")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me/exams")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/exams").sessionAttr("role", "환자")).andExpect(status().isForbidden());
        mvc.perform(asStaff(get("/api/exams"), "원무", 40)).andExpect(status().isForbidden());
        mvc.perform(asStaff(get("/api/me/exams"), "의사", 12)).andExpect(status().isForbidden());
        mvc.perform(asStaff(post("/api/exams/1/perform"), "원무", 40)).andExpect(status().isForbidden());
    }
}
