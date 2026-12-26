package com.coursoin.hms.patient.repository;

import com.coursoin.hms.patient.domain.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from Patient e where e.id = ?1")
    Optional<Patient> lockForScheduling(Long id);


    Optional<Patient> findByIdAndDeletedAtIsNull(Long id);

    Page<Patient> findAllByDeletedAtIsNull(Pageable pageable);

    @Query("""
            select p from Patient p where p.deletedAt is null and (
                locate(lower(?1), lower(concat(p.firstName, ' ', p.lastName))) > 0 or
                locate(lower(?1), lower(p.medicalRecordNumber)) > 0 or
                locate(lower(?1), lower(p.email)) > 0 or locate(?1, p.phoneNumber) > 0)
            """)
    Page<Patient> search(String term, Pageable pageable);

    Optional<Patient> findByMedicalRecordNumber(String medicalRecordNumber);

    boolean existsByMedicalRecordNumber(String medicalRecordNumber);

    @Query("select count(p) from Patient p where p.active = true and p.deletedAt is null")
    long countActivePatients();
}