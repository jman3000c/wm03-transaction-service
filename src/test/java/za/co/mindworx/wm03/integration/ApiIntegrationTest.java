package za.co.mindworx.wm03.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;

import jakarta.persistence.EntityManager;

/**
 * End-to-end checks through HTTP, the services, the fraud rules and PostgreSQL 16 (wm03_txn, port
 * 5434, role wm03_app). Each test runs in one database transaction that is rolled back, so the
 * shared database keeps only its seed data. Dates in 2025 are used because no seed transaction
 * falls in those windows.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class ApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;

    private ResultActions submit(String account, String type, String channel, String city, String date, String amount)
            throws Exception {
        String body = """
                {"accountNumber":"%s","transactionType":"%s","channel":"%s","city":"%s",
                 "transactionDate":"%s","amountZar":%s}""".formatted(account, type, channel, city, date, amount);
        return mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String read(ResultActions result, String path) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path).toString();
    }

    /** Sends pending JPA changes to PostgreSQL so the SQL checks below see them. */
    private void flush() {
        entityManager.flush();
    }

    @Test
    @DisplayName("A clean transaction is stored as Success, Low with one audit INSERT row")
    void cleanTransactionIsStoredAndAudited() throws Exception {
        ResultActions result = submit("4163100814", "EFT Payment", "Branch", "Durban", "2025-05-05T10:00:00", "1500")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("Success"))
                .andExpect(jsonPath("$.amountZar").value(1500.00));
        String reference = read(result, "$.reference");
        flush();

        Map<String, Object> row = jdbc.queryForMap("""
                SELECT s.status_name, r.level_name, t.amount_zar::text AS amount
                FROM bank_transaction t JOIN transaction_status s USING (status_id) JOIN risk_level r USING (risk_level_id)
                WHERE t.transaction_id = ?""", reference);
        assertThat(row).containsEntry("status_name", "Success").containsEntry("level_name", "Low").containsEntry("amount", "1500.00");
        assertThat(jdbc.queryForList("SELECT action FROM audit_log WHERE entity_name = 'bank_transaction' AND entity_key = ?",
                String.class, reference)).containsExactly("INSERT");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM fraud_alert WHERE transaction_id = ?", Integer.class, reference)).isZero();
    }

    @Test
    @DisplayName("An international payment of R30 000 breaks two rules, is High risk and gets one OPEN alert")
    void highValueInternationalPaymentRaisesAlert() throws Exception {
        ResultActions result = submit("4161019678", "International Payment", "Online Banking", "Cape Town",
                "2025-05-06T11:00:00", "30000")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("Flagged"))
                .andExpect(jsonPath("$.riskLevel").value("High"))
                .andExpect(jsonPath("$.alert.alertStatus").value("OPEN"));
        String reference = read(result, "$.reference");
        flush();

        assertThat(jdbc.queryForList("""
                SELECT r.rule_code FROM fraud_alert a JOIN fraud_alert_rule ar USING (alert_id) JOIN fraud_rule r USING (rule_id)
                WHERE a.transaction_id = ? ORDER BY r.rule_code""", String.class, reference))
                .containsExactly("HIGH_AMOUNT", "INTL_HIGH_RISK");
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM audit_log WHERE entity_name = 'fraud_alert' AND action = 'INSERT' AND new_value::text LIKE ?",
                Integer.class, "%" + reference + "%")).isEqualTo(1);
    }

    @Test
    @DisplayName("The 6th transaction within 10 minutes breaks VEL_LIMIT with 6 observed, the 5th does not")
    void velocityRuleAgainstTheDatabase() throws Exception {
        for (int minute = 0; minute < 5; minute++) {
            submit("4147338124", "POS Purchase", "POS Terminal", "Pretoria", "2025-05-07T09:0%d:00".formatted(minute), "100")
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.status").value("Success"));
        }

        submit("4147338124", "POS Purchase", "POS Terminal", "Pretoria", "2025-05-07T09:09:00", "100")
                .andExpect(jsonPath("$.status").value("Flagged"))
                .andExpect(jsonPath("$.alert.rules[0].ruleCode").value("VEL_LIMIT"))
                .andExpect(jsonPath("$.alert.rules[0].observedValue").value(6));
    }

    @Test
    @DisplayName("Durban then Cape Town 30 minutes later breaks LOC_MISMATCH, after 61 minutes it does not")
    void locationRuleAgainstTheDatabase() throws Exception {
        submit("4188320463", "ATM Withdrawal", "ATM", "Durban", "2025-05-08T08:00:00", "500").andExpect(status().isCreated());

        submit("4188320463", "ATM Withdrawal", "ATM", "Cape Town", "2025-05-08T08:30:00", "500")
                .andExpect(jsonPath("$.alert.rules[0].ruleCode").value("LOC_MISMATCH"));
        submit("4188320463", "ATM Withdrawal", "ATM", "Johannesburg", "2025-05-08T09:31:00", "500")
                .andExpect(jsonPath("$.status").value("Success"));
    }

    @Test
    @DisplayName("Assign then close an alert, the row and two audit UPDATE rows match, a second close is refused")
    void alertLifeCycle() throws Exception {
        String alertId = read(submit("4119335534", "EFT Payment", "Online Banking", "Pretoria", "2025-05-09T12:00:00", "40000"),
                "$.alert.alertId");

        mvc.perform(patch("/api/v1/alerts/{id}/assign", alertId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"analyst.two\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alertStatus").value("INVESTIGATING"));
        mvc.perform(patch("/api/v1/alerts/{id}/close", alertId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"outcome\":\"CLOSED_FRAUD\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alertStatus").value("CLOSED_FRAUD"));
        flush();

        Map<String, Object> row = jdbc.queryForMap("""
                SELECT a.alert_status, u.username, a.resolved_at IS NOT NULL AS resolved
                FROM fraud_alert a JOIN app_user u ON u.user_id = a.assigned_to WHERE a.alert_id = ?""", Long.parseLong(alertId));
        assertThat(row).containsEntry("alert_status", "CLOSED_FRAUD").containsEntry("username", "analyst.two")
                .containsEntry("resolved", true);
        List<String> updates = jdbc.queryForList("""
                SELECT new_value->>'alertStatus' FROM audit_log
                WHERE entity_name = 'fraud_alert' AND entity_key = ? AND action = 'UPDATE' ORDER BY audit_id""", String.class, alertId);
        assertThat(updates).containsExactly("INVESTIGATING", "CLOSED_FRAUD");

        mvc.perform(patch("/api/v1/alerts/{id}/close", alertId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"outcome\":\"CLOSED_FALSE_POSITIVE\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ALERT_ALREADY_CLOSED"));
    }

    @Test
    void businessRulesAreCheckedAgainstTheSeedData() throws Exception {
        submit("4199000001", "EFT Payment", "Branch", "Durban", "2025-05-10T10:00:00", "100")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ACCOUNT_INACTIVE"));
        submit("4163100814", "ATM Withdrawal", "Online Banking", "Durban", "2025-05-10T10:00:00", "100")
                .andExpect(jsonPath("$.code").value("INVALID_TYPE_CHANNEL"));
        submit("4163100814", "EFT Payment", "Branch", "Gotham", "2025-05-10T10:00:00", "100")
                .andExpect(jsonPath("$.code").value("UNKNOWN_CITY"));
        mvc.perform(get("/api/v1/accounts/0000000000/transactions"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_FOUND"));
    }

    @Test
    @DisplayName("BUG-02 a page number too big for the database offset gives 400, not 500")
    void hugePageNumberIsRefused() throws Exception {
        mvc.perform(get("/api/v1/accounts/4163100814/transactions?page=2147483647&size=100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("page"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must be less than or equal to 1000000"));
    }

    @Test
    @DisplayName("BUG-04 spaces around text values are ignored, \"Durban \" is Durban")
    void surroundingSpacesAreIgnored() throws Exception {
        submit(" 4163100814 ", " EFT Payment", "Branch ", "Durban ", "2025-05-11T10:00:00", "250")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber").value("4163100814"))
                .andExpect(jsonPath("$.transactionType").value("EFT Payment"))
                .andExpect(jsonPath("$.city").value("Durban"));
    }

    @Test
    void accountListingIsNewestFirst() throws Exception {
        submit("4195899313", "Cash Deposit", "Branch", "Polokwane", "2026-10-02T08:00:00", "100").andExpect(status().isCreated());

        String body = mvc.perform(get("/api/v1/accounts/4195899313/transactions?size=200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100))
                .andReturn().getResponse().getContentAsString();
        List<String> dates = JsonPath.read(body, "$.content[*].transactionDate");
        assertThat(dates).isSortedAccordingTo((a, b) -> b.compareTo(a));
    }
}
