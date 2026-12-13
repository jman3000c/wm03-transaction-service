package za.co.mindworx.wm03.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;

import za.co.mindworx.wm03.domain.AuditAction;
import za.co.mindworx.wm03.fraud.FraudDetectionEngine;
import za.co.mindworx.wm03.service.AlertService;
import za.co.mindworx.wm03.service.AuditService;
import za.co.mindworx.wm03.service.BusinessRuleException;
import za.co.mindworx.wm03.service.ErrorCode;
import za.co.mindworx.wm03.service.TransactionService;
import za.co.mindworx.wm03.web.dto.TransactionRequest;
import za.co.mindworx.wm03.web.dto.TransactionResponse;

/**
 * Two requests at the same moment (BUG-01, BUG-03). These tests commit, because the race only shows between
 * two committed transactions. wm03_app has no DELETE grant, so the rows stay: each run uses a
 * random date in 2023, before any seed data, and closes the alerts it raised as false positives so
 * the analysts' OPEN queue is not affected.
 */
@SpringBootTest
@ActiveProfiles("local")
class ConcurrencyIntegrationTest {

    private static final String ACCOUNT = "4128728463";

    @Autowired
    private TransactionService transactions;
    @Autowired
    private AlertService alerts;
    @Autowired
    private JdbcTemplate jdbc;
    @MockitoSpyBean
    private FraudDetectionEngine engine;
    @MockitoSpyBean
    private AuditService audit;

    private final List<Long> raised = new ArrayList<>();

    private TransactionResponse submit(LocalDateTime date) {
        TransactionResponse response = transactions.process(new TransactionRequest(ACCOUNT, "POS Purchase", "POS Terminal",
                "Bloemfontein", date, new BigDecimal("50.00")));
        if (response.alert() != null) {
            raised.add(response.alert().alertId());
        }
        return response;
    }

    @AfterEach
    void closeRaisedAlerts() {
        raised.forEach(id -> alerts.close(id, "CLOSED_FALSE_POSITIVE"));
    }

    /**
     * Holds each request after its fraud rules ran and before it is saved, until the other request
     * has also run its rules, for at most 2 seconds. Without a lock both requests count the same
     * stored rows. With the lock the second request waits for the first to commit, the barrier
     * times out and the second request counts the first one.
     */
    private void holdAfterFraudRules(CyclicBarrier barrier) {
        doAnswer(invocation -> {
            Object result = invocation.callRealMethod();
            try {
                barrier.await(2, TimeUnit.SECONDS);
            } catch (TimeoutException | BrokenBarrierException expectedWithTheLock) {
                // the other request is waiting on the account lock
            }
            return result;
        }).when(engine).evaluate(org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("BUG-01 the 5th and 6th transaction sent at the same time, exactly one is flagged VEL_LIMIT")
    void velocityCountsAConcurrentTransaction() throws Exception {
        LocalDateTime start = LocalDateTime.of(2023, 1, 1, 0, 0)
                .plusMinutes(ThreadLocalRandom.current().nextLong(360 * 24 * 60));
        for (int minute = 0; minute < 4; minute++) {
            assertThat(submit(start.plusMinutes(minute)).status()).isEqualTo("Success");
        }

        holdAfterFraudRules(new CyclicBarrier(2));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<TransactionResponse> fifth = pool.submit(() -> submit(start.plusMinutes(4)));
            Future<TransactionResponse> sixth = pool.submit(() -> submit(start.plusMinutes(5)));
            List<String> statuses = List.of(fifth.get(20, TimeUnit.SECONDS).status(), sixth.get(20, TimeUnit.SECONDS).status());

            assertThat(statuses).as("6 transactions in 10 minutes must flag exactly one").containsExactlyInAnyOrder("Success", "Flagged");
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * Holds each alert update after its checks passed and before it commits, the same way as
     * {@link #holdAfterFraudRules(CyclicBarrier)}. Only UPDATE audit rows are held. AuditService
     * requires a running transaction, so the stub is set on the spy behind the transaction proxy.
     */
    private void holdAlertUpdates(CyclicBarrier barrier) {
        doAnswer(invocation -> {
            if (invocation.getArgument(2) == AuditAction.UPDATE) {
                try {
                    barrier.await(2, TimeUnit.SECONDS);
                } catch (TimeoutException | BrokenBarrierException expectedWithTheLock) {
                    // the other request is waiting on the row lock
                }
            }
            return invocation.callRealMethod();
        }).when(AopTestUtils.<AuditService>getUltimateTargetObject(audit)).record(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("BUG-03 two analysts close the same alert at the same time, one wins and the other gets 422")
    void concurrentCloseHasOneWinner() throws Exception {
        LocalDateTime date = LocalDateTime.of(2023, 1, 1, 0, 0)
                .plusMinutes(ThreadLocalRandom.current().nextLong(360 * 24 * 60));
        TransactionResponse flagged = transactions.process(new TransactionRequest(ACCOUNT, "EFT Payment", "Online Banking",
                "Bloemfontein", date, new BigDecimal("26000.00")));
        long alertId = flagged.alert().alertId();

        holdAlertUpdates(new CyclicBarrier(2));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<String> fraud = pool.submit(() -> closeAs(alertId, "CLOSED_FRAUD"));
            Future<String> falsePositive = pool.submit(() -> closeAs(alertId, "CLOSED_FALSE_POSITIVE"));
            List<String> results = List.of(fraud.get(20, TimeUnit.SECONDS), falsePositive.get(20, TimeUnit.SECONDS));

            assertThat(results).as("one close wins, the other is refused").contains("ALERT_ALREADY_CLOSED")
                    .anyMatch(r -> r.startsWith("CLOSED_"));
            assertThat(jdbc.queryForObject("""
                    SELECT count(*) FROM audit_log WHERE entity_name = 'fraud_alert' AND entity_key = ? AND action = 'UPDATE'""",
                    Integer.class, Long.toString(alertId))).as("audit UPDATE rows for the alert").isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }

    private String closeAs(long alertId, String outcome) {
        try {
            return alerts.close(alertId, outcome).alertStatus();
        } catch (BusinessRuleException e) {
            assertThat(e.getCode()).isEqualTo(ErrorCode.ALERT_ALREADY_CLOSED);
            return e.getCode().name();
        }
    }
}
