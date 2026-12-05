package com.hospital.backend.member.service;

import com.hospital.backend.global.error.ApiException;
import com.hospital.backend.member.dto.DepartmentView;
import com.hospital.backend.member.dto.PatientDetail;
import com.hospital.backend.member.dto.PatientProfile;
import com.hospital.backend.member.repository.MemberRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MemberService {
    private final MemberRepository members;
    private final Clock clock;

    public MemberService(MemberRepository members, Clock clock) {
        this.members = members;
        this.clock = clock;
    }

    public PatientProfile profile(int patientId) {
        return members.findProfile(patientId).orElseThrow(() -> ApiException.notFound("없는 환자번호입니다."));
    }

    public PatientDetail patientDetail(int patientId) {
        return new PatientDetail(profile(patientId),
                members.findLastEncounter(patientId).orElse(null),
                members.findNextReservation(patientId, LocalDateTime.now(clock)).orElse(null),
                members.findCurrentAdmission(patientId).orElse(null));
    }

    public List<DepartmentView> departments() {
        return members.findDepartments();
    }
}
