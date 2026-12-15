package com.hospital.backend.order.dto;

/** 4-7 검사항목 검색의 한 항목. 영상·기능 검사는 referenceRange, unit이 null. */
public record ExamItemView(String examCode, String name, String category, String referenceRange, String unit, int fee) {}
