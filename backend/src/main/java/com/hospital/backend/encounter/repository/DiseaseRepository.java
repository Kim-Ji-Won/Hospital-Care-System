package com.hospital.backend.encounter.repository;

import com.hospital.backend.encounter.dto.DiseaseView;
import com.hospital.backend.encounter.entity.Disease;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DiseaseRepository extends JpaRepository<Disease, String> {
    String VIEW = """
            select new com.hospital.backend.encounter.dto.DiseaseView(
                d.code, d.name, (select count(g) from Diagnosis g where g.disease = d))
            from Disease d
            """;

    @Query(VIEW + " order by d.code")
    List<DiseaseView> findAllViews();

    /** 질병코드로 시작하거나 질병명에 들어간 것. 패턴은 SearchTerm으로 만든다('!' 이스케이프). */
    @Query(VIEW + " where d.code like :prefix escape '!' or d.name like :contains escape '!' order by d.code")
    List<DiseaseView> searchViews(@Param("prefix") String prefix, @Param("contains") String contains);
}
