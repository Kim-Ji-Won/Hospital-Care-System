package com.hospital.backend.order.dto;

/** 4-6 약품 검색의 한 항목. */
public record DrugView(String drugCode, String name, String ingredient, String form, String unit, int unitPrice) {}
