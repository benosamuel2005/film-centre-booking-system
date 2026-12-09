
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.SeatReservation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SeatReservationRepository
        extends JpaRepository<SeatReservation, Long> {

    // Get all booked or pending seats for a screening
    @Query("""
        SELECT sr.seat.seatId
        FROM SeatReservation sr
        WHERE sr.eventSession.sessionId = :sessionId
        AND sr.reservationStatus IN ('PENDING', 'CONFIRMED')
        """)
    List<Long> findReservedSeatIds(
            @Param("sessionId") Long sessionId
    );

    // Get all seat reservations for a booking
    List<SeatReservation> findByBooking_BookingId(
            Long bookingId
    );
}
