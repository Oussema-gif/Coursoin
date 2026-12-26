package com.coursoin.hms.medicalrecord.repository;

import com.coursoin.hms.medicalrecord.domain.MedicalRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalRecordRepository
        extends JpaRepository<MedicalRecord, Long> {
    boolean existsByIdAndPatientId(Long id, Long patientId);

    Page<MedicalRecord> findAllByPatientId(
            Long patientId,
            Pageable pageable);

    Page<MedicalRecord> findAllByDoctorId(
            Long doctorId,
            Pageable pageable);
}
