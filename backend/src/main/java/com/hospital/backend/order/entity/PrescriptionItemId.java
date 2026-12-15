package com.hospital.backend.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** 처방상세의 복합키 (처방번호, 약품코드). 처방번호는 @MapsId로 채워진다. */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PrescriptionItemId implements Serializable {
    @Column(name = "prescription_id")
    private Integer prescriptionId;

    @Column(name = "drug_code")
    private String drugCode;

    PrescriptionItemId(Integer prescriptionId, String drugCode) {
        this.prescriptionId = prescriptionId;
        this.drugCode = drugCode;
    }
}
