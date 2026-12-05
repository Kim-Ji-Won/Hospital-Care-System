package com.hospital.backend.order.repository;

import com.hospital.backend.order.entity.Drug;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DrugRepository extends JpaRepository<Drug, String> {
    List<Drug> findAllByOrderByCode();

    /** 약품명·약품코드·성분에 들어간 것. 패턴은 SearchTerm으로 만든다('!' 이스케이프). */
    @Query("""
            select d from Drug d
            where d.name like :pattern escape '!' or d.code like :pattern escape '!' or d.ingredient like :pattern escape '!'
            order by d.code
            """)
    List<Drug> search(@Param("pattern") String pattern);
}
