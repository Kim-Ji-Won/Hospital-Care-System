package com.hospital.backend.order.repository;

import com.hospital.backend.order.entity.ExamItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExamItemRepository extends JpaRepository<ExamItem, String> {
    List<ExamItem> findAllByOrderByCode();

    /** 검사명·검사코드에 들어간 것. */
    @Query("""
            select i from ExamItem i
            where i.name like :pattern escape '!' or i.code like :pattern escape '!'
            order by i.code
            """)
    List<ExamItem> search(@Param("pattern") String pattern);
}
