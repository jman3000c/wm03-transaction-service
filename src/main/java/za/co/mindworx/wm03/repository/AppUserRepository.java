package za.co.mindworx.wm03.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.mindworx.wm03.domain.AppUser;

/**
 * Reads {@code app_user} rows.
 *
 * @author MANDLA_JIANE
 */
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    /**
     * Finds a user by login name, exact match.
     *
     * @param username the username from the assign request
     * @return the user, or empty when there is none
     */
    Optional<AppUser> findByUsername(String username);
}
