package com.hospital.backend.encounter.port.adapter;

import com.hospital.backend.encounter.port.OutpatientBillingPort;
import com.hospital.backend.payment.service.OutpatientBillingService;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * 진료 저장(3-1) → 외래 청구 연결. 결제 영역의 OutpatientBillingService에 그대로 넘긴다.
 * 3-1 트랜잭션 안에서 불리므로 진료·처방·검사·결제가 함께 커밋되거나 함께 롤백된다.
 */
@Component
public class PaymentOutpatientBillingPort implements OutpatientBillingPort {
    private final OutpatientBillingService billing;
    private final JdbcClient jdbc;

    public PaymentOutpatientBillingPort(OutpatientBillingService billing, JdbcClient jdbc) {
        this.billing = billing;
        this.jdbc = jdbc;
    }

    @Override
    public Integer createForEncounter(int encounterId, boolean admissionDecided) {
        return billing.createForEncounter(encounterId, admissionDecided);
    }

    @Override
    public Set<Integer> encountersWithActivePayment(Collection<Integer> encounterIds) {
        if (encounterIds.isEmpty()) return Set.of();
        return new HashSet<>(jdbc.sql("SELECT encounter_id FROM payment WHERE encounter_id IN (:ids) AND status <> '취소'")
                .param("ids", encounterIds).query(Integer.class).list());
    }
}
