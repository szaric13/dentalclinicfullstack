package com.dentalclinic.notification;

import com.dentalclinic.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = {"notification.email.provider=smtp",
        "notification.email.clinic-inbox=ordinacija@test.local"})
class ContactFormTest extends IntegrationTest {

    @Autowired private NotificationDispatcher dispatcher;
    @Autowired private NotificationRepository notifications;

    @Test
    void messageReachesTheClinicWhichCanAnswerTheVisitorDirectly() throws Exception {
        mvc.perform(get("/api/public/contact")).andExpect(jsonPath("$.available").value(true));
        send("Mira", "mira@test.local", "Da li radite u petak?", true, "").andExpect(status().isAccepted());

        dispatcher.sendDue();

        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(sent.capture());
        assertThat(sent.getValue().getTo()).containsExactly("ordinacija@test.local");
        assertThat(sent.getValue().getReplyTo()).isEqualTo("mira@test.local");
        assertThat(sent.getValue().getSubject()).isEqualTo("Poruka sa sajta: Mira");
        assertThat(sent.getValue().getText()).contains("Da li radite u petak?", "mira@test.local", "0641234567");
    }

    @Test
    void messageIsErasedOnceDeliveredButKeptIfItCannotBe() throws Exception {
        send("Mira", "mira@test.local", "Prva", true, "");
        dispatcher.sendDue();
        assertThat(notifications.findAll().getFirst().getBody()).isNull();

        notifications.deleteAll();
        doThrow(new MailSendException("down")).when(mailSender).send(any(SimpleMailMessage.class));
        send("Mira", "mira@test.local", "Druga", true, "");
        for (int i = 0; i < 10; i++) {
            dispatcher.sendDue();
            clock.advance(Duration.ofHours(3));
        }
        assertThat(notifications.findAll().getFirst().getStatus()).isEqualTo(Notification.Status.FAILED);
        assertThat(notifications.findAll().getFirst().getBody()).contains("Druga");
    }

    @Test
    void invalidMessagesAreRejected() throws Exception {
        send("", "nije-email", "", false, "").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists()).andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.message").exists()).andExpect(jsonPath("$.errors.consent").exists());
        send("Mira\\r\\nBcc: x@test.local", "mira@test.local", "Zdravo", true, "").andExpect(status().isBadRequest());
        assertThat(notifications.count()).isZero();
    }

    @Test
    void programsAreIgnoredAndFloodsAreStopped() throws Exception {
        send("Bot", "bot@test.local", "Kupite", true, "https://spam.example").andExpect(status().isAccepted());
        assertThat(notifications.count()).isZero();

        for (int i = 0; i < 4; i++) {
            send("Mira", "mira@test.local", "Zdravo", true, "").andExpect(status().isAccepted());
        }
        send("Mira", "mira@test.local", "Zdravo", true, "").andExpect(status().isTooManyRequests());
        assertThat(notifications.count()).isEqualTo(4);
    }

    private ResultActions send(String name, String email, String message, boolean consent, String website)
            throws Exception {
        return mvc.perform(json(post("/api/public/contact"), """
                {"name":"%s","email":"%s","phone":"0641234567","message":"%s","consent":%s,"website":"%s"}"""
                .formatted(name, email, message, consent, website)));
    }
}
