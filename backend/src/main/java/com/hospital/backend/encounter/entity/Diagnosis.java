package com.hospital.backend.encounter.entity;

import com.hospital.backend.encounter.common.YesNoConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 진단: 진료와 질병을 잇고 주진단 여부('Y'/'N')를 기록한다. */
@Entity
@Table(name = "diagnosis")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Diagnosis {
    @EmbeddedId
    private DiagnosisId id;

    @MapsId("encounterId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "encounter_id")
    private Encounter encounter;

    @MapsId("diseaseCode")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "disease_code")
    private Disease disease;

    @Column(name = "is_primary")
    @Convert(converter = YesNoConverter.class)
    private boolean primary;

    Diagnosis(Encounter encounter, Disease disease, boolean primary) {
        this.id = new DiagnosisId(null, disease.getCode());
        this.encounter = encounter;
        this.disease = disease;
        this.primary = primary;
    }
}
