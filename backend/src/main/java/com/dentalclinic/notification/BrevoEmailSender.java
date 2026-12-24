package com.dentalclinic.notification;

import com.dentalclinic.notification.Notification.Channel;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.HtmlUtils;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

/** Sends over HTTPS, for hosts such as Render's free plan that do not let SMTP through. */
@Component
@ConditionalOnProperty(name = "notification.email.provider", havingValue = "brevo")
class BrevoEmailSender implements MessageSender {

    private static final String SENDER_NAME = "Ordinacija dr Zarić";

    private final RestClient client;
    private final Address sender;

    BrevoEmailSender(NotificationProperties properties) {
        NotificationProperties.Brevo brevo = properties.brevo();
        Assert.hasText(brevo.apiKey(), "BREVO_API_KEY is required when EMAIL_PROVIDER=brevo");
        String from = properties.email().from();
        Assert.isTrue(from.contains("@") && !from.endsWith("@localhost"), "MAIL_FROM is required when EMAIL_PROVIDER=brevo");
        this.sender = new Address(from, SENDER_NAME);
        // A provider that hangs must not hold up the queue.
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        requests.setReadTimeout(Duration.ofSeconds(10));
        this.client = RestClient.builder().requestFactory(requests).baseUrl(brevo.url())
                .defaultHeader("api-key", brevo.apiKey()).build();
    }

    @Override
    public Channel channel() {
        return Channel.EMAIL;
    }

    /** Any answer other than success becomes an exception, whose text ends up in the queue as the last error. */
    @Override
    public void send(Notification email) {
        client.post().uri("/v3/smtp/email").contentType(MediaType.APPLICATION_JSON)
                .body(new Message(sender, List.of(new Address(email.getRecipient(), null)),
                        email.getReplyTo() == null ? null : new Address(email.getReplyTo(), null),
                        email.getSubject(), email.getBody(), html(email.getBody())))
                .retrieve().toBodilessEntity();
    }

    /** The API wants HTML as well. The text may come from a visitor, so nothing in it is taken as markup. */
    static String html(String text) {
        return "<p>" + HtmlUtils.htmlEscape(text, "UTF-8")
                .replaceAll("https?://\\S+", "<a href=\"$0\">$0</a>")
                .replace("\n\n", "</p><p>").replace("\n", "<br>") + "</p>";
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record Address(String email, String name) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record Message(Address sender, List<Address> to, Address replyTo, String subject, String textContent,
                           String htmlContent) {
    }
}
