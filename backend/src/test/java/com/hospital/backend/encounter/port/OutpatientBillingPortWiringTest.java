package com.hospital.backend.encounter.port;

import com.hospital.backend.encounter.port.adapter.PaymentOutpatientBillingPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** 진료 저장이 쓰는 청구 포트가 실제 외래 청구(OutpatientBillingService)로 이어지는지 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:billing-port-wiring;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=none"
})
@Sql("/payment/outpatient-fixture.sql")
class OutpatientBillingPortWiringTest {
    @Autowired OutpatientBillingPort port;
    @Autowired TransactionTemplate tx;
    @Autowired JdbcClient jdbc;

    @Test
    void usesPaymentBillingInsteadOfInterimFailure() {
        assertInstanceOf(PaymentOutpatientBillingPort.class, port);
        Integer id = tx.execute(s -> port.createForEncounter(1, false));
        assertNotNull(id);
        assertEquals(1, jdbc.sql("SELECT COUNT(*) FROM payment WHERE payment_id = ? AND encounter_id = 1 AND status = '미결제'")
                .param(id).query(Integer.class).single());
        assertEquals(Set.of(1), port.encountersWithActivePayment(List.of(1, 2)));
    }

    @Test
    void admissionDecisionCreatesNoBill() {
        assertNull(tx.execute(s -> port.createForEncounter(2, true)));
        assertEquals(Set.of(), port.encountersWithActivePayment(List.of(2)));
    }
}
