package com.dentalclinic.notification;

import com.dentalclinic.notification.Notification.Channel;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "notification.email.provider", havingValue = "smtp")
@RequiredArgsConstructor
class SmtpEmailSender implements MessageSender {

    private final JavaMailSender mailSender;
    private final NotificationProperties properties;

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }

    @Override
    public void send(Notification email) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.email().from());
        message.setTo(email.getRecipient());
        message.setReplyTo(email.getReplyTo());
        message.setSubject(email.getSubject());
        message.setText(email.getBody());
        mailSender.send(message);
    }
}
