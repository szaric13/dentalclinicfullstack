package com.dentalclinic.notification;

import com.dentalclinic.catalog.DentalService;
import com.dentalclinic.identity.PhoneCodeIssued;
import com.dentalclinic.patient.Patient;
import com.dentalclinic.staff.Doctor;
import com.dentalclinic.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static com.dentalclinic.notification.Notification.Status.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "notification.email.provider=smtp")
class NotificationDeliveryTest extends IntegrationTest {

    @Autowired private NotificationDispatcher dispatcher;
    @Autowired private NotificationQueue queue;
    @Autowired private NotificationRepository notifications;
    @Autowired private ApplicationEventPublisher events;

    private Patient patient;
    private Doctor doctor;
    private DentalService service;

    @BeforeEach
    void createClinic() {
        patient = fixtures.patient();
        doctor = fixtures.workingDoctor();
        service = fixtures.service(30);
    }

    @Test
    void bookingIsAcknowledgedToThePatientAndAnnouncedToTheDoctor() throws Exception {
        book(9);
        verifyNoInteractions(mailSender); // the request itself does not wait for the mail server

        dispatcher.sendDue();
        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(2)).send(sent.capture());
        assertThat(sent.getAllValues()).extracting(m -> m.getTo()[0])
                .containsExactly(patient.getEmail(), doctor.getEmail());
        assertThat(sent.getAllValues().getFirst().getText()).contains("07.01.2030. u 09:00", doctor.getFullName());
        assertThat(all()).allMatch(n -> n.getStatus() == SENT);

        dispatcher.sendDue();
        verifyNoMoreInteractions(mailSender);
    }

    @Test
    void rejectedBookingSendsNothing() throws Exception {
        mvc.perform(as(patient, json(post("/api/patient/appointments"), body(7)))).andExpect(status().isConflict());
        assertThat(all()).isEmpty();
    }

    @Test
    void outageDelaysMessagesButLosesNone() throws Exception {
        doThrow(new MailSendException("connection refused")).when(mailSender).send(any(SimpleMailMessage.class));
        book(9);
        dispatcher.sendDue();
        assertThat(all()).allMatch(n -> n.getStatus() == PENDING && n.getAttempts() == 1
                && n.getLastError().contains("connection refused"));

        reset(mailSender);
        dispatcher.sendDue();
        verifyNoInteractions(mailSender); // waits for the backoff
        clock.advance(Duration.ofMinutes(1));
        dispatcher.sendDue();
        assertThat(all()).hasSize(2).allMatch(n -> n.getStatus() == SENT);
    }

    @Test
    void messageIsGivenUpAfterTheLastRetry() throws Exception {
        doThrow(new MailSendException("no such mailbox")).when(mailSender).send(any(SimpleMailMessage.class));
        book(9);
        for (int i = 0; i < 10; i++) {
            dispatcher.sendDue();
            clock.advance(Duration.ofHours(3));
        }
        assertThat(all()).allMatch(n -> n.getStatus() == FAILED && n.getAttempts() == 5);
        verify(mailSender, times(10)).send(any(SimpleMailMessage.class));
    }

    @Test
    void oneBadRecipientDoesNotHoldUpOthers() throws Exception {
        doThrow(new MailSendException("bad")).doNothing().when(mailSender).send(any(SimpleMailMessage.class));
        book(9);
        dispatcher.sendDue();
        assertThat(all()).extracting(Notification::getStatus).containsExactly(PENDING, SENT);
    }

    @Test
    void crashedSenderIsTakenOverAfterItsLease() throws Exception {
        book(9);
        assertThat(notifications.findAll()).hasSize(2);
        queue.claimDue(10); // and then the process dies
        dispatcher.sendDue();
        verifyNoInteractions(mailSender);
        clock.advance(Duration.ofMinutes(5));
        dispatcher.sendDue();
        verify(mailSender, times(2)).send(any(SimpleMailMessage.class));
    }

    @Test
    void parallelWorkersNeverSendTheSameMessageTwice() throws Exception {
        for (int hour = 8; hour < 12; hour++) {
            patient = fixtures.patient();
            book(hour);
        }
        CompletableFuture.allOf(
                CompletableFuture.runAsync(dispatcher::sendDue), CompletableFuture.runAsync(dispatcher::sendDue),
                CompletableFuture.runAsync(dispatcher::sendDue)).join();
        dispatcher.sendDue();
        verify(mailSender, times(8)).send(any(SimpleMailMessage.class));
    }

    @Test
    void codesAreErasedAfterDeliveryAndNeverSentLate() {
        events.publishEvent(new PhoneCodeIssued("0641234567", "123456", clock.instant().plusSeconds(600)));
        assertThat(all().getFirst().getBody()).contains("123456");
        dispatcher.sendDue();
        assertThat(all().getFirst().getStatus()).isEqualTo(SENT);
        assertThat(all().getFirst().getBody()).isNull();

        events.publishEvent(new PhoneCodeIssued("0641234567", "654321", clock.instant().plusSeconds(600)));
        clock.advance(Duration.ofMinutes(10));
        dispatcher.sendDue();
        assertThat(all().getLast().getStatus()).isEqualTo(FAILED);
        assertThat(all().getLast().getBody()).isNull();
    }

    @Test
    void cancellationIsSentToTheOtherSide() throws Exception {
        Number id = com.jayway.jsonpath.JsonPath.read(book(9), "$.id");
        dispatcher.sendDue();
        clearInvocations(mailSender);
        mvc.perform(as(doctor, json(delete("/api/doctor/appointments/" + id), "{\"reason\":\"Bolest\"}")))
                .andExpect(status().isNoContent());
        dispatcher.sendDue();
        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        assertThat(sent.getValue().getTo()).containsExactly(patient.getEmail());
        assertThat(sent.getValue().getText()).contains("Razlog: Bolest.");
    }

    @Test
    void oldMessagesAreDeletedButUndeliveredOnesKept() throws Exception {
        book(9);
        clock.advance(Duration.ofDays(91));
        dispatcher.deleteOld();
        assertThat(all()).hasSize(2);
        dispatcher.sendDue();
        dispatcher.deleteOld();
        assertThat(all()).isEmpty();
    }

    private List<Notification> all() {
        return notifications.findAll(org.springframework.data.domain.Sort.by("id"));
    }

    private String book(int hour) throws Exception {
        return mvc.perform(as(patient, json(post("/api/patient/appointments"), body(hour))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }

    private String body(int hour) {
        return "{\"doctorId\":%d,\"serviceId\":%d,\"startDateTime\":\"%s\"}"
                .formatted(doctor.getId(), service.getId(), LocalDate.of(2030, 1, 7).atTime(hour, 0));
    }
}
