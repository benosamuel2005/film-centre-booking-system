package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.Room;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRepository
        extends JpaRepository<Room, Long> {

    // Find all rooms belonging to a venue

    List<Room> findByVenue_VenueId(Long venueId);

    // Find all available rooms

    List<Room> findByAvailableTrue();

    // Find available rooms belonging to a venue

    List<Room> findByVenue_VenueIdAndAvailableTrue(
            Long venueId
    );

    // Find rooms connected to studio listings

    List<Room> findByStudioIsNotNull();

    // Find available rooms with available studio listings

    List<Room> findByAvailableTrueAndStudio_AvailableTrue();

    // Find the physical room associated with a studio

    Optional<Room> findByStudio_Id(Long studioId);

    // Find rooms by minimum capacity

    List<Room> findByCapacityGreaterThanEqual(
            int capacity
    );

    // Find available rooms by minimum capacity

    List<Room> findByAvailableTrueAndCapacityGreaterThanEqual(
            int capacity
    );

    // Find rooms belonging to a specific room type

    List<Room> findByRoomType_RoomTypeId(
            Long roomTypeId
    );

    // Lock a room during reservation processing

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r FROM Room r
            WHERE r.roomId = :roomId
            """)
    Optional<Room> findByIdForUpdate(
            @Param("roomId") Long roomId
    );

    // Count rooms belonging to a venue

    long countByVenue_VenueId(Long venueId);
}