package com.dentalclinic.notification;

import com.dentalclinic.shared.email.EmailDelivery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class NotificationEmailDelivery implements EmailDelivery {

    private final NotificationProperties properties;

    /** Developers without a mail server read the messages in the log. */
    @Override
    public boolean isAvailable() {
        return properties.email().isConfigured() || properties.logContent();
    }
}
