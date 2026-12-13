package za.co.mindworx.wm03.fraud;

import java.util.List;

import za.co.mindworx.wm03.domain.RiskLevel;
import za.co.mindworx.wm03.domain.TransactionStatus;

/**
 * The result of running every active rule against one transaction, mapped to status and risk level
 * as agreed in WA0101 Q-05: no breach gives Success and Low, one breach Flagged and Medium, two or
 * more Flagged and High.
 *
 * @param breaches the rules that were broken, in rule id order, empty when none
 * @author MANDLA_JIANE
 */
public record FraudAssessment(List<RuleBreach> breaches) {

    /**
     * Makes a defensive copy so the list cannot change after the assessment is made.
     *
     * @param breaches the rules that were broken
     */
    public FraudAssessment {
        breaches = List.copyOf(breaches);
    }

    /**
     * Returns true when at least one rule was broken.
     *
     * @return true when at least one rule was broken
     */
    public boolean flagged() {
        return !breaches.isEmpty();
    }

    /**
     * Returns the {@code transaction_status} name to store, Success or Flagged.
     *
     * @return the {@code transaction_status} name to store, Success or Flagged
     */
    public String statusName() {
        return flagged() ? TransactionStatus.FLAGGED : TransactionStatus.SUCCESS;
    }

    /**
     * Returns the {@code risk_level} name to store, Low, Medium or High.
     *
     * @return the {@code risk_level} name to store, Low, Medium or High
     */
    public String riskLevel() {
        return switch (breaches.size()) {
            case 0 -> RiskLevel.LOW;
            case 1 -> RiskLevel.MEDIUM;
            default -> RiskLevel.HIGH;
        };
    }
}
