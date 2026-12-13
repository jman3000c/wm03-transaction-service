package za.co.mindworx.wm03.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.mindworx.wm03.domain.Location;

/**
 * Reads location rows.
 *
 * @author MANDLA_JIANE
 */
public interface LocationRepository extends JpaRepository<Location, Short> {

    /**
     * Finds a location by city, ignoring case.
     *
     * @param city the city from the request
     * @return the row, or empty when there is none
     */
    Optional<Location> findByCityIgnoreCase(String city);
}
