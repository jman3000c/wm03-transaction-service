/**
 * The fraud detection engine (EP-02).
 *
 * <p>Each rule in the {@code fraud_rule} table has one {@link za.co.mindworx.wm03.fraud.FraudRuleCheck}
 * class with the same rule code. The {@link za.co.mindworx.wm03.fraud.FraudDetectionEngine} runs the
 * checks of the active rules and collects the breaches into a
 * {@link za.co.mindworx.wm03.fraud.FraudAssessment}. A new rule is added by inserting a row and
 * writing one new check class, the engine does not change.</p>
 */
package za.co.mindworx.wm03.fraud;
