package com.hospital.backend.encounter.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 진료. 외래는 예약번호, 회진은 입원번호 중 정확히 하나를 가진다(DB CHECK).
 * 환자·의사·예약·입원은 다른 담당자의 테이블이라 연관관계 없이 번호만 둔다.
 */
@Entity
@Table(name = "encounter")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Encounter {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "encounter_id")
    private Integer id;

    private Integer patientId;
    private Integer doctorId;
    private Integer reservationId;
    private Integer admissionId;
    private LocalDateTime encounterAt;

    @Convert(converter = EncounterType.DbConverter.class)
    private EncounterType encounterType;

    private String symptom;
    private String finding;

    @OneToMany(mappedBy = "encounter", cascade = CascadeType.PERSIST)
    private List<Diagnosis> diagnoses = new ArrayList<>();

    private Encounter(int patientId, int doctorId, Integer reservationId, Integer admissionId,
                      LocalDateTime encounterAt, EncounterType type, String symptom, String finding) {
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.reservationId = reservationId;
        this.admissionId = admissionId;
        this.encounterAt = encounterAt;
        this.encounterType = type;
        this.symptom = symptom;
        this.finding = finding;
    }

    public static Encounter outpatient(int patientId, int doctorId, int reservationId, LocalDateTime at,
                                       String symptom, String finding) {
        return new Encounter(patientId, doctorId, reservationId, null, at, EncounterType.OUTPATIENT, symptom, finding);
    }

    public static Encounter round(int patientId, int doctorId, int admissionId, LocalDateTime at,
                                  String symptom, String finding) {
        return new Encounter(patientId, doctorId, null, admissionId, at, EncounterType.INPATIENT, symptom, finding);
    }

    public void addDiagnosis(Disease disease, boolean primary) {
        diagnoses.add(new Diagnosis(this, disease, primary));
    }

    public boolean isOutpatient() {
        return encounterType == EncounterType.OUTPATIENT;
    }
}
