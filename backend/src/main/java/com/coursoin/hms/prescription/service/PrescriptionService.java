package com.coursoin.hms.prescription.service;
import com.coursoin.hms.appointment.repository.AppointmentRepository;
import com.coursoin.hms.medicalrecord.repository.MedicalRecordRepository;

import com.coursoin.hms.audit.repository.AuditLogRepository;

import com.coursoin.hms.exception.ResourceNotFoundException;
import com.coursoin.hms.inventory.domain.InventoryBatch;
import com.coursoin.hms.inventory.domain.StockMovement;
import com.coursoin.hms.inventory.repository.InventoryBatchRepository;
import com.coursoin.hms.inventory.repository.StockMovementRepository;
import com.coursoin.hms.medicine.domain.Medicine;
import com.coursoin.hms.medicine.repository.MedicineRepository;
import com.coursoin.hms.prescription.domain.Prescription;
import com.coursoin.hms.prescription.domain.PrescriptionItem;
import com.coursoin.hms.prescription.domain.PrescriptionStatus;
import com.coursoin.hms.prescription.dto.CancelPrescriptionRequest;
import com.coursoin.hms.prescription.dto.CreatePrescriptionRequest;
import com.coursoin.hms.prescription.dto.PrescriptionResponse;
import com.coursoin.hms.prescription.repository.PrescriptionItemRepository;
import com.coursoin.hms.prescription.repository.PrescriptionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class PrescriptionService {
    private final AppointmentRepository appointments;
    private final MedicalRecordRepository records;
    private final AuditLogRepository audit;

    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository itemRepository;
    private final MedicineRepository medicineRepository;
    private final InventoryBatchRepository batchRepository;
    private final StockMovementRepository movementRepository;

    public PrescriptionService(
            AppointmentRepository appointments,
            MedicalRecordRepository records,
            AuditLogRepository audit,
            PrescriptionRepository prescriptionRepository,
            PrescriptionItemRepository itemRepository,
            MedicineRepository medicineRepository,
            InventoryBatchRepository batchRepository,
            StockMovementRepository movementRepository) {

        this.appointments = appointments;
        this.records = records;
        this.audit = audit;
        this.prescriptionRepository = prescriptionRepository;
        this.itemRepository = itemRepository;
        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.movementRepository = movementRepository;
    }

    public PrescriptionResponse create(
            CreatePrescriptionRequest input,
            Long actorUserId) {

        if (input.appointmentId() != null) {
            appointments.findById(input.appointmentId())
                    .filter(visit -> input.patientId().equals(visit.getPatientId())
                            && input.doctorId().equals(visit.getDoctorId()))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Appointment must match the patient and prescribing doctor"));
        }
        if (input.medicalRecordId() != null) {
            records.findById(input.medicalRecordId())
                    .filter(record -> input.patientId().equals(record.getPatientId())
                            && input.doctorId().equals(record.getDoctorId())
                            && (input.appointmentId() == null
                                || input.appointmentId().equals(record.getAppointmentId())))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Record must match the patient, prescribing doctor and supplied appointment"));
        }

        for (CreatePrescriptionRequest.Item inputItem
                : input.items()) {

            Medicine medicine =
                    medicineRepository
                            .findByIdAndDeletedAtIsNull(
                                    inputItem.medicineId())
                            .orElseThrow(() ->
                                    new ResourceNotFoundException(
                                            "Medicine",
                                            inputItem.medicineId()));

            if (!medicine.isActive()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Cannot prescribe an inactive medicine");
            }
        }

        Prescription prescription =
                Prescription.create();

        prescription.setPatientId(input.patientId());
        prescription.setDoctorId(input.doctorId());
        prescription.setAppointmentId(input.appointmentId());
        prescription.setMedicalRecordId(input.medicalRecordId());
        prescription.setExpiresAt(input.expiresAt());
        prescription.setNotes(trimToNull(input.notes()));
        prescription.setCreatedByUserId(actorUserId);
        prescription.setUpdatedByUserId(actorUserId);

        Prescription savedPrescription =
                prescriptionRepository.save(prescription);
        audit.record(actorUserId, "PRESCRIPTION_" + prescription.getStatus(), "prescription", prescription.getId());

        List<PrescriptionItem> items =
                input.items()
                        .stream()
                        .map(inputItem -> {
                            PrescriptionItem item =
                                    PrescriptionItem.create();

                            item.setPrescriptionId(
                                    savedPrescription.getId());
                            item.setMedicineId(
                                    inputItem.medicineId());
                            item.setDosage(
                                    inputItem.dosage().trim());
                            item.setRoute(
                                    inputItem.route().trim());
                            item.setFrequency(
                                    inputItem.frequency().trim());
                            item.setDurationDays(
                                    inputItem.durationDays());
                            item.setQuantityPrescribed(
                                    inputItem.quantityPrescribed());
                            item.setInstructions(
                                    trimToNull(inputItem.instructions()));

                            return item;
                        })
                        .toList();

        itemRepository.saveAll(items);

        return toResponse(
                savedPrescription,
                items);
    }

    public PrescriptionResponse cancel(
            Long prescriptionId,
            CancelPrescriptionRequest input,
            Long actorUserId) {
        Prescription prescription =
                prescriptionRepository.findById(prescriptionId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Prescription",
                                        prescriptionId));
        if (prescription.getStatus()
                == PrescriptionStatus.CANCELLED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Prescription is already cancelled");
        }
        if (prescription.getStatus()
                == PrescriptionStatus.DISPENSED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A dispensed prescription cannot be cancelled");
        }
        String reason =
                input.cancellationReason().trim();
        if (reason.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cancellation reason must not be blank");
        }
        Instant now = Instant.now();
        prescription.setStatus(
                PrescriptionStatus.CANCELLED);
        prescription.setCancelledAt(now);
        prescription.setCancellationReason(reason);
        prescription.setUpdatedAt(now);
        prescription.setUpdatedByUserId(actorUserId);
        Prescription savedPrescription =
                prescriptionRepository.save(prescription);
        audit.record(actorUserId, "PRESCRIPTION_" + prescription.getStatus(), "prescription", prescription.getId());
        return toResponse(
                savedPrescription,
                itemRepository
                        .findAllByPrescriptionIdOrderByIdAsc(
                                prescriptionId));
    }

    private static class ExpiredPrescription extends ResponseStatusException {
        ExpiredPrescription() { super(HttpStatus.BAD_REQUEST, "Prescription has expired"); }
    }

    @Transactional(noRollbackFor = ExpiredPrescription.class)
    public PrescriptionResponse dispense(
            Long prescriptionId,
            Long actorUserId) {
        Prescription prescription =
                prescriptionRepository.findById(prescriptionId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Prescription",
                                        prescriptionId));
        if (prescription.getStatus()
                != PrescriptionStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only an active prescription can be dispensed");
        }
        if (prescription.getExpiresAt() != null
                && prescription.getExpiresAt()
                        .isBefore(Instant.now())) {
            prescription.setStatus(
                    PrescriptionStatus.EXPIRED);
            prescription.setUpdatedByUserId(actorUserId);
            prescriptionRepository.save(prescription);
            audit.record(actorUserId, "PRESCRIPTION_EXPIRED", "prescription", prescriptionId);
            throw new ExpiredPrescription();
        }
        List<PrescriptionItem> items =
                itemRepository
                        .findAllByPrescriptionIdOrderByIdAsc(
                                prescriptionId);
        if (items.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Prescription has no items");
        }
        for (PrescriptionItem item : items) {
            dispenseItem(
                    prescriptionId,
                    item,
                    actorUserId);
        }
        prescription.setStatus(
                PrescriptionStatus.DISPENSED);
        prescription.setUpdatedByUserId(actorUserId);
        Prescription savedPrescription =
                prescriptionRepository.save(prescription);
        audit.record(actorUserId, "PRESCRIPTION_" + prescription.getStatus(), "prescription", prescription.getId());
        return toResponse(
                savedPrescription,
                items);
    }

    @Transactional(readOnly = true)
    public PrescriptionResponse getById(
            Long prescriptionId) {

        Prescription prescription =
                prescriptionRepository.findById(prescriptionId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Prescription",
                                        prescriptionId));

        return toResponse(
                prescription,
                itemRepository
                        .findAllByPrescriptionIdOrderByIdAsc(
                                prescriptionId));
    }

    @Transactional(readOnly = true)
    public Page<PrescriptionResponse> findByPatientId(
            Long patientId,
            Pageable pageable) {

        var page = prescriptionRepository.findAllByPatientId(patientId, pageable);
        if (page.isEmpty()) return new org.springframework.data.domain.PageImpl<>(List.of(), pageable, page.getTotalElements());

        var ids = page.stream().map(Prescription::getId).toList();
        var items = itemRepository.findAllByPrescriptionIdInOrderByIdAsc(ids).stream()
                .collect(java.util.stream.Collectors.groupingBy(PrescriptionItem::getPrescriptionId));
        return page.map(entry -> toResponse(entry, items.getOrDefault(entry.getId(), List.of())));
    }

    private void dispenseItem(
            Long prescriptionId,
            PrescriptionItem item,
            Long actorUserId) {
        BigDecimal remaining =
                item.getQuantityPrescribed();
        List<InventoryBatch> batches =
                batchRepository
                        .findAllByMedicineIdAndActiveTrueAndQuantityOnHandGreaterThanOrderByExpiryDateAsc(
                                item.getMedicineId(),
                                BigDecimal.ZERO)
                        .stream()
                        .filter(batch ->
                                !batch.getExpiryDate()
                                        .isBefore(
                                                java.time.LocalDate.now()))
                        .toList();
        BigDecimal available =
                batches.stream()
                        .map(InventoryBatch::getQuantityOnHand)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (available.compareTo(remaining) < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Insufficient stock for medicine "
                            + item.getMedicineId());
        }
        for (InventoryBatch batch : batches) {
            if (remaining.signum() <= 0) {
                break;
            }
            BigDecimal deduction =
                    batch.getQuantityOnHand()
                            .min(remaining);
            BigDecimal quantityAfter =
                    batch.getQuantityOnHand()
                            .subtract(deduction);
            batch.setQuantityOnHand(quantityAfter);
            batch.setUpdatedByUserId(actorUserId);
            batchRepository.save(batch);
            StockMovement movement =
                    StockMovement.dispense(
                            batch.getId(),
                            deduction.negate(),
                            quantityAfter,
                            prescriptionId,
                            item.getId(),
                            actorUserId);
            movementRepository.save(movement);
            remaining = remaining.subtract(deduction);
        }
    }

    private PrescriptionResponse toResponse(
            Prescription prescription,
            List<PrescriptionItem> items) {

        return new PrescriptionResponse(
                prescription.getId(),
                prescription.getPatientId(),
                prescription.getDoctorId(),
                prescription.getAppointmentId(),
                prescription.getMedicalRecordId(),
                prescription.getStatus(),
                prescription.getPrescribedAt(),
                prescription.getExpiresAt(),
                prescription.getNotes(),
                prescription.getCancelledAt(),
                prescription.getCancellationReason(),
                items.stream()
                        .map(item ->
                                new PrescriptionResponse.Item(
                                        item.getId(),
                                        item.getMedicineId(),
                                        item.getDosage(),
                                        item.getRoute(),
                                        item.getFrequency(),
                                        item.getDurationDays(),
                                        item.getQuantityPrescribed(),
                                        item.getInstructions(),
                                        item.getCreatedAt(),
                                        item.getUpdatedAt()))
                        .toList());
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}