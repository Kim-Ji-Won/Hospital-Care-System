package com.hospital.backend.encounter.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** 진단의 복합키 (진료번호, 질병코드). 진료번호는 @MapsId로 채워진다. */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DiagnosisId implements Serializable {
    @Column(name = "encounter_id")
    private Integer encounterId;

    @Column(name = "disease_code")
    private String diseaseCode;

    DiagnosisId(Integer encounterId, String diseaseCode) {
        this.encounterId = encounterId;
        this.diseaseCode = diseaseCode;
    }
}
