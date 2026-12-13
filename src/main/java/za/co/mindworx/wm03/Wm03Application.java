package za.co.mindworx.wm03;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the WM03 transaction service.
 *
 * <p>The service receives transactions over REST, checks them against the fraud rules in the
 * {@code fraud_rule} table and stores the result in the {@code wm03_txn} PostgreSQL database.
 * Design baseline is WA0101 (architecture v1.1, class diagram v1.0). Features are added in WA0103.</p>
 *
 * @author MANDLA_JIANE
 */
@SpringBootApplication
public class Wm03Application {

    /** Created by Spring. */
    public Wm03Application() {
    }

    /**
     * Starts the application.
     *
     * @param args command line arguments, passed on to Spring Boot
     */
    public static void main(String[] args) {
        SpringApplication.run(Wm03Application.class, args);
    }
}
