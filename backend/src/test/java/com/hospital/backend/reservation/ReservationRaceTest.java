package com.hospital.backend.reservation;

import com.hospital.backend.member.ApiTestBase;
import com.hospital.backend.reservation.repository.ReservationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 사전 확인과 INSERT 사이에 다른 요청이 끼어든 상황을 흉내 낸다. 스파이 때문에 컨텍스트가 따로 떠서 DB도 따로 쓴다. */
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:reservation_race;MODE=MySQL;DB_CLOSE_DELAY=-1")
class ReservationRaceTest extends ApiTestBase {
    @MockitoSpyBean ReservationRepository repo;

    private ResultActions book(int patientId, String at) throws Exception {
        return mvc.perform(post("/api/me/reservations").sessionAttr("role", "환자").sessionAttr("patientId", patientId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"departmentCode\":\"IM\",\"appointmentAt\":\"%s\"}".formatted(at)));
    }

    @Test
    void scheduleTakenMeanwhileTriesNextDoctor() throws Exception {
        // 12-11(금) 10:00은 두 의사 모두 빈 칸. 첫 후보는 누가 먼저 잡은 것으로 만든다
        doThrow(new DuplicateKeyException("uk_reservation_schedule_at")).doCallRealMethod()
                .when(repo).insert(anyInt(), anyInt(), any(), any(), any());
        book(2, "2026-12-11T10:00:00").andExpect(status().isCreated());
    }

    @Test
    void samePatientDoubleSubmitIsPatientConflict() throws Exception {
        // 12-04 10:30은 최민아 한 명뿐. 첫 요청이 잡은 뒤, 두 번째 요청은 사전 확인을 지나쳤다고 가정
        book(1, "2026-12-04T10:30:00").andExpect(status().isCreated());
        doReturn(List.of()).doCallRealMethod().when(repo).booked(anyString(), any(), any());
        doReturn(List.of()).doCallRealMethod().when(repo).patientTimes(anyInt(), any(), any());
        book(1, "2026-12-04T10:30:00")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PATIENT_TIME_CONFLICT"));
    }
}
