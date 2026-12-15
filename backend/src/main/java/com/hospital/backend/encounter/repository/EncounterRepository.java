package com.hospital.backend.encounter.repository;

import com.hospital.backend.encounter.entity.Encounter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EncounterRepository extends JpaRepository<Encounter, Integer> {
    /** 환자의 외래·회진. 진료일시 내림차순. */
    List<Encounter> findByPatientIdOrderByEncounterAtDescIdDesc(int patientId);
}
