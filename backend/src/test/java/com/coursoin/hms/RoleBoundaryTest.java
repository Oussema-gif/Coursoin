package com.coursoin.hms;

import com.coursoin.hms.billing.controller.InvoiceController;
import com.coursoin.hms.medicalrecord.controller.MedicalRecordController;
import com.coursoin.hms.patient.controller.PatientController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class RoleBoundaryTest {
    @Autowired InvoiceController invoices;
    @Autowired MedicalRecordController records;
    @Autowired PatientController patients;

    @Test
    @WithMockUser(roles = "DOCTOR")
    void doctorCannotInspectBilling() {
        assertThatThrownBy(() -> invoices.getById(1L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(roles = "RECEPTIONIST")
    void receptionCannotReadClinicalNotes() {
        assertThatThrownBy(() -> records.getById(1L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(roles = "PATIENT")
    void patientCannotBrowseStaffDirectoryOfPatients() {
        assertThatThrownBy(() -> patients.getById(1L)).isInstanceOf(AccessDeniedException.class);
    }
}
