package com.hospital.backend.order.controller;

import com.hospital.backend.encounter.common.LoginUser;
import com.hospital.backend.order.dto.DrugView;
import com.hospital.backend.order.dto.ExamItemView;
import com.hospital.backend.order.service.MasterDataService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 4-6 약품 검색, 4-7 검사항목 검색 (docs/api/04-order.md). */
@RestController
public class MasterDataController {
    private final MasterDataService masterData;

    public MasterDataController(MasterDataService masterData) {
        this.masterData = masterData;
    }

    @GetMapping("/api/drugs")
    public List<DrugView> drugs(@RequestParam(required = false) String q, HttpServletRequest request) {
        LoginUser.requireClinicalStaff(request);
        return masterData.drugs(q);
    }

    @GetMapping("/api/exam-items")
    public List<ExamItemView> examItems(@RequestParam(required = false) String q, HttpServletRequest request) {
        LoginUser.requireClinicalStaff(request);
        return masterData.examItems(q);
    }
}
