package com.dentalclinic.scheduling;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface AppointmentHistoryRepository extends JpaRepository<AppointmentHistoryEntry, Long> {

    List<AppointmentHistoryEntry> findByAppointmentIdOrderById(Long appointmentId);
}
