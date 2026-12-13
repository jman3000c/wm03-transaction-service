package za.co.mindworx.wm03.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.mindworx.wm03.domain.FraudRule;

/**
 * Reads {@code fraud_rule} rows.
 *
 * @author MANDLA_JIANE
 */
public interface FraudRuleRepository extends JpaRepository<FraudRule, Short> {

    /**
     * Lists the rules that are switched on, in id order so breaches are always reported in the
     * same order. Called for every transaction, so a change in the table applies to the next
     * transaction without a restart (US-10).
     *
     * @return the active rules
     */
    List<FraudRule> findByActiveTrueOrderByRuleId();
}
