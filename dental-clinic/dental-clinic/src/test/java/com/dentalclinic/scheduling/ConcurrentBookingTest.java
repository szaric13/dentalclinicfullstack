package com.dentalclinic.scheduling;

import com.dentalclinic.catalog.DentalService;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.scheduling.Appointment.AppointmentStatus;
import com.dentalclinic.staff.Doctor;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The audit reproduced ten appointments from twenty simultaneous requests for one slot. */
class ConcurrentBookingTest extends SchedulingTest {

    private static final int REQUESTS = 20;

    @Autowired private AppointmentRepository appointments;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TransactionTemplate transaction;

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
    void databaseRejectsAnOverlapEvenIfTheApplicationDoesNot() {
        DentalService hour = fixtures.service(60);
        fixtures.appointment(patient, doctor, hour, MONDAY_9, AppointmentStatus.SCHEDULED);
        fixtures.appointment(patient, doctor, hour, MONDAY_9.plusMinutes(30), AppointmentStatus.CANCELLED);
        fixtures.appointment(patient, doctor, hour, MONDAY_9.plusMinutes(60), AppointmentStatus.SCHEDULED);
        fixtures.appointment(patient, fixtures.doctor(), hour, MONDAY_9, AppointmentStatus.SCHEDULED);
        assertThatThrownBy(() -> fixtures.appointment(patient, doctor, hour, MONDAY_9.plusMinutes(30),
                AppointmentStatus.CONFIRMED))
                .satisfiesAnyOf(
                        e -> assertThat(e).isInstanceOf(DataIntegrityViolationException.class),
                        e -> assertThat(e).isInstanceOf(org.hibernate.exception.ConstraintViolationException.class))
                .hasStackTraceContaining("ex_appointments_no_overlap");
    }

    /** Waiting without a limit would let one stuck transaction block every request thread. */
    @Test
    void aCalendarThatStaysLockedIsReportedAsAConflict() {
        transaction.executeWithoutResult(tx -> {
            jdbc.queryForList("SELECT id FROM doctors WHERE id = ? FOR UPDATE", doctor.getId());
            int status = CompletableFuture.supplyAsync(() -> {
                try {
                    return book(patient, MONDAY_9).andReturn().getResponse().getStatus();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }).orTimeout(20, TimeUnit.SECONDS).join();
            assertThat(status).isEqualTo(409);
        });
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
