package com.hospital.backend.order.controller;

import com.hospital.backend.encounter.common.ClinicalException;
import com.hospital.backend.encounter.common.LoginUser;
import com.hospital.backend.order.dto.CompleteExamRequest;
import com.hospital.backend.order.dto.ExamView;
import com.hospital.backend.order.dto.MyExamView;
import com.hospital.backend.order.service.ExamService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 4-1 검사 목록, 4-2 시행, 4-3 판독, 4-4 내 검사 결과 (docs/api/04-order.md). */
@RestController
public class ExamController {
    private final ExamService exams;

    public ExamController(ExamService exams) {
        this.exams = exams;
    }

    @GetMapping("/api/exams")
    public List<ExamView> list(@RequestParam(required = false) String status, HttpServletRequest request) {
        LoginUser user = LoginUser.requireClinicalStaff(request);
        return exams.listForDepartment(staffId(user), status);
    }

    @PostMapping("/api/exams/{examId}/perform")
    public ExamView perform(@PathVariable int examId, HttpServletRequest request) {
        LoginUser.requireClinicalStaff(request);
        return exams.perform(examId);
    }

    @PostMapping("/api/exams/{examId}/complete")
    public ExamView complete(@PathVariable int examId, @RequestBody CompleteExamRequest body,
                             HttpServletRequest request) {
        LoginUser user = LoginUser.require(request, LoginUser.DOCTOR);
        return exams.complete(examId, staffId(user), body);
    }

    @GetMapping("/api/me/exams")
    public List<MyExamView> mine(HttpServletRequest request) {
        LoginUser user = LoginUser.require(request, LoginUser.PATIENT);
        if (user.patientId() == null) throw ClinicalException.unauthenticated();
        return exams.listCompletedForPatient(user.patientId());
    }

    private static int staffId(LoginUser user) {
        if (user.staffId() == null) throw ClinicalException.unauthenticated();
        return user.staffId();
    }
}
