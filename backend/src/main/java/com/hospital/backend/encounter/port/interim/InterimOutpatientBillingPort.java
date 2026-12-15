package com.hospital.backend.encounter.port.interim;

import com.hospital.backend.encounter.port.OutpatientBillingPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * 임시 구현. 김지원님의 OutpatientBillingService가 main에 들어오면 아래 한 줄짜리 연결로 바꾸고 이 클래스는 지운다.
 * <pre>
 * return billing.createForEncounter(encounterId, admissionDecided);
 * </pre>
 * 그전에는 외래 청구를 만들 수 없으므로, 결제 없는 외래가 남지 않도록 일반 외래 저장을 실패시킨다(전체 롤백).
 */
@Component
public class InterimOutpatientBillingPort implements OutpatientBillingPort {
    private final JdbcClient jdbc;

    public InterimOutpatientBillingPort(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Integer createForEncounter(int encounterId, boolean admissionDecided) {
        if (admissionDecided) return null;
        throw new IllegalStateException("외래 청구 기능(김지원님)이 아직 연결되지 않았습니다.");
    }

    @Override
    public Set<Integer> encountersWithActivePayment(Collection<Integer> encounterIds) {
        if (encounterIds.isEmpty()) return Set.of();
        return new HashSet<>(jdbc.sql("SELECT encounter_id FROM payment WHERE encounter_id IN (:ids) AND status <> '취소'")
                .param("ids", encounterIds).query(Integer.class).list());
    }
}
