package com.hospital.backend.encounter;

import com.hospital.backend.encounter.port.OutpatientBillingPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 3-1 진료 기록 저장 (외래·회진) */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:encounter_create;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.sql.init.schema-locations=classpath:clinical-schema.sql"
})
@Sql({"/clinical-clean.sql", "/encounter/create-fixture.sql"})
class EncounterCreateApiTest {
    @Autowired WebApplicationContext context;
    @Autowired JdbcClient jdbc;
    @MockitoBean OutpatientBillingPort billing;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private ResultActions save(String body) throws Exception {
        return save("의사", body);
    }

    private ResultActions save(String role, String body) throws Exception {
        return mvc.perform(post("/api/encounters").sessionAttr("role", role).sessionAttr("staffId", 12)
                .contentType("application/json").content(body));
    }

    private int count(String sql) {
        return jdbc.sql(sql).query(Integer.class).single();
    }

    private static final String OUTPATIENT = """
            {
              "reservationId": 1201, "admissionId": null, "encounterAt": null,
              "symptom": "식후 속쓰림", "finding": "위 점막 자극 소견.",
              "diagnoses": [ { "diseaseCode": "K29.7", "isPrimary": true }, { "diseaseCode": "K21.0", "isPrimary": false } ],
              "prescriptions": [ { "dispenseType": "원외",
                 "items": [ { "drugCode": "D305", "dose": 1, "timesPerDay": 1, "durationDays": 14, "instruction": "아침 식전" } ] } ],
              "exams": [ { "examCode": "L101" } ],
              "admissionDecided": false
            }
            """;

    @Test
    void savesOutpatientWithEverythingAndBills() throws Exception {
        when(billing.createForEncounter(100, false)).thenReturn(9101);
        save(OUTPATIENT)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.encounterId").value(100))
                .andExpect(jsonPath("$.encounterType").value("외래"))
                .andExpect(jsonPath("$.reservationId").value(1201))
                .andExpect(jsonPath("$.admissionId").value(nullValue()))
                .andExpect(jsonPath("$.admissionDecided").value(false))
                .andExpect(jsonPath("$.paymentId").value(9101));
        assertEquals(1, count("SELECT COUNT(*) FROM encounter WHERE encounter_id = 100 AND patient_id = 1 AND doctor_id = 12"));
        assertEquals(1, count("SELECT COUNT(*) FROM diagnosis WHERE encounter_id = 100 AND disease_code = 'K29.7' AND is_primary = 'Y'"));
        assertEquals(1, count("SELECT COUNT(*) FROM diagnosis WHERE encounter_id = 100 AND disease_code = 'K21.0' AND is_primary = 'N'"));
        assertEquals(1, count("""
                SELECT COUNT(*) FROM prescription p JOIN prescription_item i ON i.prescription_id = p.prescription_id
                WHERE p.encounter_id = 100 AND p.dispense_type = '원외' AND i.drug_code = 'D305' AND i.duration_days = 14
                """));
        assertEquals(1, count("SELECT COUNT(*) FROM exam WHERE encounter_id = 100 AND status = '요청' AND requested_at IS NOT NULL"));
        assertEquals("완료", jdbc.sql("SELECT status FROM reservation WHERE reservation_id = 1201").query(String.class).single());
    }

