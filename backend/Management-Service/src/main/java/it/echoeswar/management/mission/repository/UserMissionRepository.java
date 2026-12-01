package it.echoeswar.management.mission.repository;

import it.echoeswar.management.mission.entity.UserMission;
import it.echoeswar.management.mission.entity.UserMissionId;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserMissionRepository extends JpaRepository<UserMission, UserMissionId> {

    @Query("""
            select userMission
            from UserMission userMission
            join fetch userMission.mission
            where userMission.id.userId = :userId
            order by userMission.mission.id
            """)
    List<UserMission> findAllByUserId(@Param("userId") UUID userId);

    /** Locks an existing progress row while its counters and reward are updated. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select userMission
            from UserMission userMission
            join fetch userMission.mission
            where userMission.id = :id
            """)
    Optional<UserMission> findByIdForUpdate(@Param("id") UserMissionId id);
}
