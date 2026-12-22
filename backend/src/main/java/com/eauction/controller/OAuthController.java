package com.eauction.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.eauction.security.OptionalClientRegistrationRepository;

@RestController
@RequestMapping("/api/auth/oauth")
public class OAuthController {

    private final OptionalClientRegistrationRepository registrations;

    public OAuthController(OptionalClientRegistrationRepository registrations) {
        this.registrations = registrations;
    }

    @GetMapping("/providers")
    public List<String> providers() {
        return registrations.getRegistrationIds();
    }
}
