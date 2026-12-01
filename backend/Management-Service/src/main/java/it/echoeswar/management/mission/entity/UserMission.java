package it.echoeswar.management.mission.entity;

import it.echoeswar.management.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;

/**
 * Progress of one mission for one user.
 *
 * <p>A row is created as soon as an event contributes to a mission. Completion remains one-time:
 * once {@code completedAt} is set, later events can never grant the reward again.</p>
 */
@Entity
@Table(name = "user_missions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserMission {

    @EmbeddedId
    private UserMissionId id;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @MapsId("missionId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mission_id", nullable = false)
    private Mission mission;

    @Builder.Default
    @Column(name = "progress", nullable = false)
    private long progress = 0L;

    @Builder.Default
    @Column(name = "secondary_progress", nullable = false)
    private long secondaryProgress = 0L;

    @Column(name = "completed_at")
    private Instant completedAt;
}
