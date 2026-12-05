package com.hospital.backend.encounter.port;

import java.util.Optional;

/**
 * 예약 → 외래 진료 연결 지점 (docs/api/README.md 6장). 구현: 배성진님(예약).
 * 3-1 트랜잭션 안에서 불린다.
 */
public interface ReservationPort {
    /** 예약 행을 잠그고(SELECT … FOR UPDATE) 환자·상태를 돌려준다. 없으면 empty. */
    Optional<ReservationInfo> lockForEncounter(int reservationId);

    /** '예약' → '완료'. */
    void complete(int reservationId);

    record ReservationInfo(int reservationId, int patientId, String status) {}
}
