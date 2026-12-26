package com.coursoin.hms.prescription.service;

import com.coursoin.hms.appointment.domain.Appointment;
import com.coursoin.hms.appointment.repository.AppointmentRepository;
import com.coursoin.hms.medicalrecord.domain.MedicalRecord;
import com.coursoin.hms.medicalrecord.repository.MedicalRecordRepository;
import com.coursoin.hms.prescription.dto.CreatePrescriptionRequest;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class PrescriptionVisitTest {
    @Test
    void rejectsAnotherEncounterForTheSamePatientAndDoctor() {
        var visits = mock(AppointmentRepository.class);
        var records = mock(MedicalRecordRepository.class);
        var appointment = mock(Appointment.class);
        var record = mock(MedicalRecord.class);
        when(visits.findById(3L)).thenReturn(Optional.of(appointment));
        when(appointment.getPatientId()).thenReturn(1L);
        when(appointment.getDoctorId()).thenReturn(2L);
        when(records.findById(4L)).thenReturn(Optional.of(record));
        when(record.getPatientId()).thenReturn(1L);
        when(record.getDoctorId()).thenReturn(2L);
        when(record.getAppointmentId()).thenReturn(5L);
        var service = new PrescriptionService(visits, records, mock(), mock(), mock(), mock(), mock(), mock());
        var input = new CreatePrescriptionRequest(1L, 2L, 3L, 4L, null, null, List.of());
        assertThatThrownBy(() -> service.create(input, 10L))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("Record must match");
    }
}
