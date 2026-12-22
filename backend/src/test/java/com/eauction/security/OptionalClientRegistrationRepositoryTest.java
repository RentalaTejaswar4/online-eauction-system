package com.eauction.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class OptionalClientRegistrationRepositoryTest {

    @Test
    void noProvidersCanBeConfiguredWithoutBreakingPasswordAuthentication() {
        OptionalClientRegistrationRepository repository =
                new OptionalClientRegistrationRepository("", "", "", "");

        assertEquals(0, repository.getRegistrationIds().size());
    }

    @Test
    void configuredProvidersExposeTheirRegistrationIds() {
        OptionalClientRegistrationRepository repository =
                new OptionalClientRegistrationRepository("google-id", "google-secret",
                        "github-id", "github-secret");

        assertEquals(java.util.List.of("google", "github"), repository.getRegistrationIds());
        assertEquals("google-id", repository.findByRegistrationId("google").getClientId());
        assertEquals("github-id", repository.findByRegistrationId("github").getClientId());
    }

    @Test
    void rejectsPartiallyConfiguredProviderCredentials() {
        assertThrows(IllegalStateException.class,
                () -> new OptionalClientRegistrationRepository("google-id", "", "", ""));
    }
}
