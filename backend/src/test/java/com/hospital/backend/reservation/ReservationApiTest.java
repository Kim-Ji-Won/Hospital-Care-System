package com.hospital.backend.reservation;

import com.hospital.backend.global.error.ApiException;
import com.hospital.backend.member.ApiTestBase;
import com.hospital.backend.reservation.service.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 지금 = 2026-11-27(금) 10:00. 픽스처: 내과 금요일 일정 1(박지훈 09:00~11:00), 2(최민아 10:00~11:30), 12-04 일정 1 휴진. */
class ReservationApiTest extends ApiTestBase {
    @Autowired ReservationService service;
    @Autowired TransactionTemplate tx;

    private static MockHttpServletRequestBuilder asPatient(MockHttpServletRequestBuilder b, int patientId) {
        return b.sessionAttr("role", "환자").sessionAttr("patientId", patientId);
    }

    private static MockHttpServletRequestBuilder asStaff(MockHttpServletRequestBuilder b, String role, int staffId,
                                                         String dept) {
        return b.sessionAttr("role", role).sessionAttr("staffId", staffId).sessionAttr("departmentCode", dept);
    }

    private ResultActions book(int patientId, String json) throws Exception {
        return mvc.perform(asPatient(post("/api/me/reservations"), patientId)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String dbStatus(int reservationId) {
        return jdbc.sql("SELECT status FROM reservation WHERE reservation_id = ?").param(reservationId)
                .query(String.class).single();
    }

    @Test
    void datesCoverWholeMonthAndSkipPastDayOffAndFullDays() throws Exception {
        mvc.perform(asPatient(get("/api/booking/dates?departmentCode=IM&month=2026-11"), 1))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(30)))
                .andExpect(jsonPath("$[0].date").value("2026-11-01"))
                .andExpect(jsonPath("$[19].available").value(false))   // 11-20 금, 지남
                .andExpect(jsonPath("$[26].available").value(true))    // 11-27 금, 10:30·11:00 남음
                .andExpect(jsonPath("$[27].available").value(false));  // 토
        mvc.perform(asPatient(get("/api/booking/dates?departmentCode=IM&month=2026-12"), 1))
                .andExpect(jsonPath("$[3].date").value("2026-12-04")).andExpect(jsonPath("$[3].available").value(true));
        mvc.perform(asPatient(get("/api/booking/dates?departmentCode=PD&month=2026-12"), 1))
                .andExpect(jsonPath("$[*].available", everyItem(is(false))));
        mvc.perform(asPatient(get("/api/booking/dates?departmentCode=XX&month=2026-12"), 1))
                .andExpect(status().isNotFound());
        mvc.perform(asPatient(get("/api/booking/dates?departmentCode=&month=2026-12"), 1))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("departmentCode"));
        mvc.perform(asPatient(get("/api/booking/dates?departmentCode=IM&month=2026-13"), 1))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("month"));
        mvc.perform(asStaff(get("/api/booking/dates?departmentCode=IM&month=2026-12"), "의사", 11, "IM"))
                .andExpect(status().isForbidden());
    }

    @Test
    void slotsMergeSchedulesAndMarkPastFullAndMine() throws Exception {
        mvc.perform(asPatient(get("/api/booking/slots?departmentCode=IM&date=2026-11-27"), 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].time", contains("09:00:00", "09:30:00", "10:00:00", "10:30:00", "11:00:00")))
                .andExpect(jsonPath("$[*].available", contains(false, false, false, true, true)))
                .andExpect(jsonPath("$[*].mine", contains(false, true, false, true, false)));
        // 12-04: 박지훈 휴진, 최민아 10:00은 김서연 예약
        mvc.perform(asPatient(get("/api/booking/slots?departmentCode=IM&date=2026-12-04"), 1))
                .andExpect(jsonPath("$[*].available", contains(false, false, false, true, true)))
                .andExpect(jsonPath("$[2].mine").value(true));
        mvc.perform(asPatient(get("/api/booking/slots?departmentCode=IM&date=2026-12-05"), 1))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void createAssignsFreeDoctor() throws Exception {
        book(1, """
                {"departmentCode":"IM","appointmentAt":"2026-12-04T10:30:00","symptomNote":"기침"}""")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.reservationId").value(100))
                .andExpect(jsonPath("$.status").value("예약")).andExpect(jsonPath("$.doctorId").value(12))
                .andExpect(jsonPath("$.doctorName").value("최민아"))
                .andExpect(jsonPath("$.departmentLocation").value("본관 2층"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-27T10:00:00"))
                .andExpect(jsonPath("$.encounterId", nullValue()));
        // 같은 칸 두 번째 환자: 박지훈 휴진, 최민아 찼음
        book(2, """
                {"departmentCode":"IM","appointmentAt":"2026-12-04T10:30:00"}""")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SLOT_TAKEN"));
        // 공백뿐인 증상 메모는 NULL로
        book(2, """
                {"departmentCode":"IM","appointmentAt":"2026-12-04T11:00:00","symptomNote":"   "}""")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.symptomNote", nullValue()));
    }

    @Test
    void createRejectsBadTimesAndConflicts() throws Exception {
        book(1, """
                {"departmentCode":"IM","appointmentAt":"2026-12-04T10:00:00"}""")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PATIENT_TIME_CONFLICT"));
        book(2, """
                {"departmentCode":"IM","appointmentAt":"2026-12-04T10:00:00"}""")
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SLOT_TAKEN"));
        for (var at : new String[]{"2026-12-04T10:15:00", "2026-11-27T09:00:00", "2026-12-05T10:00:00"}) {
            book(1, """
                    {"departmentCode":"IM","appointmentAt":"%s"}""".formatted(at))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("appointmentAt"));
        }
        book(1, """
                {"departmentCode":"XX","appointmentAt":"2026-12-04T10:30:00"}""").andExpect(status().isNotFound());
        book(1, """
                {"departmentCode":"IM","appointmentAt":"2026-12-04T10:30:00","symptomNote":"%s"}""".formatted("가".repeat(501)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("symptomNote"));
        book(1, """
                {"departmentCode":"IM","appointmentAt":"2026-12-04 10:30"}""")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0].field").value("appointmentAt"));
    }

    @Test
    void uniqueConstraintNamesAreWhatCreateLooksFor() {
        // 동시 요청이 사전 확인을 지나쳤을 때 create가 제약 이름으로 원인을 가린다
        var slot = assertThrows(DuplicateKeyException.class, () -> jdbc.sql("""
                INSERT INTO reservation (patient_id, schedule_id, appointment_at, status, created_at)
                VALUES (2, 2, '2026-12-04 10:00:00', '예약', '2026-11-27 10:00:00')""").update());
        assertTrue(slot.getMessage().toLowerCase().contains("uk_reservation_schedule_at"));
        var patient = assertThrows(DuplicateKeyException.class, () -> jdbc.sql("""
                INSERT INTO reservation (patient_id, schedule_id, appointment_at, status, created_at)
                VALUES (1, 1, '2026-12-04 10:00:00', '예약', '2026-11-27 10:00:00')""").update());
        assertTrue(patient.getMessage().toLowerCase().contains("uk_reservation_patient_at"));
    }

    @Test
    void myReservationsAllStatusesNewestFirst() throws Exception {
        mvc.perform(asPatient(get("/api/me/reservations"), 1)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].reservationId", contains(2, 3, 6, 1)))
                .andExpect(jsonPath("$[3].encounterId").value(101))
                .andExpect(jsonPath("$[0].encounterId", nullValue()));
        mvc.perform(asStaff(get("/api/me/reservations"), "간호사", 13, "IM")).andExpect(status().isForbidden());
    }

    @Test
    void dailyListDoctorSeesOwnNurseSeesDepartment() throws Exception {
        mvc.perform(asStaff(get("/api/reservations?date=2026-11-27"), "의사", 11, "IM"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.date").value("2026-11-27"))
                .andExpect(jsonPath("$.reservations[*].reservationId", contains(4)))
                .andExpect(jsonPath("$.reservations[0].patient.name").value("한지우"))
                .andExpect(jsonPath("$.reservations[0].patient.birthDate").value("1999-02-14"));
        mvc.perform(asStaff(get("/api/reservations"), "간호사", 13, "IM"))
                .andExpect(jsonPath("$.date").value("2026-11-27"))
                .andExpect(jsonPath("$.reservations[*].reservationId", contains(4, 5)));
        mvc.perform(asStaff(get("/api/reservations?date=2026-12-04"), "의사", 11, "IM"))
                .andExpect(jsonPath("$.reservations", hasSize(0)))
                .andExpect(jsonPath("$.dayOffs[0].reason").value("학회"))
                .andExpect(jsonPath("$.dayOffs[0].doctorName").value("박지훈"))
                .andExpect(jsonPath("$.dayOffs[0].startTime").value("09:00:00"));
        mvc.perform(asStaff(get("/api/reservations?date=2026-12-04"), "의사", 12, "IM"))
                .andExpect(jsonPath("$.dayOffs", hasSize(0))).andExpect(jsonPath("$.reservations[*].reservationId", contains(2)));
        mvc.perform(get("/api/reservations").sessionAttr("role", "원무")).andExpect(status().isForbidden());
        mvc.perform(asStaff(get("/api/reservations?date=11-27"), "의사", 11, "IM")).andExpect(status().isBadRequest());
    }

    @Test
    void reservationItem() throws Exception {
        mvc.perform(asStaff(get("/api/reservations/1"), "간호사", 13, "IM")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("완료")).andExpect(jsonPath("$.encounterId").value(101))
                .andExpect(jsonPath("$.scheduleId").value(1)).andExpect(jsonPath("$.departmentName").value("내과"));
        mvc.perform(asStaff(get("/api/reservations/999"), "의사", 11, "IM")).andExpect(status().isNotFound());
        mvc.perform(asPatient(get("/api/reservations/1"), 1)).andExpect(status().isForbidden());
    }

    @Test
    void noShowChecksOwnershipAndStatus() throws Exception {
        mvc.perform(asStaff(post("/api/reservations/4/no-show"), "의사", 12, "IM")).andExpect(status().isForbidden());
        mvc.perform(asStaff(post("/api/reservations/4/no-show"), "간호사", 99, "GS")).andExpect(status().isForbidden());
        mvc.perform(asStaff(post("/api/reservations/999/no-show"), "의사", 11, "IM")).andExpect(status().isNotFound());
        // 진료과 없는 간호사 → 진료과 없는 의사의 예약도 남의 것
        jdbc.sql("UPDATE staff SET department_code = NULL WHERE staff_id = 11").update();
        mvc.perform(post("/api/reservations/4/no-show").sessionAttr("role", "간호사").sessionAttr("staffId", 13))
                .andExpect(status().isForbidden());
        jdbc.sql("UPDATE staff SET department_code = 'IM' WHERE staff_id = 11").update();
        mvc.perform(asStaff(post("/api/reservations/1/no-show"), "의사", 11, "IM"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_STATUS"));
        mvc.perform(asStaff(post("/api/reservations/4/no-show"), "의사", 11, "IM"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("노쇼"));
        mvc.perform(asStaff(post("/api/reservations/5/no-show"), "간호사", 13, "IM")).andExpect(status().isOk());
        mvc.perform(asStaff(post("/api/reservations/4/no-show"), "의사", 11, "IM")).andExpect(status().isConflict());
    }

    @Test
    void completeRunsOnlyInsideCallerTransaction() {
        assertThrows(IllegalTransactionStateException.class, () -> service.complete(4));
        tx.executeWithoutResult(s -> {
            service.complete(5);
            s.setRollbackOnly(); // 진료 저장 실패를 흉내 냄
        });
        assertEquals("예약", dbStatus(5));
        tx.executeWithoutResult(s -> service.complete(4));
        assertEquals("완료", dbStatus(4));
        var again = assertThrows(ApiException.class, () -> tx.executeWithoutResult(s -> service.complete(4)));
        assertEquals("INVALID_STATUS", again.code());
        var missing = assertThrows(ApiException.class, () -> tx.executeWithoutResult(s -> service.complete(999)));
        assertEquals("NOT_FOUND", missing.code());
        assertEquals("한지우", service.findForEncounter(4).patient().name());
    }
}
