package com.hospital.backend.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 검사항목 (기준정보). 영상·기능 검사는 참고치·단위가 NULL. */
@Entity
@Table(name = "exam_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExamItem {
    @Id
    @Column(name = "exam_code")
    private String code;

    private String name;

    @Convert(converter = ExamCategory.DbConverter.class)
    private ExamCategory category;

    private String referenceRange;
    private String unit;
    private int fee;
}
