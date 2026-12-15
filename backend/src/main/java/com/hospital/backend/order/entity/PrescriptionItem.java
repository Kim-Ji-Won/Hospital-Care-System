package com.hospital.backend.order.entity;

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

import java.math.BigDecimal;

/** 처방상세: 약품, 1회 투여량, 1일 투여횟수, 투약일수. 같은 처방전에 약품 중복 불가(PK). */
@Entity
@Table(name = "prescription_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PrescriptionItem {
    @EmbeddedId
    private PrescriptionItemId id;

    @MapsId("prescriptionId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prescription_id")
    private Prescription prescription;

    @MapsId("drugCode")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "drug_code")
    private Drug drug;

    private BigDecimal dose;
    private int timesPerDay;
    private int durationDays;
    private String instruction;

    PrescriptionItem(Prescription prescription, Drug drug, BigDecimal dose, int timesPerDay, int durationDays,
                     String instruction) {
        this.id = new PrescriptionItemId(null, drug.getCode());
        this.prescription = prescription;
        this.drug = drug;
        this.dose = dose;
        this.timesPerDay = timesPerDay;
        this.durationDays = durationDays;
        this.instruction = instruction;
    }
}
