package com.hospital.backend.order.repository;

import com.hospital.backend.order.entity.Exam;
import com.hospital.backend.order.entity.ExamStatus;
import com.hospital.backend.order.entity.ResultFlag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExamRepository extends JpaRepository<Exam, Integer> {

    @Query("select x from Exam x join fetch x.encounter join fetch x.item where x.id = :examId")
    Optional<Exam> findDetail(@Param("examId") int examId);

    /** 요청한 진료의 의사가 이 목록에 있는 검사. 요청일시 오름차순. */
    @Query("""
            select x from Exam x join fetch x.encounter e join fetch x.item
            where e.doctorId in :doctorIds
            order by x.requestedAt, x.id
            """)
    List<Exam> findByRequestDoctors(@Param("doctorIds") Collection<Integer> doctorIds);

    @Query("""
            select x from Exam x join fetch x.encounter e join fetch x.item
            where e.doctorId in :doctorIds and x.status = :status
            order by x.requestedAt, x.id
            """)
    List<Exam> findByRequestDoctorsAndStatus(@Param("doctorIds") Collection<Integer> doctorIds,
                                             @Param("status") ExamStatus status);

    /** 환자의 검사. 검사에는 환자번호가 없어 진료를 거쳐 찾는다. 시행일시 내림차순. */
    @Query("""
            select x from Exam x join fetch x.encounter e join fetch x.item
            where e.patientId = :patientId and x.status = :status
            order by x.performedAt desc, x.id desc
            """)
    List<Exam> findByPatientAndStatus(@Param("patientId") int patientId, @Param("status") ExamStatus status);

    @Query("""
            select x from Exam x join fetch x.item
            where x.encounter.id in :encounterIds
            order by x.requestedAt, x.id
            """)
    List<Exam> findWithItemByEncounterIds(@Param("encounterIds") Collection<Integer> encounterIds);

    /**
     * 상태를 from → to로 바꾸며 시각을 남긴다(시행). 현재 상태를 조건으로 걸어 동시 요청 중 하나만 바뀐다.
     * 바뀐 행 수(0 또는 1)를 돌려준다.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Exam x set x.status = :to, x.performedAt = :at
            where x.id = :examId and x.status = :from
            """)
    int markPerformed(@Param("examId") int examId, @Param("from") ExamStatus from, @Param("to") ExamStatus to,
                      @Param("at") LocalDateTime at);

    /** 판독 결과를 넣고 상태를 from → to로 바꾼다. 바뀐 행 수(0 또는 1)를 돌려준다. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Exam x set x.status = :to, x.resultValue = :value, x.resultFlag = :flag,
                x.readingNote = :note, x.readerId = :readerId
            where x.id = :examId and x.status = :from
            """)
    int markCompleted(@Param("examId") int examId, @Param("from") ExamStatus from, @Param("to") ExamStatus to,
                      @Param("value") BigDecimal value, @Param("flag") ResultFlag flag, @Param("note") String note,
                      @Param("readerId") int readerId);
}
