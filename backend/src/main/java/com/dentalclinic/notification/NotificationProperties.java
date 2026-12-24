package com.dentalclinic.notification;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;
import java.util.List;

/**
 * @param publicUrl  where patients open the site; used in links
 * @param logContent lets the "log" provider write whole messages, including codes, to the log; never for real patients
 * @param retryDelays waits after the first, second, ... failure; when they run out, the message has failed
 */
@ConfigurationProperties("notification")
record NotificationProperties(
        @DefaultValue("http://localhost:8080") String publicUrl,
        @DefaultValue("false") boolean logContent,
        @DefaultValue({"1m", "5m", "30m", "2h"}) List<Duration> retryDelays,
        @DefaultValue("90d") Duration retention,
        @DefaultValue Email email,
        @DefaultValue Brevo brevo,
        @DefaultValue Twilio twilio) {

    /** @param clinicInbox receives messages from the contact form; without it the form is switched off */
    record Email(@DefaultValue("log") String provider, @DefaultValue("noreply@localhost") String from,
                 @DefaultValue("") String clinicInbox) {

        boolean isConfigured() {
            return !"log".equals(provider);
        }
    }

    record Brevo(@DefaultValue("") String apiKey, @DefaultValue("https://api.brevo.com") String url) {
    }

    record Twilio(@DefaultValue("") String accountSid, @DefaultValue("") String authToken,
                  @DefaultValue("") String fromNumber) {
    }
}
