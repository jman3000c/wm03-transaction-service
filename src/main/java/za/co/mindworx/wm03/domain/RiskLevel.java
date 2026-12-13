package za.co.mindworx.wm03.domain;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Reference row from {@code risk_level}: Low (1), Medium (2) or High (3).
 *
 * @author MANDLA_JIANE
 */
@Entity
@Immutable
@Table(name = "risk_level")
public class RiskLevel {

    /** No rule broken. */
    public static final String LOW = "Low";

    /** Exactly one rule broken. */
    public static final String MEDIUM = "Medium";

    /** Two or more rules broken. */
    public static final String HIGH = "High";

    @Id
    @Column(name = "risk_level_id")
    private Short riskLevelId;

    @Column(name = "level_name", nullable = false, length = 10)
    private String levelName;

    @Column(name = "severity_rank", nullable = false)
    private Short severityRank;

    /** Required by JPA. */
    protected RiskLevel() {
    }

    /**
     * Returns the surrogate key.
     *
     * @return the surrogate key
     */
    public Short getRiskLevelId() {
        return riskLevelId;
    }

    /**
     * Returns Low, Medium or High.
     *
     * @return Low, Medium or High
     */
    public String getLevelName() {
        return levelName;
    }

    /**
     * Returns 1 for Low up to 3 for High.
     *
     * @return 1 for Low up to 3 for High
     */
    public Short getSeverityRank() {
        return severityRank;
    }
}
