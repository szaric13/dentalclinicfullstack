package com.dentalclinic.notification;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Against a small HTTP server in place of api.brevo.com. */
class BrevoEmailSenderTest {

    private HttpServer server;
    private int status = 201;
    private String path;
    private String apiKey;
    private DocumentContext received;

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            path = exchange.getRequestMethod() + " " + exchange.getRequestURI();
            apiKey = exchange.getRequestHeaders().getFirst("api-key");
            received = JsonPath.parse(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] answer = "{\"code\":\"unauthorized\",\"message\":\"unrecognised IP address\"}".getBytes();
            exchange.sendResponseHeaders(status, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void messageIsSentInTheFormatOfTheApi() {
        sender("tajna").send(email("Pozdrav,\n\nkod je 123456 & važi").onBehalfOf("mira@example.com"));
        assertThat(path).isEqualTo("POST /v3/smtp/email");
        assertThat(apiKey).isEqualTo("tajna");
        assertThat(received.<String>read("$.sender.email")).isEqualTo("ordinacija@example.com");
        assertThat(received.<String>read("$.to[0].email")).isEqualTo("ana@example.com");
        assertThat(received.<String>read("$.replyTo.email")).isEqualTo("mira@example.com");
        assertThat(received.<String>read("$.subject")).isEqualTo("Naslov – č");
        assertThat(received.<String>read("$.textContent")).isEqualTo("Pozdrav,\n\nkod je 123456 & važi");
        assertThat(received.jsonString()).doesNotContain("null");
        assertThat(received.<String>read("$.htmlContent")).isEqualTo("<p>Pozdrav,</p><p>kod je 123456 &amp; važi</p>");
    }

    @Test
    void refusalIsReportedWithItsReasonButWithoutTheKey() {
        status = 401;
        assertThatThrownBy(() -> sender("tajna").send(email("Zdravo"))).hasMessageContaining("unrecognised IP address")
                .hasMessageNotContaining("tajna");
    }

    @Test
    void linksWorkAndMarkupOfVisitorsDoesNot() {
        assertThat(BrevoEmailSender.html("<b>x</b>\nhttps://a.rs/reset?token=1&b=\"2\""))
                .isEqualTo("<p>&lt;b&gt;x&lt;/b&gt;<br><a href=\"https://a.rs/reset?token=1&amp;b=&quot;2&quot;\">"
                        + "https://a.rs/reset?token=1&amp;b=&quot;2&quot;</a></p>");
    }

    @Test
    void missingSettingsAreNoticedAtStartup() {
        assertThatThrownBy(() -> sender("")).hasMessageContaining("BREVO_API_KEY");
        assertThatThrownBy(() -> sender("tajna", "noreply@localhost")).hasMessageContaining("MAIL_FROM");
    }

    private BrevoEmailSender sender(String key) {
        return sender(key, "ordinacija@example.com");
    }

    private BrevoEmailSender sender(String key, String from) {
        return new BrevoEmailSender(new Binder(new MapConfigurationPropertySource(Map.of(
                "notification.email.from", from, "notification.brevo.api-key", key,
                "notification.brevo.url", "http://localhost:" + server.getAddress().getPort())))
                .bindOrCreate("notification", NotificationProperties.class));
    }

    private static Notification email(String body) {
        return Notification.email("ana@example.com", "Naslov – č", body, LocalDateTime.now());
    }
}
