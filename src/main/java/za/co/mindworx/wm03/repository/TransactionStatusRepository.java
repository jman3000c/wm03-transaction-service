package za.co.mindworx.wm03.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.mindworx.wm03.domain.TransactionStatus;

/**
 * Reads transaction_status rows.
 *
 * @author MANDLA_JIANE
 */
public interface TransactionStatusRepository extends JpaRepository<TransactionStatus, Short> {

    /**
     * Finds a status by its exact name, for example Success.
     *
     * @param statusName one of the TransactionStatus name constants
     * @return the row, or empty when there is none
     */
    Optional<TransactionStatus> findByStatusName(String statusName);
}
