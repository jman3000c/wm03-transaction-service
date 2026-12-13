package za.co.mindworx.wm03.support;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.ReflectionUtils;

import za.co.mindworx.wm03.config.FraudProperties;
import za.co.mindworx.wm03.domain.Account;
import za.co.mindworx.wm03.domain.AppUser;
import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.Channel;
import za.co.mindworx.wm03.domain.FraudRule;
import za.co.mindworx.wm03.domain.Location;
import za.co.mindworx.wm03.domain.RiskLevel;
import za.co.mindworx.wm03.domain.TransactionStatus;
import za.co.mindworx.wm03.domain.TransactionType;

/**
 * Builds entities for unit tests without a database. Reference entities only have a protected
 * constructor for JPA, so their fields are set by reflection, the same way Hibernate fills them.
 *
 * @author MANDLA_JIANE
 */
public final class TestData {

    /** 08h00 UTC on 1 October 2026, which is 10h00 server time in Johannesburg. */
    public static final Instant NOW = Instant.parse("2026-10-01T08:00:00Z");

    /** Server time zone used by the fixed clock. */
    public static final ZoneId ZONE = ZoneId.of("Africa/Johannesburg");

    /** The WA0101 time windows (Q-03, Q-04): velocity 10, location 60, future tolerance 5 minutes. */
    public static final FraudProperties PROPERTIES = new FraudProperties(10, 60, 5);

    private TestData() {
    }

    /**
     * A clock that always returns {@link #NOW}.
     *
     * @return the fixed clock
     */
    public static Clock fixedClock() {
        return Clock.fixed(NOW, ZONE);
    }

    /**
     * Server local time of {@link #NOW}.
     *
     * @return 1 October 2026 10h00
     */
    public static LocalDateTime now() {
        return LocalDateTime.ofInstant(NOW, ZONE);
    }

    /**
     * An account.
     *
     * @param id     account_id
     * @param number account_number
     * @param active is_active
     * @return the account
     */
    public static Account account(long id, String number, boolean active) {
        return build(Account.class, "accountId", id, "accountNumber", number, "customerId", 1L, "accountType", "CHEQUE",
                "active", active);
    }

    /**
     * An active account 4163100814 with id 1.
     *
     * @return the account
     */
    public static Account account() {
        return account(1L, "4163100814", true);
    }

    /**
     * A transaction type.
     *
     * @param id   transaction_type_id
     * @param name type_name
     * @return the type
     */
    public static TransactionType type(int id, String name) {
        return build(TransactionType.class, "transactionTypeId", (short) id, "typeName", name, "direction", "DR");
    }

    /**
     * A channel.
     *
     * @param id   channel_id
     * @param name channel_name
     * @return the channel
     */
    public static Channel channel(int id, String name) {
        return build(Channel.class, "channelId", (short) id, "channelName", name);
    }

    /**
     * A location.
     *
     * @param id   location_id
     * @param city city
     * @return the location
     */
    public static Location location(int id, String city) {
        return build(Location.class, "locationId", (short) id, "city", city, "province", "Test");
    }

    /**
     * A transaction status.
     *
     * @param name status_name
     * @return the status
     */
    public static TransactionStatus status(String name) {
        return build(TransactionStatus.class, "statusId", (short) 1, "statusName", name, "finalStatus", true);
    }

    /**
     * A risk level.
     *
     * @param name level_name
     * @return the risk level
     */
    public static RiskLevel risk(String name) {
        return build(RiskLevel.class, "riskLevelId", (short) 1, "levelName", name, "severityRank", (short) 1);
    }

    /**
     * A fraud rule.
     *
     * @param id        rule_id
     * @param code      rule_code
     * @param threshold threshold_value, may be null
     * @return an active rule
     */
    public static FraudRule rule(int id, String code, String threshold) {
        return build(FraudRule.class, "ruleId", (short) id, "ruleCode", code, "ruleName", code,
                "thresholdValue", threshold == null ? null : new BigDecimal(threshold), "active", true);
    }

    /**
     * A staff user.
     *
     * @param id       user_id
     * @param username username
     * @param role     role
     * @return the user
     */
    public static AppUser user(long id, String username, String role) {
        return build(AppUser.class, "userId", id, "username", username, "fullName", username, "role", role);
    }

    /**
     * A new, unsaved transaction.
     *
     * @param type   type name
     * @param city   city
     * @param date   transaction date
     * @param amount amount in rand
     * @return the transaction
     */
    public static BankTransaction transaction(String type, String city, LocalDateTime date, String amount) {
        return new BankTransaction("SB200100", account(), type(1, type), channel(1, "Branch"), location(1, city), date,
                new BigDecimal(amount));
    }

    private static <T> T build(Class<T> type, Object... fieldValuePairs) {
        try {
            T instance = ReflectionUtils.accessibleConstructor(type).newInstance();
            for (int i = 0; i < fieldValuePairs.length; i += 2) {
                ReflectionTestUtils.setField(instance, (String) fieldValuePairs[i], fieldValuePairs[i + 1]);
            }
            return instance;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot build " + type.getSimpleName(), e);
        }
    }
}
