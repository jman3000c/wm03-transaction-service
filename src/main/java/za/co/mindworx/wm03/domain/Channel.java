package za.co.mindworx.wm03.domain;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Reference row from {@code channel}, for example ATM, Branch or Mobile App.
 *
 * @author MANDLA_JIANE
 */
@Entity
@Immutable
@Table(name = "channel")
public class Channel {

    @Id
    @Column(name = "channel_id")
    private Short channelId;

    @Column(name = "channel_name", nullable = false, length = 30)
    private String channelName;

    /** Required by JPA. */
    protected Channel() {
    }

    /** @return the surrogate key */
    public Short getChannelId() {
        return channelId;
    }

    /** @return the display name, unique */
    public String getChannelName() {
        return channelName;
    }
}
