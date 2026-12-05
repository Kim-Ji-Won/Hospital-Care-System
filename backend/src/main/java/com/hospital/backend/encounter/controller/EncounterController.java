package com.hospital.backend.encounter.controller;

import com.hospital.backend.encounter.common.ClinicalException;
import com.hospital.backend.encounter.common.LoginUser;
import com.hospital.backend.encounter.dto.EncounterCreateRequest;
import com.hospital.backend.encounter.dto.EncounterCreated;
import com.hospital.backend.encounter.service.EncounterCommandService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 3-1 진료 기록 저장 (docs/api/03-encounter.md). */
@RestController
public class EncounterController {
    private final EncounterCommandService commands;

    public EncounterController(EncounterCommandService commands) {
        this.commands = commands;
    }

    /** 본문 검사(400)보다 권한 검사(401·403)를 먼저 한다. */
    @ModelAttribute
    void requireDoctor(HttpServletRequest request) {
        LoginUser.require(request, LoginUser.DOCTOR);
    }

    @PostMapping("/api/encounters")
    @ResponseStatus(HttpStatus.CREATED)
    public EncounterCreated create(@RequestBody @Valid EncounterCreateRequest body, HttpServletRequest request) {
        LoginUser doctor = LoginUser.require(request, LoginUser.DOCTOR);
        if (doctor.staffId() == null) throw ClinicalException.unauthenticated();
        return commands.create(doctor.staffId(), body);
    }
}
