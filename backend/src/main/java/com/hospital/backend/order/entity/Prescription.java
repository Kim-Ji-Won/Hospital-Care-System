package com.hospital.backend.order.entity;

import com.hospital.backend.encounter.entity.Encounter;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 처방전. 처방상세가 1건 이상 있어야 한다(요청 검사에서 확인). */
@Entity
@Table(name = "prescription")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Prescription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "prescription_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "encounter_id")
    private Encounter encounter;

    private LocalDateTime prescribedAt;

    @Convert(converter = DispenseType.DbConverter.class)
    private DispenseType dispenseType;

    @OneToMany(mappedBy = "prescription", cascade = CascadeType.PERSIST)
    @OrderBy("id.drugCode")
    private List<PrescriptionItem> items = new ArrayList<>();

    public Prescription(Encounter encounter, DispenseType dispenseType, LocalDateTime prescribedAt) {
        this.encounter = encounter;
        this.dispenseType = dispenseType;
        this.prescribedAt = prescribedAt;
    }

    public void addItem(Drug drug, BigDecimal dose, int timesPerDay, int durationDays, String instruction) {
        items.add(new PrescriptionItem(this, drug, dose, timesPerDay, durationDays, instruction));
    }
}
