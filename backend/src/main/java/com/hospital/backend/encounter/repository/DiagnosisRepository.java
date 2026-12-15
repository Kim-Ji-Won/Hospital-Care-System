package com.hospital.backend.encounter.repository;

import com.hospital.backend.encounter.entity.Diagnosis;
import com.hospital.backend.encounter.entity.DiagnosisId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface DiagnosisRepository extends JpaRepository<Diagnosis, DiagnosisId> {
    /** 주진단이 맨 앞, 나머지는 질병코드 순. */
    @Query("""
            select g from Diagnosis g join fetch g.disease
            where g.encounter.id in :encounterIds
            order by case when g.primary = true then 0 else 1 end, g.id.diseaseCode
            """)
    List<Diagnosis> findWithDiseaseByEncounterIds(@Param("encounterIds") Collection<Integer> encounterIds);
}
