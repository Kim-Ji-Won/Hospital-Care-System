package com.hospital.backend.encounter.service;

import com.hospital.backend.encounter.dto.EncounterDetail;
import com.hospital.backend.encounter.entity.Encounter;
import com.hospital.backend.encounter.port.AdmissionPort;
import com.hospital.backend.encounter.port.OutpatientBillingPort;
import com.hospital.backend.encounter.port.PeopleDirectory;
import com.hospital.backend.encounter.repository.DiagnosisRepository;
import com.hospital.backend.encounter.repository.EncounterRepository;
import com.hospital.backend.order.entity.ExamStatus;
import com.hospital.backend.order.repository.ExamRepository;
import com.hospital.backend.order.repository.PrescriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 진료 상세 객체 조회. 진료 목록 1번 + 진단·처방·검사를 진료번호 IN 조회로 한 번씩 읽어
 * 진료 건수만큼 쿼리가 늘지 않게 한다.
 */
@Service
@Transactional(readOnly = true)
public class EncounterQueryService {
    private final EncounterRepository encounters;
    private final DiagnosisRepository diagnoses;
    private final PrescriptionRepository prescriptions;
    private final ExamRepository exams;
    private final PeopleDirectory people;
    private final AdmissionPort admissions;
    private final OutpatientBillingPort billing;

    public EncounterQueryService(EncounterRepository encounters, DiagnosisRepository diagnoses,
                                 PrescriptionRepository prescriptions, ExamRepository exams, PeopleDirectory people,
                                 AdmissionPort admissions, OutpatientBillingPort billing) {
        this.encounters = encounters;
        this.diagnoses = diagnoses;
        this.prescriptions = prescriptions;
        this.exams = exams;
        this.people = people;
        this.admissions = admissions;
        this.billing = billing;
    }

    /** 3-2. 환자 본인의 외래·회진 기록. 진료일시 내림차순, 검사는 '완료'만, editable은 항상 false. */
    public List<EncounterDetail> forPatient(int patientId) {
        return toDetails(encounters.findByPatientIdOrderByEncounterAtDescIdDesc(patientId), true);
    }

    private List<EncounterDetail> toDetails(List<Encounter> found, boolean completedExamsOnly) {
        if (found.isEmpty()) return List.of();
        List<Integer> ids = found.stream().map(Encounter::getId).toList();

        Map<Integer, List<EncounterDetail.Diagnosis>> diagnosisMap = new HashMap<>();
        diagnoses.findWithDiseaseByEncounterIds(ids).forEach(g -> diagnosisMap
                .computeIfAbsent(g.getId().getEncounterId(), k -> new ArrayList<>())
                .add(new EncounterDetail.Diagnosis(g.getDisease().getCode(), g.getDisease().getName(), g.isPrimary())));

        Map<Integer, List<EncounterDetail.Prescription>> prescriptionMap = new HashMap<>();
        prescriptions.findWithItemsByEncounterIds(ids).forEach(p -> prescriptionMap
                .computeIfAbsent(p.getEncounter().getId(), k -> new ArrayList<>())
                .add(new EncounterDetail.Prescription(p.getId(), p.getDispenseType().label(), p.getPrescribedAt(),
                        p.getItems().stream().map(i -> new EncounterDetail.Item(i.getDrug().getCode(),
                                i.getDrug().getName(), i.getDrug().getUnit(), i.getDose(), i.getTimesPerDay(),
                                i.getDurationDays(), i.getInstruction())).toList())));

        Map<Integer, List<EncounterDetail.Exam>> examMap = new HashMap<>();
        exams.findWithItemByEncounterIds(ids).stream()
                .filter(x -> !completedExamsOnly || x.getStatus() == ExamStatus.COMPLETED)
                .forEach(x -> examMap.computeIfAbsent(x.getEncounter().getId(), k -> new ArrayList<>())
                        .add(new EncounterDetail.Exam(x.getId(), x.getItem().getCode(), x.getItem().getName(),
                                x.getItem().getCategory().label(), x.getStatus().label(), x.getRequestedAt())));

        var patients = people.patients(found.stream().map(Encounter::getPatientId).distinct().toList());
        var doctors = people.staff(found.stream().map(Encounter::getDoctorId).distinct().toList());
        // 입원 결정 여부는 저장 칸이 없어 계산한다: 외래이면서 입원의 결정진료이거나,
        // 아직 입원도 취소되지 않은 결제도 없는 경우(=입원 배정 대기, 5-2와 같은 조건).
        var admitted = admissions.decisionEncountersWithAdmission(ids);
        var paid = billing.encountersWithActivePayment(ids);

        return found.stream().map(e -> {
            var doctor = doctors.get(e.getDoctorId());
            boolean decided = e.isOutpatient() && (admitted.contains(e.getId()) || !paid.contains(e.getId()));
            return new EncounterDetail(e.getId(), e.getEncounterType().label(), e.getEncounterAt(),
                    patients.get(e.getPatientId()), e.getDoctorId(),
                    doctor == null ? null : doctor.name(), doctor == null ? null : doctor.departmentCode(),
                    doctor == null ? null : doctor.departmentName(), e.getReservationId(), e.getAdmissionId(),
                    e.getSymptom(), e.getFinding(),
                    diagnosisMap.getOrDefault(e.getId(), List.of()),
                    prescriptionMap.getOrDefault(e.getId(), List.of()),
                    examMap.getOrDefault(e.getId(), List.of()),
                    decided, false);
        }).toList();
    }
}
