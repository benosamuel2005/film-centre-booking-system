package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.RoomMaintenance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RoomMaintenanceRepository
        extends JpaRepository<RoomMaintenance, Long> {

    // Find all maintenance records for a room

    List<RoomMaintenance> findByRoom_RoomId(
            Long roomId
    );

    // Find maintenance records by status

    List<RoomMaintenance> findByStatus(
            String status
    );

    // Find maintenance records by venue

    List<RoomMaintenance> findByRoom_Venue_VenueId(
            Long venueId
    );

    // Find overlapping maintenance periods

    @Query("""
            SELECT m FROM RoomMaintenance m
            WHERE m.room.roomId = :roomId
            AND m.startTime < :endTime
            AND (
                m.endTime IS NULL
                OR m.endTime > :startTime
            )
            AND UPPER(m.status) NOT IN (
                'COMPLETED', 'CANCELLED'
            )
            """)
    List<RoomMaintenance> findOverlappingMaintenance(
            @Param("roomId") Long roomId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    // Find upcoming maintenance records

    List<RoomMaintenance>
    findByRoom_RoomIdAndStartTimeAfterOrderByStartTimeAsc(
            Long roomId,
            LocalDateTime currentTime
    );

    // Count maintenance records by status

    long countByStatus(String status);
}