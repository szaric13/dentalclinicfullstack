package com.dentalclinic.scheduling;

import com.dentalclinic.catalog.DentalService;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.staff.Doctor;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The audit reproduced ten appointments from twenty simultaneous requests for one slot. */
class ConcurrentBookingTest extends SchedulingTest {

    private static final int REQUESTS = 20;

    @Autowired private AppointmentRepository appointments;

    @RepeatedTest(3)
    void onlyOneOfManySimultaneousRequestsGetsTheSlot() throws Exception {
        List<Callable<Integer>> requests = new ArrayList<>();
        for (int i = 0; i < REQUESTS; i++) {
            Patient rival = fixtures.patient();
            requests.add(() -> book(rival, MONDAY_9).andReturn().getResponse().getStatus());
        }
        assertOneWinner(runTogether(requests));
        assertThat(appointments.count()).isEqualTo(1);
    }

    /** The unique index cannot catch this one: the start times differ. */
    @Test
    void overlappingTreatmentsWithDifferentStartsCannotBothBeBooked() throws Exception {
        DentalService hour = fixtures.service(60);
        List<Callable<Integer>> requests = new ArrayList<>();
        for (int i = 0; i < REQUESTS; i++) {
            Patient rival = fixtures.patient();
            int offset = i % 2 * 30;
            requests.add(() -> book(rival, doctor, hour, MONDAY_9.plusMinutes(offset))
                    .andReturn().getResponse().getStatus());
        }
        runTogether(requests);

        List<Appointment> booked = appointments.findActiveOfDoctor(doctor.getId(),
                MONDAY_9, MONDAY_9.plusMinutes(90));
        assertThat(booked).hasSize(1);
    }

    @Test
    void onePatientCannotBookTwoDoctorsOnTheSameDayAtOnce() throws Exception {
        List<Callable<Integer>> requests = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Doctor other = fixtures.workingDoctor();
            requests.add(() -> book(patient, other, checkup, MONDAY_9).andReturn().getResponse().getStatus());
        }
        assertOneWinner(runTogether(requests));
    }

    @Test
    void bookingAndReschedulingCompeteForTheSameSlot() throws Exception {
        Appointment existing = appointment(MONDAY.atTime(14, 0), AppointmentStatus.CONFIRMED);
        Patient rival = fixtures.patient();
        List<Integer> statuses = runTogether(List.of(
                () -> book(rival, MONDAY_9).andReturn().getResponse().getStatus(),
                () -> reschedule(patient, existing, MONDAY_9).andReturn().getResponse().getStatus()));
        assertThat(statuses).containsOnlyOnce(409);
        assertThat(appointments.findActiveOfDoctor(doctor.getId(), MONDAY_9, MONDAY_9.plusMinutes(30))).hasSize(1);
    }

    @Test
    void databaseRejectsADuplicateEvenIfTheApplicationDoesNot() {
        appointment(MONDAY_9, AppointmentStatus.SCHEDULED);
        assertThatThrownBy(() -> fixtures.appointment(fixtures.patient(), doctor, checkup, MONDAY_9,
                AppointmentStatus.CONFIRMED))
                .satisfiesAnyOf(
                        e -> assertThat(e).isInstanceOf(DataIntegrityViolationException.class),
                        e -> assertThat(e).isInstanceOf(org.hibernate.exception.ConstraintViolationException.class))
                .hasStackTraceContaining("uk_appointments_active_slot");
    }

    private static void assertOneWinner(List<Integer> statuses) {
        assertThat(statuses).containsOnlyOnce(201);
        assertThat(statuses).filteredOn(s -> s != 201).allMatch(s -> s == 409);
    }

    private static List<Integer> runTogether(List<Callable<Integer>> requests) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService pool = Executors.newFixedThreadPool(requests.size())) {
            List<Future<Integer>> running = requests.stream().map(request -> pool.submit(() -> {
                start.await();
                return request.call();
            })).toList();
            start.countDown();
            List<Integer> results = new ArrayList<>();
            for (Future<Integer> future : running) {
                results.add(future.get());
            }
            return results;
        }
    }
}
