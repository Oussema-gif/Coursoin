package com.coursoin.hms.diagnosis.dto;

import com.coursoin.hms.diagnosis.domain.DiagnosisType;

import java.time.Instant;

public record DiagnosisResponse(
        Long id,
        Long medicalRecordId,
        String codeSystem,
        String diagnosisCode,
        String description,
        DiagnosisType diagnosisType,
        boolean primary,
        Instant createdAt,
        Instant updatedAt
) {
}
