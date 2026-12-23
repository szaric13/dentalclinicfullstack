package com.dentalclinic.notification;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The contact form of the site. */
@RestController
@RequestMapping("/api/public/contact")
@RequiredArgsConstructor
class ContactController {

    private final ContactService contactService;

    @GetMapping
    ContactFormResponse form() {
        return new ContactFormResponse(contactService.isAvailable());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    void send(@Valid @RequestBody ContactRequest body, HttpServletRequest http) {
        contactService.send(body, http.getRemoteAddr());
    }

    /** @param available false when messages could not be delivered; the site then shows only phone and email */
    record ContactFormResponse(boolean available) {
    }
}
