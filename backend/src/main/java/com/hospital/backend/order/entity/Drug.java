package com.hospital.backend.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 약품 (기준정보). */
@Entity
@Table(name = "drug")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Drug {
    @Id
    @Column(name = "drug_code")
    private String code;

    private String name;
    private String ingredient;
    private String form;
    private String unit;
    private int unitPrice;
}
