package com.hospital.backend.encounter.service;

import com.hospital.backend.encounter.common.ClinicalException;
import com.hospital.backend.encounter.common.ClinicalException.Field;
import com.hospital.backend.encounter.common.KoreanEnum;
import com.hospital.backend.encounter.dto.EncounterCreateRequest;
import com.hospital.backend.encounter.dto.EncounterCreateRequest.DiagnosisInput;
import com.hospital.backend.encounter.dto.EncounterCreateRequest.ItemInput;
import com.hospital.backend.encounter.dto.EncounterCreateRequest.PrescriptionInput;
import com.hospital.backend.encounter.dto.EncounterCreated;
import com.hospital.backend.encounter.port.AdmissionPort;
import com.hospital.backend.encounter.port.OutpatientBillingPort;
import com.hospital.backend.encounter.port.ReservationPort;
import com.hospital.backend.encounter.entity.Disease;
import com.hospital.backend.encounter.entity.Encounter;
import com.hospital.backend.encounter.repository.DiseaseRepository;
import com.hospital.backend.encounter.repository.EncounterRepository;
import com.hospital.backend.order.entity.DispenseType;
import com.hospital.backend.order.entity.Drug;
import com.hospital.backend.order.entity.Exam;
import com.hospital.backend.order.entity.ExamItem;
import com.hospital.backend.order.entity.Prescription;
import com.hospital.backend.order.repository.DrugRepository;
import com.hospital.backend.order.repository.ExamItemRepository;
import com.hospital.backend.order.repository.ExamRepository;
import com.hospital.backend.order.repository.PrescriptionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 3-1 진료 기록 저장. 진료·진단·처방·검사 요청, 예약 완료, 외래 청구를 한 트랜잭션으로 묶는다.
 * 어느 단계에서 실패해도 전부 롤백되어, 예약만 '완료'로 남거나 결제 없는 일반 외래가 생기지 않는다.
 */
@Service
public class EncounterCommandService {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private final EncounterRepository encounters;
    private final PrescriptionRepository prescriptions;
    private final ExamRepository exams;
    private final DiseaseRepository diseases;
    private final DrugRepository drugs;
    private final ExamItemRepository examItems;
    private final ReservationPort reservations;
    private final AdmissionPort admissions;
    private final OutpatientBillingPort billing;

    public EncounterCommandService(EncounterRepository encounters, PrescriptionRepository prescriptions,
                                   ExamRepository exams, DiseaseRepository diseases, DrugRepository drugs,
                                   ExamItemRepository examItems, ReservationPort reservations,
                                   AdmissionPort admissions, OutpatientBillingPort billing) {
        this.encounters = encounters;
        this.prescriptions = prescriptions;
        this.exams = exams;
        this.diseases = diseases;
        this.drugs = drugs;
        this.examItems = examItems;
        this.reservations = reservations;
        this.admissions = admissions;
        this.billing = billing;
    }

