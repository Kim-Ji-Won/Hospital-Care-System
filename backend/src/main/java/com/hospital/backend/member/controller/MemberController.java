package com.hospital.backend.member.controller;

import com.hospital.backend.global.auth.Auth;
import com.hospital.backend.member.dto.DepartmentView;
import com.hospital.backend.member.dto.PatientDetail;
import com.hospital.backend.member.dto.PatientProfile;
import com.hospital.backend.member.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class MemberController {
    private final MemberService members;

    public MemberController(MemberService members) {
        this.members = members;
    }

    @GetMapping("/api/me/profile")
    public PatientProfile myProfile(HttpServletRequest request) {
        return members.profile(Auth.require(request, "환자").patientId());
    }

    @GetMapping("/api/patients/{patientId}")
    public PatientDetail patient(@PathVariable int patientId, HttpServletRequest request) {
        Auth.require(request, "의사", "간호사", "원무");
        return members.patientDetail(patientId);
    }

    @GetMapping("/api/departments")
    public List<DepartmentView> departments(HttpServletRequest request) {
        Auth.current(request);
        return members.departments();
    }
}