    @Test
    void admissionDecisionCompletesReservationWithoutPayment() throws Exception {
        when(billing.createForEncounter(100, true)).thenReturn(null); // 지원님 구현과 같은 동작
        save(OUTPATIENT.replace("\"admissionDecided\": false", "\"admissionDecided\": true"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.admissionDecided").value(true))
                .andExpect(jsonPath("$.paymentId").value(nullValue()));
        verify(billing).createForEncounter(100, true);
        assertEquals("완료", jdbc.sql("SELECT status FROM reservation WHERE reservation_id = 1201").query(String.class).single());
    }

    @Test
    void billingFailureRollsBackEverything() throws Exception {
        when(billing.createForEncounter(anyInt(), anyBoolean())).thenThrow(new IllegalStateException("청구 실패"));
        try {
            save(OUTPATIENT);
        } catch (Exception expected) {
            // MockMvc는 처리되지 않은 예외를 그대로 던진다. 실제 서버에서는 500.
        }
        assertEquals(0, count("SELECT COUNT(*) FROM encounter WHERE reservation_id = 1201"));
        assertEquals(0, count("SELECT COUNT(*) FROM diagnosis"));
        assertEquals(0, count("SELECT COUNT(*) FROM exam"));
        assertEquals("예약", jdbc.sql("SELECT status FROM reservation WHERE reservation_id = 1201").query(String.class).single());
    }

    @Test
    void rejectsReservationThatIsNotWaiting() throws Exception {
        save(OUTPATIENT.replace("1201", "1202"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));
        save(OUTPATIENT.replace("1201", "7777"))
                .andExpect(status().isNotFound());
        verify(billing, never()).createForEncounter(anyInt(), anyBoolean());
    }

    @Test
    void rejectsAdmissionDecisionForPatientAlreadyAdmitted() throws Exception {
        save(OUTPATIENT.replace("1201", "1301").replace("\"admissionDecided\": false", "\"admissionDecided\": true"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_ADMITTED"))
                .andExpect(jsonPath("$.details.admissionId").value(731))
                .andExpect(jsonPath("$.details.roomNo").value(502));
        assertEquals("예약", jdbc.sql("SELECT status FROM reservation WHERE reservation_id = 1301").query(String.class).single());
    }

    @Test
    void reportsEachProblemWithFieldPath() throws Exception {
        save("""
                {
                  "reservationId": 1201, "encounterAt": "2026-11-11T10:00:00", "finding": " ",
                  "diagnoses": [ { "diseaseCode": "K29.7", "isPrimary": false } ],
                  "prescriptions": [ { "dispenseType": "원내",
                     "items": [ { "drugCode": "D305", "dose": 0, "timesPerDay": 1, "durationDays": 1, "instruction": "식후" } ] } ]
                }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[*].field").value(containsInAnyOrder("finding", "prescriptions[0].items[0].dose")));
        save("""
                {
                  "reservationId": 1201, "encounterAt": "2026-11-11T10:00:00", "finding": "소견",
                  "diagnoses": [ { "diseaseCode": "K29.7", "isPrimary": false }, { "diseaseCode": "K29.7", "isPrimary": false } ],
                  "prescriptions": [ { "dispenseType": "원내", "items": [
                     { "drugCode": "D305", "dose": 1, "timesPerDay": 1, "durationDays": 1, "instruction": "식후" },
                     { "drugCode": "D305", "dose": 1, "timesPerDay": 1, "durationDays": 1, "instruction": "식후" } ] } ],
                  "exams": [ { "examCode": "L101" }, { "examCode": "L101" } ]
                }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[*].field").value(containsInAnyOrder(
                        "encounterAt", "diagnoses", "diagnoses[1].diseaseCode",
                        "prescriptions[0].items[1].drugCode", "exams[1].examCode")));
        save("""
                { "reservationId": 1201, "finding": "소견",
                  "diagnoses": [ { "diseaseCode": "Z99", "isPrimary": true } ],
                  "exams": [ { "examCode": "NOPE" } ] }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[*].field").value(containsInAnyOrder("diagnoses[0].diseaseCode", "exams[0].examCode")));
        save("""
                { "reservationId": 1201, "admissionId": 731, "finding": "소견" }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("reservationId"));
        assertEquals(0, count("SELECT COUNT(*) FROM encounter WHERE encounter_id >= 100"));
    }

    @Test
    void outpatientNeedsDiagnosis() throws Exception {
        save("""
                { "reservationId": 1201, "finding": "특이 소견 없음", "diagnoses": [] }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[*].field").value(hasItem("diagnoses")));
    }

    // ── 회진 ──

    private static final String ROUND = """
            {
              "reservationId": null, "admissionId": 731, "encounterAt": "2026-11-02T08:40:00",
              "symptom": "통증 감소", "finding": "발열 없음.", "diagnoses": [],
              "prescriptions": [ { "dispenseType": "원내",
                 "items": [ { "drugCode": "D550", "dose": 1, "timesPerDay": 2, "durationDays": 3, "instruction": "정맥 주사" } ] } ],
              "exams": [ { "examCode": "L101" } ]
            }
            """;

    @Test
    void savesRoundForAdmittedPatientWithoutBilling() throws Exception {
        save(ROUND)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.encounterType").value("입원"))
                .andExpect(jsonPath("$.encounterAt").value("2026-11-02T08:40:00"))
                .andExpect(jsonPath("$.admissionId").value(731))
                .andExpect(jsonPath("$.paymentId").value(nullValue()));
        assertEquals(1, count("SELECT COUNT(*) FROM encounter WHERE admission_id = 731 AND patient_id = 2 AND encounter_type = '입원'"));
        verify(billing, never()).createForEncounter(anyInt(), eq(false));
    }

    @Test
    void roundRulesAreChecked() throws Exception {
        save(ROUND.replace("2026-11-02T08:40:00", "2026-10-30T08:40:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("encounterAt"));
        save(ROUND.replace("\"원내\"", "\"원외\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[0].field").value("prescriptions[0].dispenseType"));
        save(ROUND.replace("731", "732").replace("2026-11-02", "2026-10-02"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS"));
        save(ROUND.replace("731", "999")).andExpect(status().isNotFound());
    }

    @Test
    void onlyDoctorsCanSaveAndRoleIsCheckedBeforeBody() throws Exception {
        save("간호사", "{}").andExpect(status().isForbidden());
        mvc.perform(post("/api/encounters").contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
