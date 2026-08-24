package pl.matematykapodstawowka.config;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebConfigTest {

    @Test
    void allowsLocalOriginsDuringDevelopment() {
        Set<String> origins = new WebConfig("http://localhost:3000", true).allowedOrigins();

        assertTrue(origins.contains("http://localhost:3000"));
        assertTrue(origins.contains("http://127.0.0.1:3000"));
        assertEquals(2, origins.size());
    }

    @Test
    void productionAllowsOnlyConfiguredFrontendOrigin() {
        Set<String> origins = new WebConfig(" https://matmastart.pl/ ", false).allowedOrigins();

        assertEquals(Set.of("https://matmastart.pl"), origins);
        assertFalse(origins.stream().anyMatch(origin -> origin.contains("localhost")));
        assertFalse(origins.stream().anyMatch(origin -> origin.contains("127.0.0.1")));
    }
}
