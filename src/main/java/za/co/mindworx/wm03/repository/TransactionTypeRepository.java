package za.co.mindworx.wm03.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.mindworx.wm03.domain.TransactionType;

/**
 * Reads transaction_type rows.
 *
 * @author MANDLA_JIANE
 */
public interface TransactionTypeRepository extends JpaRepository<TransactionType, Short> {

    /**
     * Finds a type by name, ignoring case, so "eft payment" matches "EFT Payment".
     *
     * @param typeName the type name from the request
     * @return the row, or empty when there is none
     */
    Optional<TransactionType> findByTypeNameIgnoreCase(String typeName);
}