    @Transactional
    public EncounterCreated create(int doctorId, EncounterCreateRequest request) {
        boolean outpatient = request.reservationId() != null;
        boolean admissionDecided = Boolean.TRUE.equals(request.admissionDecided());
        validateShape(request, outpatient, admissionDecided);
        var refs = loadReferences(request);

        LocalDateTime now = LocalDateTime.now(SEOUL).withNano(0);
        int patientId;
        LocalDateTime encounterAt;
        if (outpatient) {
            var reservation = reservations.lockForEncounter(request.reservationId())
                    .orElseThrow(() -> ClinicalException.notFound("없는 예약번호입니다."));
            if (!"예약".equals(reservation.status())) {
                throw ClinicalException.invalidStatus("'예약' 상태인 예약만 진료할 수 있습니다.", null);
            }
            patientId = reservation.patientId();
            if (admissionDecided) {
                admissions.findActiveByPatient(patientId).ifPresent(active -> {
                    throw new ClinicalException(HttpStatus.CONFLICT, "ALREADY_ADMITTED", "이미 입원 중인 환자입니다.",
                            Map.of("admissionId", active.admissionId(), "roomNo", active.roomNo()));
                });
            }
            encounterAt = now;
        } else {
            var admission = admissions.find(request.admissionId())
                    .orElseThrow(() -> ClinicalException.notFound("없는 입원번호입니다."));
            if (admission.dischargedAt() != null) {
                throw ClinicalException.invalidStatus("이미 퇴원한 입원입니다.", null);
            }
            encounterAt = request.encounterAt() == null ? now : request.encounterAt().withNano(0);
            if (encounterAt.isBefore(admission.admittedAt()) || encounterAt.isAfter(now)) {
                throw ClinicalException.invalid("encounterAt", "회진 일시는 입원일시 이후, 지금 이전이어야 합니다.");
            }
            patientId = admission.patientId();
        }

        String symptom = request.symptom() == null || request.symptom().isBlank() ? null : request.symptom().strip();
        String finding = request.finding().strip();
        Encounter encounter = outpatient
                ? Encounter.outpatient(patientId, doctorId, request.reservationId(), encounterAt, symptom, finding)
                : Encounter.round(patientId, doctorId, request.admissionId(), encounterAt, symptom, finding);
        for (var diagnosis : request.diagnosesOrEmpty()) {
            encounter.addDiagnosis(refs.diseases().get(diagnosis.diseaseCode()), diagnosis.isPrimary());
        }
        encounters.save(encounter);
        for (var input : request.prescriptionsOrEmpty()) {
            var prescription = new Prescription(encounter,
                    KoreanEnum.find(DispenseType.class, input.dispenseType()).orElseThrow(), now);
            for (var item : input.items()) {
                prescription.addItem(refs.drugs().get(item.drugCode()), item.dose(), item.timesPerDay(),
                        item.durationDays(), item.instruction().strip());
            }
            prescriptions.save(prescription);
        }
        for (var input : request.examsOrEmpty()) {
            exams.save(Exam.request(encounter, refs.examItems().get(input.examCode()), now));
        }
        int encounterId = encounter.getId();

        Integer paymentId = null;
        if (outpatient) {
            reservations.complete(request.reservationId());
            paymentId = billing.createForEncounter(encounterId, admissionDecided);
        }
        return new EncounterCreated(encounterId, encounter.getEncounterType().label(), encounterAt,
                request.reservationId(), request.admissionId(), admissionDecided, paymentId);
    }

    /** 외래·회진에 따라 달라지는 규칙과 중복 검사. 문제를 모두 모아 한 번에 400으로 돌려준다. */
    private static void validateShape(EncounterCreateRequest request, boolean outpatient, boolean admissionDecided) {
        List<Field> fields = new ArrayList<>();
        if ((request.reservationId() == null) == (request.admissionId() == null)) {
            fields.add(new Field("reservationId", "예약번호와 입원번호 중 하나만 넣으세요."));
            throw ClinicalException.invalid(fields);
        }
        var diagnoses = request.diagnosesOrEmpty();
        if (outpatient) {
            if (request.encounterAt() != null) {
                fields.add(new Field("encounterAt", "외래 진료일시는 저장한 시각으로 정해집니다."));
            }
            if (diagnoses.isEmpty()) {
                fields.add(new Field("diagnoses", "진단을 1건 이상 넣으세요."));
            }
        } else if (admissionDecided) {
            fields.add(new Field("admissionDecided", "회진에서는 입원을 결정하지 않습니다."));
        }
        if (!diagnoses.isEmpty()) {
            long primaries = diagnoses.stream().filter(d -> Boolean.TRUE.equals(d.isPrimary())).count();
            if (primaries != 1) fields.add(new Field("diagnoses", "주진단을 정확히 1건 고르세요."));
        }
        duplicates(diagnoses.stream().map(DiagnosisInput::diseaseCode).toList(), "diagnoses[%d].diseaseCode",
                "같은 질병을 두 번 넣었습니다.", fields);

        var prescriptions = request.prescriptionsOrEmpty();
        duplicates(prescriptions.stream().map(PrescriptionInput::dispenseType).toList(),
                "prescriptions[%d].dispenseType", "처방구분마다 처방전은 1건입니다.", fields);
        for (int i = 0; i < prescriptions.size(); i++) {
            var prescription = prescriptions.get(i);
            if (!outpatient && "원외".equals(prescription.dispenseType())) {
                fields.add(new Field("prescriptions[" + i + "].dispenseType", "회진은 원내 처방만 할 수 있습니다."));
            }
            if (prescription.items() != null) {
                duplicates(prescription.items().stream().map(ItemInput::drugCode).toList(),
                        "prescriptions[" + i + "].items[%d].drugCode", "같은 약품을 두 번 넣었습니다.", fields);
            }
        }
        duplicates(request.examsOrEmpty().stream().map(EncounterCreateRequest.ExamInput::examCode).toList(),
                "exams[%d].examCode", "같은 검사를 두 번 넣었습니다.", fields);
        if (!fields.isEmpty()) throw ClinicalException.invalid(fields);
    }

