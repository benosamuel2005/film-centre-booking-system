package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.RoomRental;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RoomRentalRepository
        extends JpaRepository<RoomRental, Long> {

    // ==========================================
    // CUSTOMER RENTALS
    // ==========================================

    List<RoomRental> findByCustomer_CustomerId(
            Long customerId
    );

    List<RoomRental> findByCustomer_CustomerIdAndStatus(
            Long customerId,
            String status
    );

    Optional<RoomRental> findByRentalIdAndCustomer_CustomerId(
            Long rentalId,
            Long customerId
    );

    // ==========================================
    // ROOM RENTALS
    // ==========================================

    List<RoomRental> findByRoom_RoomId(
            Long roomId
    );

    List<RoomRental> findByStatus(
            String status
    );

    // ==========================================
    // TRANSACTIONAL RENTAL LOCKING
    // ==========================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM RoomRental r
            WHERE r.rentalId = :rentalId
            """)
    Optional<RoomRental> findByIdForUpdate(
            @Param("rentalId") Long rentalId
    );

    // ==========================================
    // OVERLAPPING RENTAL VALIDATION
    // ==========================================

    @Query("""
            SELECT r
            FROM RoomRental r
            WHERE r.room.roomId = :roomId
            AND r.startTime < :endTime
            AND r.endTime > :startTime
            AND (
                r.status = 'CONFIRMED'
                OR (
                    r.status = 'PENDING'
                    AND (
                        r.expiryTime IS NULL
                        OR r.expiryTime > :currentTime
                    )
                )
            )
            """)
    List<RoomRental> findOverlappingRentals(
            @Param("roomId") Long roomId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("currentTime") LocalDateTime currentTime
    );

    // ==========================================
    // AUTOMATIC RENTAL EXPIRY
    // ==========================================

    @Query("""
            SELECT r.rentalId
            FROM RoomRental r
            WHERE r.status = 'PENDING'
            AND (
                (
                    r.expiryTime IS NOT NULL
                    AND r.expiryTime <= :currentTime
                )
                OR r.startTime <= :currentTime
            )
            """)
    List<Long> findExpiredPendingRentalIds(
            @Param("currentTime") LocalDateTime currentTime
    );

    // ==========================================
    // UPCOMING RENTALS
    // ==========================================

    List<RoomRental>
    findByCustomer_CustomerIdAndStatusAndStartTimeAfterOrderByStartTimeAsc(
            Long customerId,
            String status,
            LocalDateTime currentTime
    );

    // ==========================================
    // COMPLETED RENTALS
    // ==========================================

    List<RoomRental> findByStatusAndEndTimeLessThanEqual(
            String status,
            LocalDateTime currentTime
    );

    // ==========================================
    // RENTAL STATISTICS
    // ==========================================

    long countByStatus(
            String status
    );

    long countByCustomer_CustomerId(
            Long customerId
    );

    long countByRoom_RoomId(
            Long roomId
    );

    // ==========================================
    // RENTAL HISTORY
    // ==========================================

    List<RoomRental>
    findByCustomer_CustomerIdOrderByCreatedAtDesc(
            Long customerId
    );

    List<RoomRental> findAllByOrderByCreatedAtDesc();
}