package com.hospital.backend.encounter.port;

import com.hospital.backend.encounter.port.adapter.PaymentOutpatientBillingPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 3-1 진료 저장부터 실제 외래 청구(OutpatientBillingService)까지 모킹 없이 이어지는지 검증 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:billing-port-wiring;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.sql.init.schema-locations=classpath:clinical-schema.sql"
})
@Sql({"/clinical-clean.sql", "/encounter/create-fixture.sql"})
class OutpatientBillingPortWiringTest {
    @Autowired WebApplicationContext context;
    @Autowired OutpatientBillingPort port;
    @Autowired JdbcClient jdbc;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void savingOutpatientEncounterCreatesUnpaidBillWithFlushedOrders() throws Exception {
        assertInstanceOf(PaymentOutpatientBillingPort.class, port);

        // 진찰료 15,000 + L101(8,000) + 원내 D550(4,200 × 1.5 × 2 × 1 = 12,600), 원외 D305 제외 = 35,600
        mvc.perform(post("/api/encounters")
                        .sessionAttr("role", "의사").sessionAttr("staffId", 12)
                        .contentType("application/json")
                        .content("""
                                {
                                  "reservationId": 1201, "finding": "위 점막 자극 소견.",
                                  "diagnoses": [ { "diseaseCode": "K29.7", "isPrimary": true } ],
                                  "prescriptions": [
                                    { "dispenseType": "원내",
                                      "items": [ { "drugCode": "D550", "dose": 1.5, "timesPerDay": 2, "durationDays": 1, "instruction": "정맥 주사" } ] },
                                    { "dispenseType": "원외",
                                      "items": [ { "drugCode": "D305", "dose": 1, "timesPerDay": 1, "durationDays": 14, "instruction": "아침 식전" } ] }
                                  ],
                                  "exams": [ { "examCode": "L101" } ],
                                  "admissionDecided": false
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.encounterId").value(100))
                .andExpect(jsonPath("$.paymentId").value(notNullValue()));

        assertEquals(1, jdbc.sql("SELECT COUNT(*) FROM payment WHERE encounter_id = 100 AND amount = 35600 AND status = '미결제'")
                .query(Integer.class).single());
        assertEquals("완료", jdbc.sql("SELECT status FROM reservation WHERE reservation_id = 1201")
                .query(String.class).single());
        assertEquals(Set.of(100), port.encountersWithActivePayment(List.of(100, 50)));
    }

    @Test
    void admissionDecisionCreatesNoBill() throws Exception {
        mvc.perform(post("/api/encounters")
                        .sessionAttr("role", "의사").sessionAttr("staffId", 12)
                        .contentType("application/json")
                        .content("""
                                {
                                  "reservationId": 1201, "finding": "입원 치료 필요.",
                                  "diagnoses": [ { "diseaseCode": "K29.7", "isPrimary": true } ],
                                  "admissionDecided": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.encounterId").value(100))
                .andExpect(jsonPath("$.admissionDecided").value(true))
                .andExpect(jsonPath("$.paymentId").value(nullValue()));

        assertEquals(0, jdbc.sql("SELECT COUNT(*) FROM payment").query(Integer.class).single());
        assertEquals(Set.of(), port.encountersWithActivePayment(List.of(100)));
    }

    @Test
    void cancelledPaymentIsExcludedFromActivePayments() {
        jdbc.sql("INSERT INTO payment (encounter_id, amount, status) VALUES (50, 15000, '취소'), (51, 15000, '취소'), (51, 15000, '완료')")
                .update();

        assertEquals(Set.of(51), port.encountersWithActivePayment(List.of(50, 51)));
        assertEquals(Set.of(), port.encountersWithActivePayment(List.of()));
    }
}
