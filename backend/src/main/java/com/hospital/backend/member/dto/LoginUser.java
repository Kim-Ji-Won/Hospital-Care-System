package com.hospital.backend.member.dto;

/** 로그인 사용자 객체 (1-1, 1-3, 1-4 응답). */
public record LoginUser(String role, Integer patientId, Integer staffId, String loginId, String name,
                        String position, String departmentCode, String departmentName) {}
