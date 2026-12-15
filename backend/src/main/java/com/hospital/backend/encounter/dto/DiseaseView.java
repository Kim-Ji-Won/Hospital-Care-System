package com.hospital.backend.encounter.dto;

/** 4-5 질병 검색의 한 항목. usageCount는 진단에 쓰인 횟수. */
public record DiseaseView(String diseaseCode, String name, long usageCount) {}
