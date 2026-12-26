package com.coursoin.hms.prescription.repository;

import com.coursoin.hms.prescription.domain.PrescriptionItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PrescriptionItemRepository
        extends JpaRepository<PrescriptionItem, Long> {

    List<PrescriptionItem>
    findAllByPrescriptionIdOrderByIdAsc(
            Long prescriptionId);
    List<PrescriptionItem> findAllByPrescriptionIdInOrderByIdAsc(List<Long> ids);
}
