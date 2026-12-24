package com.dentalclinic.notification;

import com.dentalclinic.notification.Notification.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Stands in for a provider that is not configured, so the application runs without external accounts. */
@Slf4j
@Configuration(proxyBeanMethods = false)
class LogSenders {

    @Bean
    @ConditionalOnProperty(name = "notification.email.provider", havingValue = "log", matchIfMissing = true)
    MessageSender logEmailSender(NotificationProperties properties) {
        return new LogSender(Channel.EMAIL, properties.logContent());
    }

    @Bean
    @ConditionalOnProperty(name = "notification.sms.provider", havingValue = "log", matchIfMissing = true)
    MessageSender logSmsSender(NotificationProperties properties) {
        return new LogSender(Channel.SMS, properties.logContent());
    }

    private record LogSender(Channel channel, boolean logContent) implements MessageSender {

        LogSender {
            log.warn("No {} provider is configured: messages are {} and nobody receives them", channel,
                    logContent ? "written to the log" : "discarded");
        }

        @Override
        public void send(Notification message) {
            if (logContent) {
                log.info("{} to {}: {}\n{}", channel, message.getRecipient(),
                        message.getSubject() == null ? "" : message.getSubject(), message.getBody());
            }
        }
    }
}
