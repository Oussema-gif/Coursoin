package com.coursoin.hms.doctor.repository;

import com.coursoin.hms.doctor.domain.Doctor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from Doctor e where e.id = ?1")
    Optional<Doctor> lockForScheduling(Long id);


    Optional<Doctor> findByIdAndActiveTrue(Long id);

    Page<Doctor> findAllByActiveTrue(Pageable pageable);

    Optional<Doctor> findByProfessionalRegistrationNumber(
            String professionalRegistrationNumber);

    boolean existsByProfessionalRegistrationNumber(
            String professionalRegistrationNumber);
}
