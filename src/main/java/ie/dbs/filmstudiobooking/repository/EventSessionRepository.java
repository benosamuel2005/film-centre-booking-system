package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.EventSession;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EventSessionRepository
        extends JpaRepository<EventSession, Long> {

    // Find all screenings by venue

    List<EventSession> findByRoom_Venue_VenueIdOrderByStartTimeAsc(
            Long venueId
    );

    // Find upcoming venue screenings linked to movies

    @Query("""
            SELECT e FROM EventSession e
            JOIN FETCH e.movie
            WHERE e.room.venue.venueId = :venueId
            AND e.startTime > :currentTime
            ORDER BY e.startTime ASC
            """)
    List<EventSession> findUpcomingScreeningsByVenue(
            @Param("venueId") Long venueId,
            @Param("currentTime") LocalDateTime currentTime
    );

    // Find all screenings associated with a room

    List<EventSession> findByRoom_RoomIdOrderByStartTimeAsc(
            Long roomId
    );

    // Find upcoming screenings in a room

    List<EventSession>
    findByRoom_RoomIdAndStartTimeAfterOrderByStartTimeAsc(
            Long roomId,
            LocalDateTime currentTime
    );

    // Find screenings overlapping a requested rental period

    @Query("""
            SELECT e FROM EventSession e
            WHERE e.room.roomId = :roomId
            AND e.startTime < :endTime
            AND e.endTime > :startTime
            """)
    List<EventSession> findOverlappingScreenings(
            @Param("roomId") Long roomId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    // Count screenings overlapping a requested rental period

    @Query("""
            SELECT COUNT(e) FROM EventSession e
            WHERE e.room.roomId = :roomId
            AND e.startTime < :endTime
            AND e.endTime > :startTime
            """)
    long countOverlappingScreenings(
            @Param("roomId") Long roomId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    // Count screenings associated with a room

    long countByRoom_RoomId(Long roomId);
}