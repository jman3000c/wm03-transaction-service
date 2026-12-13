package za.co.mindworx.wm03.web;

import java.time.Clock;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import za.co.mindworx.wm03.support.TestData;

/**
 * Gives the web slice tests the fixed clock, so the error timestamp is known.
 */
@TestConfiguration
class TestClockConfig {

    @Bean
    Clock clock() {
        return TestData.fixedClock();
    }
}
