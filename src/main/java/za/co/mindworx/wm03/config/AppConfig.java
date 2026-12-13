package za.co.mindworx.wm03.config;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Shared beans.
 *
 * @author MANDLA_JIANE
 */
@Configuration
@EnableConfigurationProperties(FraudProperties.class)
public class AppConfig {

    /** Created by Spring. */
    public AppConfig() {
    }

    /**
     * The clock used for every "now" in the service. Classes take it as a constructor argument
     * instead of calling {@code LocalDateTime.now()}, so WA0104 unit tests can fix the time.
     *
     * @return the system clock in the server's time zone
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
