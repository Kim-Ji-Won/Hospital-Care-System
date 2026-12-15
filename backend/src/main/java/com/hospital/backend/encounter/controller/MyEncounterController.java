package com.hospital.backend.encounter.controller;

import com.hospital.backend.encounter.common.ClinicalException;
import com.hospital.backend.encounter.common.LoginUser;
import com.hospital.backend.encounter.dto.EncounterDetail;
import com.hospital.backend.encounter.service.EncounterQueryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 3-2 내 진료 기록 (docs/api/03-encounter.md). 환자번호는 세션에서만 꺼낸다. */
@RestController
public class MyEncounterController {
    private final EncounterQueryService queries;

    public MyEncounterController(EncounterQueryService queries) {
        this.queries = queries;
    }

    @GetMapping("/api/me/encounters")
    public List<EncounterDetail> mine(HttpServletRequest request) {
        LoginUser patient = LoginUser.require(request, LoginUser.PATIENT);
        if (patient.patientId() == null) throw ClinicalException.unauthenticated();
        return queries.forPatient(patient.patientId());
    }
}
