package com.hospital.backend.order.entity;

import com.hospital.backend.encounter.entity.Encounter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 검사. 상태 변경(시행·완료)은 동시 요청을 막으려고 ExamRepository의 조건부 UPDATE로 한다.
 * 판독자는 의료진 테이블(배성진님)이라 번호만 둔다.
 */
@Entity
@Table(name = "exam")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Exam {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exam_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "encounter_id")
    private Encounter encounter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_code")
    private ExamItem item;

    private Integer readerId;
    private LocalDateTime requestedAt;
    private LocalDateTime performedAt;

    @Convert(converter = ExamStatus.DbConverter.class)
    private ExamStatus status;

    private BigDecimal resultValue;

    @Convert(converter = ResultFlag.DbConverter.class)
    private ResultFlag resultFlag;

    private String readingNote;

    /** 진료 저장(3-1) 때 '요청' 상태로 만든다. */
    public static Exam request(Encounter encounter, ExamItem item, LocalDateTime requestedAt) {
        Exam exam = new Exam();
        exam.encounter = encounter;
        exam.item = item;
        exam.requestedAt = requestedAt;
        exam.status = ExamStatus.REQUESTED;
        return exam;
    }
}
