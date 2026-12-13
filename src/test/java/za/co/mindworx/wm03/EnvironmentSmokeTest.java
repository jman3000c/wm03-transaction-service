package za.co.mindworx.wm03;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * WA0102.03 environment smoke test.
 *
 * <p>Proves the programming environment is ready before any feature code is written. It needs the
 * local PostgreSQL 16 database {@code wm03_txn} on port 5434 and the {@code DB_PASSWORD}
 * environment variable, as described in SETUP.md. Unit tests added in WA0104 do not need a database.</p>
 *
 * @author MANDLA_JIANE
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class EnvironmentSmokeTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Connects to wm03_txn on port 5434 as the wm03_app role")
    void connectsToTheWm03DatabaseAsTheApplicationRole() {
        assertThat(jdbc.queryForObject("SELECT current_database()", String.class)).isEqualTo("wm03_txn");
        assertThat(jdbc.queryForObject("SELECT current_setting('port')", String.class)).isEqualTo("5434");
        assertThat(jdbc.queryForObject("SELECT current_user", String.class)).isEqualTo("wm03_app");
    }

    @Test
    @DisplayName("Schema matches ERD v1.3 with 13 tables")
    void schemaHasTheThirteenErdTables() {
        Integer tables = jdbc.queryForObject(
                "SELECT count(*) FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE'",
                Integer.class);
        assertThat(tables).isEqualTo(13);
    }

    @Test
    @DisplayName("WM03 additions are in place (reference sequence, INTL_HIGH_RISK threshold)")
    void wm03AdditionsArePresent() {
        Integer sequences = jdbc.queryForObject(
                "SELECT count(*) FROM pg_sequences WHERE sequencename = 'bank_transaction_ref_seq'", Integer.class);
        BigDecimal intlThreshold = jdbc.queryForObject(
                "SELECT threshold_value FROM fraud_rule WHERE rule_code = 'INTL_HIGH_RISK'", BigDecimal.class);

        assertThat(sequences).isEqualTo(1);
        assertThat(intlThreshold).isEqualByComparingTo("10000");
    }

    @Test
    @DisplayName("GET /actuator/health reports UP with the database component UP")
    void healthEndpointReportsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.db.status").value("UP"));
    }
}
