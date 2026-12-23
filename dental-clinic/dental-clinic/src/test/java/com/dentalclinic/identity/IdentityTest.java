package com.dentalclinic.identity;

import com.dentalclinic.support.IntegrationTest;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

abstract class IdentityTest extends IntegrationTest {

    @Autowired JdbcTemplate jdbc;

    ResultActions auth(String path, String json) throws Exception {
        return mvc.perform(json(post("/api/auth" + path), json.replace('\'', '"')));
    }

    ResultActions loginPatient(String phone, String password) throws Exception {
        return auth("/patient/login", "{'phone':'%s','password':'%s'}".formatted(phone, password));
    }

    ResultActions loginDoctor(String email, String password) throws Exception {
        return auth("/doctor/login", "{'email':'%s','password':'%s'}".formatted(email, password));
    }

    ResultActions refreshPatient(String token) throws Exception {
        return withSession("/patient/refresh", token);
    }

    /** What a browser does with the cookie it has been given. */
    ResultActions withSession(String path, String refreshToken) throws Exception {
        return mvc.perform(post("/api/auth" + path).cookie(new Cookie(SessionCookie.NAME, refreshToken)));
    }

    static String refreshToken(ResultActions login) throws Exception {
        return login.andReturn().getResponse().getCookie(SessionCookie.NAME).getValue();
    }

    static String accessToken(ResultActions login) throws Exception {
        return JsonPath.read(login.andReturn().getResponse().getContentAsString(), "$.accessToken");
    }

    String lastCode() {
        return lastMessage("kod je (\\d{6})");
    }

    String lastResetToken() {
        return lastMessage("token=(\\S+)");
    }

    List<String> auditedActions() {
        return jdbc.queryForList("SELECT action FROM audit_log ORDER BY id", String.class);
    }

    private String lastMessage(String pattern) {
        String body = jdbc.queryForObject("SELECT body FROM notifications ORDER BY id DESC LIMIT 1", String.class);
        Matcher matcher = Pattern.compile(pattern).matcher(body);
        if (!matcher.find()) {
            throw new AssertionError("No match in: " + body);
        }
        return matcher.group(1);
    }
}
