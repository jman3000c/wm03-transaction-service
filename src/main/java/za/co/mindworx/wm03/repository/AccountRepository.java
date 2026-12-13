package za.co.mindworx.wm03.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.mindworx.wm03.domain.Account;

/**
 * Reads account rows.
 *
 * @author MANDLA_JIANE
 */
public interface AccountRepository extends JpaRepository<Account, Long> {

    /**
     * Finds an account by the number that channel systems send.
     *
     * @param accountNumber the 10 digit account number
     * @return the row, or empty when there is none
     */
    Optional<Account> findByAccountNumber(String accountNumber);
}
