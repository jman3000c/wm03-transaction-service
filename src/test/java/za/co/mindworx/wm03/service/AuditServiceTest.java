package za.co.mindworx.wm03.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tools.jackson.databind.json.JsonMapper;

import za.co.mindworx.wm03.domain.AuditAction;
import za.co.mindworx.wm03.domain.AuditLog;
import za.co.mindworx.wm03.repository.AuditLogRepository;
import za.co.mindworx.wm03.support.TestData;

/**
 * US-15 audit rows with old and new values as JSON.
 */
@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock
    private AuditLogRepository logs;

    @Test
    void insertRowHasNoOldValueAndTheNewValueAsJson() {
        AuditService audit = new AuditService(logs, JsonMapper.builder().build(), TestData.fixedClock());
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("reference", "SB200001");
        values.put("transactionDate", TestData.now());

        audit.record(AuditService.BANK_TRANSACTION, "SB200001", AuditAction.INSERT, null, null, values);

        ArgumentCaptor<AuditLog> row = ArgumentCaptor.forClass(AuditLog.class);
        verify(logs).save(row.capture());
        assertThat(row.getValue().getEntityName()).isEqualTo("bank_transaction");
        assertThat(row.getValue().getEntityKey()).isEqualTo("SB200001");
        assertThat(row.getValue().getAction()).isEqualTo(AuditAction.INSERT);
        assertThat(row.getValue().getUserId()).isNull();
        assertThat(row.getValue().getOldValue()).isNull();
        assertThat(row.getValue().getNewValue()).isEqualTo("{\"reference\":\"SB200001\",\"transactionDate\":\"2026-10-01T10:00:00\"}");
        assertThat(row.getValue().getLoggedAt()).isEqualTo(TestData.now());
    }

    @Test
    void updateRowKeepsTheUserAndBothValues() {
        AuditService audit = new AuditService(logs, JsonMapper.builder().build(), TestData.fixedClock());

        audit.record(AuditService.FRAUD_ALERT, "7", AuditAction.UPDATE, 1L, Map.of("alertStatus", "OPEN"),
                Map.of("alertStatus", "INVESTIGATING"));

        ArgumentCaptor<AuditLog> row = ArgumentCaptor.forClass(AuditLog.class);
        verify(logs).save(row.capture());
        assertThat(row.getValue().getUserId()).isEqualTo(1L);
        assertThat(row.getValue().getOldValue()).isEqualTo("{\"alertStatus\":\"OPEN\"}");
        assertThat(row.getValue().getNewValue()).isEqualTo("{\"alertStatus\":\"INVESTIGATING\"}");
    }
}
