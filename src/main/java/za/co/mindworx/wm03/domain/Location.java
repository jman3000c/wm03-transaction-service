package za.co.mindworx.wm03.domain;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Reference row from {@code location}, one South African city and its province.
 *
 * @author MANDLA_JIANE
 */
@Entity
@Immutable
@Table(name = "location")
public class Location {

    @Id
    @Column(name = "location_id")
    private Short locationId;

    @Column(name = "city", nullable = false, length = 50)
    private String city;

    @Column(name = "province", nullable = false, length = 30)
    private String province;

    /** Required by JPA. */
    protected Location() {
    }

    /**
     * Returns the surrogate key.
     *
     * @return the surrogate key
     */
    public Short getLocationId() {
        return locationId;
    }

    /**
     * Returns the city name, unique.
     *
     * @return the city name, unique
     */
    public String getCity() {
        return city;
    }

    /**
     * Returns the province the city is in.
     *
     * @return the province the city is in
     */
    public String getProvince() {
        return province;
    }
}