    private static void duplicates(List<String> codes, String pathFormat, String reason, List<Field> fields) {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < codes.size(); i++) {
            if (codes.get(i) != null && !seen.add(codes.get(i))) {
                fields.add(new Field(pathFormat.formatted(i), reason));
            }
        }
    }

    private record References(Map<String, Disease> diseases, Map<String, Drug> drugs, Map<String, ExamItem> examItems) {}

    /** 질병·약품·검사 기준정보를 테이블마다 한 번씩 읽고, 없는 코드는 칸 이름과 함께 400으로 돌려준다. */
    private References loadReferences(EncounterCreateRequest request) {
        List<Field> fields = new ArrayList<>();
        var diagnoses = request.diagnosesOrEmpty();
        Map<String, Disease> diseaseMap = diseases.findAllById(distinct(diagnoses.stream()
                .map(DiagnosisInput::diseaseCode).toList())).stream()
                .collect(Collectors.toMap(Disease::getCode, Function.identity()));
        for (int i = 0; i < diagnoses.size(); i++) {
            if (!diseaseMap.containsKey(diagnoses.get(i).diseaseCode())) {
                fields.add(new Field("diagnoses[" + i + "].diseaseCode", "등록되지 않은 질병코드입니다."));
            }
        }
        var prescriptionInputs = request.prescriptionsOrEmpty();
        Map<String, Drug> drugMap = drugs.findAllById(distinct(prescriptionInputs.stream()
                .flatMap(p -> p.items().stream()).map(ItemInput::drugCode).toList())).stream()
                .collect(Collectors.toMap(Drug::getCode, Function.identity()));
        for (int i = 0; i < prescriptionInputs.size(); i++) {
            var items = prescriptionInputs.get(i).items();
            for (int j = 0; j < items.size(); j++) {
                if (!drugMap.containsKey(items.get(j).drugCode())) {
                    fields.add(new Field("prescriptions[" + i + "].items[" + j + "].drugCode", "등록되지 않은 약품코드입니다."));
                }
            }
        }
        var examInputs = request.examsOrEmpty();
        Map<String, ExamItem> itemMap = examItems.findAllById(distinct(examInputs.stream()
                .map(EncounterCreateRequest.ExamInput::examCode).toList())).stream()
                .collect(Collectors.toMap(ExamItem::getCode, Function.identity()));
        for (int i = 0; i < examInputs.size(); i++) {
            if (!itemMap.containsKey(examInputs.get(i).examCode())) {
                fields.add(new Field("exams[" + i + "].examCode", "등록되지 않은 검사코드입니다."));
            }
        }
        if (!fields.isEmpty()) throw ClinicalException.invalid(fields);
        return new References(diseaseMap, drugMap, itemMap);
    }

    private static List<String> distinct(List<String> codes) {
        return codes.stream().filter(Objects::nonNull).distinct().toList();
    }
}
