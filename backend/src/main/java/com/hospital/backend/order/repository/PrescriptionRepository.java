package com.hospital.backend.order.repository;

import com.hospital.backend.order.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Integer> {
    /** 처방상세와 약품까지 한 번에 읽는다. */
    @Query("""
            select distinct p from Prescription p join fetch p.items i join fetch i.drug
            where p.encounter.id in :encounterIds
            order by p.id
            """)
    List<Prescription> findWithItemsByEncounterIds(@Param("encounterIds") Collection<Integer> encounterIds);
}
