package com.hospital.backend.encounter.dto;

import java.time.LocalDateTime;

/** 3-1 응답. paymentId는 함께 만든 '미결제' 결제. 회진이거나 입원을 결정했으면 null. */
public record EncounterCreated(int encounterId, String encounterType, LocalDateTime encounterAt,
                               Integer reservationId, Integer admissionId, boolean admissionDecided,
                               Integer paymentId) {}
