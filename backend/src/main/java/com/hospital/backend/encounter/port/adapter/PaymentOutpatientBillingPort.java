package com.hospital.backend.encounter.port.adapter;

import com.hospital.backend.encounter.port.OutpatientBillingPort;
import com.hospital.backend.payment.service.OutpatientBillingService;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;

/**
 * 진료 저장(3-1)·조회(3-2) → 외래 청구 연결. 결제 영역의 OutpatientBillingService에 그대로 넘긴다.
 * 3-1 트랜잭션 안에서 불리므로 진료·처방·검사·결제가 함께 커밋되거나 함께 롤백된다.
 */
@Component
public class PaymentOutpatientBillingPort implements OutpatientBillingPort {
    private final OutpatientBillingService billing;

    public PaymentOutpatientBillingPort(OutpatientBillingService billing) {
        this.billing = billing;
    }

    @Override
    public Integer createForEncounter(int encounterId, boolean admissionDecided) {
        return billing.createForEncounter(encounterId, admissionDecided);
    }

    @Override
    public Set<Integer> encountersWithActivePayment(Collection<Integer> encounterIds) {
        return billing.encountersWithActivePayment(encounterIds);
    }
}
