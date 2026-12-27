package com.msustudyzone;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Basic application smoke test.
 */
class MSUStudyZoneApplicationTests {

    @Test
    @DisplayName("Application class should be present and valid")
    void applicationClassCheck() {
        assertTrue(MSUStudyZoneApplication.class.isAnnotationPresent(org.springframework.boot.autoconfigure.SpringBootApplication.class));
    }
}
