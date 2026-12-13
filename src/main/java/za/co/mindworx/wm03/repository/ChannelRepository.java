package za.co.mindworx.wm03.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.mindworx.wm03.domain.Channel;

/**
 * Reads channel rows.
 *
 * @author MANDLA_JIANE
 */
public interface ChannelRepository extends JpaRepository<Channel, Short> {

    /**
     * Finds a channel by name, ignoring case.
     *
     * @param channelName the channel name from the request
     * @return the row, or empty when there is none
     */
    Optional<Channel> findByChannelNameIgnoreCase(String channelName);
}
