package za.co.mindworx.wm03.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.mindworx.wm03.domain.RiskLevel;

/**
 * Reads risk_level rows.
 *
 * @author MANDLA_JIANE
 */
public interface RiskLevelRepository extends JpaRepository<RiskLevel, Short> {

    /**
     * Finds a risk level by its exact name, for example Low.
     *
     * @param levelName one of the RiskLevel name constants
     * @return the row, or empty when there is none
     */
    Optional<RiskLevel> findByLevelName(String levelName);
}
