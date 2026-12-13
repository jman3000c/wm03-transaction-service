package za.co.mindworx.wm03.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

/**
 * NFR-01 and NFR-08 over a real HTTP connection to the embedded server.
 *
 * <p>NFR-01 is measured on warm requests, as agreed on the 16 October review. The first request
 * after start also loads classes and warms the connection pool (R-11, 645 ms in WA0103), so it is
 * logged but not counted. The timed requests commit 60 rows to wm03_txn, one per day in 2022 so no
 * fraud rule breaks and no alert is raised.</p>
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local")
class NonFunctionalIntegrationTest {

    private static final Logger log = LoggerFactory.getLogger(NonFunctionalIntegrationTest.class);
    private static final int WARM_UP = 10;
    private static final int MEASURED = 50;
    private static final long LIMIT_MS = 500;

    @LocalServerPort
    private int port;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> send(String method, String path, String body) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private long timedPost(LocalDate day) throws IOException, InterruptedException {
        String body = """
                {"accountNumber":"4155176955","transactionType":"Online Transfer","channel":"Mobile App",
                 "city":"Port Elizabeth","transactionDate":"%sT12:00:00","amountZar":100.00}""".formatted(day);
        long start = System.nanoTime();
        HttpResponse<String> response = send("POST", "/api/v1/transactions", body);
        long ms = (System.nanoTime() - start) / 1_000_000;
        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.body()).contains("\"status\":\"Success\"");
        return ms;
    }

    @Test
    @DisplayName("NFR-01 warm POST /api/v1/transactions p95 is under 500 ms")
    void postIsUnder500Milliseconds() throws Exception {
        List<LocalDate> days = new ArrayList<>(LocalDate.of(2022, 1, 1).datesUntil(LocalDate.of(2023, 1, 1)).toList());
        Collections.shuffle(days, ThreadLocalRandom.current());

        long cold = timedPost(days.get(0));
        for (int i = 1; i < WARM_UP; i++) {
            timedPost(days.get(i));
        }
        List<Long> times = new ArrayList<>();
        for (int i = 0; i < MEASURED; i++) {
            times.add(timedPost(days.get(WARM_UP + i)));
        }
        Collections.sort(times);
        long p50 = times.get(MEASURED / 2 - 1);
        long p95 = times.get((int) Math.ceil(MEASURED * 0.95) - 1);
        long max = times.get(MEASURED - 1);
        double mean = times.stream().mapToLong(Long::longValue).average().orElse(0);

        String report = """
                NFR-01 POST /api/v1/transactions, %d warm requests after %d warm-up
                first request after start  %d ms (not counted)
                mean %.1f ms, p50 %d ms, p95 %d ms, max %d ms, limit %d ms
                sorted times %s
                """.formatted(MEASURED, WARM_UP, cold, mean, p50, p95, max, LIMIT_MS, times);
        log.info("\n{}", report);
        Files.writeString(Path.of("target", "nfr-01-timing.txt"), report);

        assertThat(p95).as("p95 of warm POST requests in ms").isLessThan(LIMIT_MS);
    }

    @Test
    @DisplayName("NFR-08 health is UP and no other Actuator endpoint is exposed")
    void onlyHealthIsExposed() throws Exception {
        HttpResponse<String> health = send("GET", "/actuator/health", null);
        assertThat(health.statusCode()).isEqualTo(200);
        assertThat(health.body()).contains("\"status\":\"UP\"");

        for (String endpoint : List.of("/actuator/env", "/actuator/beans", "/actuator/info", "/actuator/metrics", "/actuator/loggers")) {
            assertThat(send("GET", endpoint, null).statusCode()).as(endpoint).isEqualTo(404);
        }
    }
}
