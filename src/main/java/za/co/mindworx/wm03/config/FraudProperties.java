package za.co.mindworx.wm03.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Time windows from the {@code fraud} section of application.yml (WA0101 Q-03, Q-04).
 *
 * <p>Thresholds such as the VEL_LIMIT count stay in the {@code fraud_rule} table so the fraud team
 * can change them without a release (US-10). The windows live here because the ERD has no column
 * for them.</p>
 *
 * @param velocityWindowMinutes  how far back VEL_LIMIT counts transactions on the same account
 * @param locationWindowMinutes  how far back LOC_MISMATCH looks for the previous transaction
 * @param futureToleranceMinutes how far ahead of server time a transaction date may be before it
 *                               is refused with FUTURE_DATE, to allow for clock drift on channels
 * @author MANDLA_JIANE
 */
@ConfigurationProperties(prefix = "fraud")
public record FraudProperties(int velocityWindowMinutes, int locationWindowMinutes, int futureToleranceMinutes) {
}
