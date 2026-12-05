package com.hospital.backend.encounter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 3-2 내 진료 기록 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:encounter_my;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.sql.init.schema-locations=classpath:clinical-schema.sql"
})
@Sql({"/clinical-clean.sql", "/encounter/my-fixture.sql"})
class MyEncounterApiTest {
    @Autowired WebApplicationContext context;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void returnsOwnOutpatientAndRoundsNewestFirst() throws Exception {
        mvc.perform(get("/api/me/encounters").sessionAttr("role", "환자").sessionAttr("patientId", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].encounterId").value(contains(12, 11, 10, 13)))
                .andExpect(jsonPath("$[0].encounterType").value("입원"))
                .andExpect(jsonPath("$[0].admissionId").value(731))
                .andExpect(jsonPath("$[0].reservationId").value(nullValue()))
                .andExpect(jsonPath("$[0].diagnoses", hasSize(0)))
                .andExpect(jsonPath("$[0].exams", hasSize(0)))   // '시행' 검사는 숨김
                .andExpect(jsonPath("$[0].prescriptions[0].items[0].dose").value(1.5))
                .andExpect(jsonPath("$[0].prescriptions[0].items[0].unit").value("바이알"));
    }

    @Test
    void buildsDetailObjectLikeSpec() throws Exception {
        mvc.perform(get("/api/me/encounters").sessionAttr("role", "환자").sessionAttr("patientId", 1))
                .andExpect(jsonPath("$[2].encounterAt").value("2026-10-28T09:35:00"))
                .andExpect(jsonPath("$[2].patient.name").value("김서연"))
                .andExpect(jsonPath("$[2].doctorName").value("박지훈"))
                .andExpect(jsonPath("$[2].departmentCode").value("IM"))
                .andExpect(jsonPath("$[2].departmentName").value("내과"))
                .andExpect(jsonPath("$[2].reservationId").value(1201))
                .andExpect(jsonPath("$[2].symptom").value("식후 속쓰림"))
                .andExpect(jsonPath("$[2].diagnoses[*].diseaseCode").value(contains("K29.7", "A00", "K21.0")))
                .andExpect(jsonPath("$[2].diagnoses[0].diseaseName").value("위염"))
                .andExpect(jsonPath("$[2].diagnoses[0].isPrimary").value(true))
                .andExpect(jsonPath("$[2].diagnoses[1].isPrimary").value(false))
                .andExpect(jsonPath("$[2].prescriptions[0].prescriptionId").value(7001))
                .andExpect(jsonPath("$[2].prescriptions[0].dispenseType").value("원외"))
                .andExpect(jsonPath("$[2].prescriptions[0].items[0].drugName").value("에소메프라졸정 20mg"))
                .andExpect(jsonPath("$[2].prescriptions[0].items[0].durationDays").value(14))
                .andExpect(jsonPath("$[2].exams[*].examId").value(contains(3301)))
                .andExpect(jsonPath("$[2].exams[0].status").value("완료"))
                .andExpect(jsonPath("$[2].editable").value(false));
    }

    @Test
    void computesAdmissionDecided() throws Exception {
        mvc.perform(get("/api/me/encounters").sessionAttr("role", "환자").sessionAttr("patientId", 1))
                .andExpect(jsonPath("$[*].admissionDecided").value(contains(false, true, false, false)));
    }

    @Test
    void neverShowsOtherPatientsAndChecksRole() throws Exception {
        mvc.perform(get("/api/me/encounters").sessionAttr("role", "환자").sessionAttr("patientId", 2))
                .andExpect(jsonPath("$[*].encounterId").value(contains(20)));
        mvc.perform(get("/api/me/encounters")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/me/encounters").sessionAttr("role", "의사").sessionAttr("staffId", 12))
                .andExpect(status().isForbidden());
    }
}
