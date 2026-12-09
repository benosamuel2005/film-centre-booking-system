
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.Seat;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SeatRepository
        extends JpaRepository<Seat, Long> {

    List<Seat> findByRoom_RoomIdOrderByRowLabelAscSeatNumberAsc(
            Long roomId
    );

}
