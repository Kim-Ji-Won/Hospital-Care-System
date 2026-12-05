package com.hospital.backend.encounter.port.interim;

import com.hospital.backend.encounter.port.ReservationPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 임시 구현. 배성진님의 예약 기능이 생기면 그쪽 구현으로 바꾸고 이 클래스는 지운다.
 * reservation 테이블을 SQL로만 읽고 상태 한 칸만 바꾼다.
 */
@Component
public class InterimReservationPort implements ReservationPort {
    private final JdbcClient jdbc;

    public InterimReservationPort(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ReservationInfo> lockForEncounter(int reservationId) {
        return jdbc.sql("SELECT reservation_id, patient_id, status FROM reservation WHERE reservation_id = ? FOR UPDATE")
                .param(reservationId)
                .query((rs, row) -> new ReservationInfo(rs.getInt("reservation_id"), rs.getInt("patient_id"),
                        rs.getString("status"))).optional();
    }

    @Override
    public void complete(int reservationId) {
        int updated = jdbc.sql("UPDATE reservation SET status = '완료' WHERE reservation_id = ? AND status = '예약'")
                .param(reservationId).update();
        if (updated != 1) throw new IllegalStateException("예약 상태가 바뀌었습니다: " + reservationId);
    }
}
