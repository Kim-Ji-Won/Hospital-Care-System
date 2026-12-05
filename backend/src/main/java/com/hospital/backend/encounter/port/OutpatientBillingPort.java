package com.hospital.backend.encounter.port;

import java.util.Collection;
import java.util.Set;

/**
 * 진료 저장 → 외래 청구 연결 지점 (docs/api/README.md 6장). 구현: 김지원님(결제).
 * 지원님 브랜치의 OutpatientBillingService.createForEncounter(int, boolean)와 같은 모양이다.
 */
public interface OutpatientBillingPort {
    /** 3-1 트랜잭션 안에서 '미결제' 결제를 만들고 번호를 돌려준다. 입원 결정·회진이면 null. */
    Integer createForEncounter(int encounterId, boolean admissionDecided);

    /** 주어진 진료 중 취소되지 않은 결제가 있는 것 (진료 상세의 admissionDecided 계산). */
    Set<Integer> encountersWithActivePayment(Collection<Integer> encounterIds);
}
