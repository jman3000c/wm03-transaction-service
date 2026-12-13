package za.co.mindworx.wm03.web;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import za.co.mindworx.wm03.domain.AlertStatus;
import za.co.mindworx.wm03.service.AlertService;
import za.co.mindworx.wm03.service.BusinessRuleException;
import za.co.mindworx.wm03.service.ErrorCode;
import za.co.mindworx.wm03.web.dto.AlertResponse;
import za.co.mindworx.wm03.web.dto.RuleResult;

/**
 * HTTP contract of the alert endpoints, US-12 to US-14.
 */
@WebMvcTest(AlertController.class)
@Import(TestClockConfig.class)
class AlertControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AlertService service;

    private static AlertResponse alert(String status, String analyst) {
        return new AlertResponse(5L, "SB200010", "4163100814", new BigDecimal("30000.00"), "High", status, analyst,
                LocalDateTime.of(2026, 10, 1, 9, 0), null, List.of(new RuleResult("HIGH_AMOUNT", new BigDecimal("30000.00"))));
    }

    @Test
    void queueDefaultsToOpen() throws Exception {
        when(service.listByStatus(AlertStatus.OPEN)).thenReturn(List.of(alert("OPEN", null)));

        mvc.perform(get("/api/v1/alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].rules[0].ruleCode").value("HIGH_AMOUNT"));
    }

    @Test
    void unknownStatusListsTheAllowedValues() throws Exception {
        mvc.perform(get("/api/v1/alerts?status=bogus"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("status"))
                .andExpect(jsonPath("$.fieldErrors[0].message")
                        .value("must be one of [OPEN, INVESTIGATING, CLOSED_FRAUD, CLOSED_FALSE_POSITIVE]"));
    }

    @Test
    void assignReturnsTheUpdatedAlert() throws Exception {
        when(service.assign(5L, "analyst.one")).thenReturn(alert("INVESTIGATING", "analyst.one"));

        mvc.perform(patch("/api/v1/alerts/5/assign").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"analyst.one\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alertStatus").value("INVESTIGATING"))
                .andExpect(jsonPath("$.assignedTo").value("analyst.one"));
    }

    @Test
    void textAlertIdAndBlankUsernameGive400() throws Exception {
        mvc.perform(patch("/api/v1/alerts/abc/assign").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"analyst.one\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("id"));
        mvc.perform(patch("/api/v1/alerts/5/assign").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("username"));
        verify(service, never()).assign(anyLong(), anyString());
    }

    @Test
    void closeOutcomeMustBeOneOfTwo() throws Exception {
        mvc.perform(patch("/api/v1/alerts/5/close").contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"OPEN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must be CLOSED_FRAUD or CLOSED_FALSE_POSITIVE"));
    }

    @Test
    void closingAClosedAlertGives422() throws Exception {
        when(service.close(5L, "CLOSED_FRAUD"))
                .thenThrow(new BusinessRuleException(ErrorCode.ALERT_ALREADY_CLOSED, "Alert 5 is already closed"));

        mvc.perform(patch("/api/v1/alerts/5/close").contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"CLOSED_FRAUD\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ALERT_ALREADY_CLOSED"));
    }
}
