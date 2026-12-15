package com.hospital.backend.encounter.controller;

import com.hospital.backend.encounter.common.LoginUser;
import com.hospital.backend.encounter.dto.DiseaseView;
import com.hospital.backend.encounter.service.DiseaseService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 4-5 질병 검색 (docs/api/04-order.md). 질병 테이블은 encounter 패키지 소속. */
@RestController
@RequestMapping("/api/diseases")
public class DiseaseController {
    private final DiseaseService diseases;

    public DiseaseController(DiseaseService diseases) {
        this.diseases = diseases;
    }

    @GetMapping
    public List<DiseaseView> search(@RequestParam(required = false) String q, HttpServletRequest request) {
        LoginUser.requireClinicalStaff(request);
        return diseases.search(q);
    }
}
