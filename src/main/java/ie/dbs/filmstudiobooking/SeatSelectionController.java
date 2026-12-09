
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.EventSession;
import ie.dbs.filmstudiobooking.model.Seat;

import ie.dbs.filmstudiobooking.repository.EventSessionRepository;
import ie.dbs.filmstudiobooking.repository.SeatRepository;
import ie.dbs.filmstudiobooking.repository.SeatReservationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Map;
import java.util.HashMap;

@Controller
public class SeatSelectionController {

    private final EventSessionRepository eventSessionRepository;
    private final SeatRepository seatRepository;
    private final SeatReservationRepository seatReservationRepository;

    public SeatSelectionController(
            EventSessionRepository eventSessionRepository,
            SeatRepository seatRepository,
            SeatReservationRepository seatReservationRepository) {

        this.eventSessionRepository = eventSessionRepository;
        this.seatRepository = seatRepository;
        this.seatReservationRepository = seatReservationRepository;
    }

    @GetMapping("/bookings/seats/{sessionId}")
    public String showSeatSelection(
            @PathVariable Long sessionId,
            Model model) {

        EventSession eventSession = eventSessionRepository
                .findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Screening not found"
                ));

        Long roomId = eventSession.getRoom().getRoomId();

        List<Seat> seats = seatRepository
                .findByRoom_RoomIdOrderByRowLabelAscSeatNumberAsc(roomId);

        Set<Long> reservedSeatIds = new HashSet<>(
                seatReservationRepository.findReservedSeatIds(sessionId)
        );

        // Convert seats into simple data for JavaScript
        List<Map<String, Object>> seatData =
                seats.stream().map(seat -> {

                    Map<String, Object> item = new HashMap<>();

                    item.put("seatId", seat.getSeatId());
                    item.put("seatNumber", seat.getSeatNumber());
                    item.put("rowLabel", seat.getRowLabel());
                    item.put("available", seat.isAvailable());

                    return item;

                }).toList();

        model.addAttribute("eventSession", eventSession);
        model.addAttribute("seatData", seatData);
        model.addAttribute("reservedSeatIds", reservedSeatIds);
        model.addAttribute("ticketPrice", new BigDecimal("10.00"));

        return "seat-selection";
    }
}
