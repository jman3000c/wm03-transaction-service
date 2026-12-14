package za.co.mindworx.wm03.web;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import za.co.mindworx.wm03.service.BusinessRuleException;
import za.co.mindworx.wm03.service.ErrorCode;
import za.co.mindworx.wm03.service.NotFoundException;
import za.co.mindworx.wm03.service.TransactionService;
import za.co.mindworx.wm03.web.dto.PageResponse;
import za.co.mindworx.wm03.web.dto.TransactionResponse;

/**
 * HTTP contract of the transaction endpoints, US-01, US-02, US-04, US-05 and US-16. The service is
 * a mock, so these tests check status codes, headers and the error body only.
 */
@WebMvcTest(TransactionController.class)
@Import(TestClockConfig.class)
class TransactionControllerTest {

    private static final String VALID = """
            {"accountNumber":"4163100814","transactionType":"EFT Payment","channel":"Branch",
             "city":"Durban","transactionDate":"2026-10-01T09:30:00","amountZar":1500.00}""";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TransactionService service;

    private static TransactionResponse response(String reference) {
        return new TransactionResponse(reference, "4163100814", "EFT Payment", "DEBIT", "Branch", "Durban",
                LocalDateTime.of(2026, 10, 1, 9, 30), new BigDecimal("1500.00"), "Success", "Low", null);
    }

    @Test
    @DisplayName("POST returns 201 with a Location header and the stored transaction")
    void createReturns201() throws Exception {
        when(service.process(any())).thenReturn(response("SB200123"));

        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/transactions/SB200123"))
                .andExpect(jsonPath("$.reference").value("SB200123"))
                .andExpect(jsonPath("$.status").value("Success"))
                .andExpect(jsonPath("$.transactionDate").value("2026-10-01T09:30:00"));
    }

    @Test
    @DisplayName("An empty body lists every missing field, sorted by name, and the service is not called")
    void emptyBodyListsEveryField() throws Exception {
        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("6 fields are invalid"))
                .andExpect(jsonPath("$.fieldErrors[*].field").value(contains(
                        "accountNumber", "amountZar", "channel", "city", "transactionDate", "transactionType")))
                .andExpect(jsonPath("$.timestamp").value("2026-10-01T10:00:00+02:00"));
        verify(service, never()).process(any());
    }

    @Test
    void badAccountNumberAndAmountAreNamed() throws Exception {
        String body = VALID.replace("4163100814", "41631").replace("1500.00", "-5.123");

        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field").value(contains("accountNumber", "amountZar", "amountZar")));
    }

    @Test
    @DisplayName("A text amount gives 400 naming amountZar, without the Jackson message")
    void wrongTypeIsNamed() throws Exception {
        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID.replace("1500.00", "\"abc\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("amountZar"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("has a value of the wrong type or format"));
    }

    @Test
    @DisplayName("BUG-04 a city of only spaces is still blank after stripping")
    void spacesOnlyIsBlank() throws Exception {
        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID.replace("\"Durban\"", "\"   \"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("city"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("must not be blank"));
    }

    @Test
    void brokenJsonIsMalformed() throws Exception {
        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content("{\"accountNumber\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void businessRuleGives422WithItsCode() throws Exception {
        when(service.process(any())).thenThrow(new BusinessRuleException(ErrorCode.ACCOUNT_INACTIVE, "Account 4199000001 is not active"));

        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("ACCOUNT_INACTIVE"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(0)));
    }

    @Test
    void textBodyGives415AndDeleteGives405() throws Exception {
        mvc.perform(post("/api/v1/transactions").contentType(MediaType.TEXT_PLAIN).content(VALID))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        mvc.perform(delete("/api/v1/transactions/SB200000"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    @DisplayName("An unexpected failure gives a plain 500 with no exception text")
    void unexpectedFailureHidesDetails() throws Exception {
        when(service.process(any())).thenThrow(new IllegalStateException("org.postgresql secret detail"));

        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"));
    }

    @Test
    void lookupFoundAndNotFound() throws Exception {
        when(service.findByReference("SB200000")).thenReturn(response("SB200000"));
        when(service.findByReference("SB999999"))
                .thenThrow(new NotFoundException(ErrorCode.TRANSACTION_NOT_FOUND, "Transaction SB999999 not found"));

        mvc.perform(get("/api/v1/transactions/SB200000")).andExpect(status().isOk())
                .andExpect(jsonPath("$.reference").value("SB200000"));
        mvc.perform(get("/api/v1/transactions/SB999999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TRANSACTION_NOT_FOUND"));
    }

    @Test
    void listUsesDefaultsAndRejectsBadPaging() throws Exception {
        when(service.listForAccount("4163100814", 0, 20))
                .thenReturn(new PageResponse<>(List.of(response("SB200000")), 0, 20, 1, 1));

        mvc.perform(get("/api/v1/accounts/4163100814/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.size").value(20));
        mvc.perform(get("/api/v1/accounts/4163100814/transactions?page=-1&size=0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[*].field").value(contains("page", "size")));
    }

    @Test
    void unknownUrlGives404() throws Exception {
        mvc.perform(get("/api/v1/nothing-here"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @DisplayName("DEF-01 every response carries X-Content-Type-Options nosniff")
    void everyResponseCarriesNosniff() throws Exception {
        when(service.findByReference("SB200000")).thenReturn(response("SB200000"));
        when(service.findByReference("SB999999"))
                .thenThrow(new NotFoundException(ErrorCode.TRANSACTION_NOT_FOUND, "Transaction SB999999 not found"));

        mvc.perform(get("/api/v1/transactions/SB200000")).andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        mvc.perform(get("/api/v1/transactions/SB999999")).andExpect(status().isNotFound())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }
}
