package com.hospital.backend.member.dto;

import java.time.LocalDate;

/** 1-5 내 정보. 비밀번호해시는 어디서도 내보내지 않는다. */
public record PatientProfile(int patientId, String name, LocalDate birthDate, String gender, String phone,
                             String address, String bloodType, String loginId) {}
