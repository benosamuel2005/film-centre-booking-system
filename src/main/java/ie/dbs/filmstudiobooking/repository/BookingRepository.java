
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.Booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface BookingRepository
        extends JpaRepository<Booking, Long> {

    // Find bookings belonging to a customer
    List<Booking> findByCustomer_CustomerId(Long customerId);

    // Find bookings belonging to a screening
    List<Booking> findByEventSession_SessionId(Long sessionId);

    // Count active reserved tickets
    @Query("""
        SELECT COALESCE(SUM(b.numberOfTickets), 0)
        FROM Booking b
        WHERE b.eventSession.sessionId = :sessionId
        AND b.bookingStatus IN ('PENDING', 'CONFIRMED')
        """)
    Long countReservedTickets(
            @Param("sessionId") Long sessionId
    );

    // Find expired pending booking IDs
    @Query("""
        SELECT b.bookingId
        FROM Booking b
        WHERE b.bookingStatus = 'PENDING'
        AND (
            (
                b.expiryTime IS NOT NULL
                AND b.expiryTime <= :currentTime
            )
            OR
            (
                b.expiryTime IS NULL
                AND b.bookingDate <= :legacyDeadline
            )
            OR
            (
                b.eventSession.startTime <= :currentTime
            )
        )
        ORDER BY b.bookingId
        """)
    List<Long> findExpiredPendingBookingIds(
            @Param("currentTime") LocalDateTime currentTime,
            @Param("legacyDeadline") LocalDateTime legacyDeadline
    );
}
