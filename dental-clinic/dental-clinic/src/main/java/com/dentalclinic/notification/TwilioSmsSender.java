package com.dentalclinic.notification;

import com.dentalclinic.notification.Notification.Channel;
import com.twilio.http.TwilioRestClient;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

@Component
@ConditionalOnProperty(name = "notification.sms.provider", havingValue = "twilio")
class TwilioSmsSender implements MessageSender {

    private final TwilioRestClient client;
    private final PhoneNumber from;

    TwilioSmsSender(NotificationProperties properties) {
        NotificationProperties.Twilio twilio = properties.twilio();
        Assert.hasText(twilio.accountSid(), "TWILIO_ACCOUNT_SID is required when SMS_PROVIDER=twilio");
        Assert.hasText(twilio.authToken(), "TWILIO_AUTH_TOKEN is required when SMS_PROVIDER=twilio");
        Assert.hasText(twilio.fromNumber(), "TWILIO_FROM_NUMBER is required when SMS_PROVIDER=twilio");
        this.client = new TwilioRestClient.Builder(twilio.accountSid(), twilio.authToken()).build();
        this.from = new PhoneNumber(twilio.fromNumber());
    }

    @Override
    public Channel channel() {
        return Channel.SMS;
    }

    @Override
    public void send(String recipient, String subject, String body) {
        Message.creator(new PhoneNumber(toInternational(recipient)), from, body).create(client);
    }

    /** Patients enter Serbian numbers as 064...; Twilio only accepts +38164... */
    static String toInternational(String phone) {
        if (phone.startsWith("+")) {
            return phone;
        }
        if (phone.startsWith("00")) {
            return "+" + phone.substring(2);
        }
        return phone.startsWith("0") ? "+381" + phone.substring(1) : "+" + phone;
    }
}
