
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Venue;
import ie.dbs.filmstudiobooking.repository.VenueRepository;
import ie.dbs.filmstudiobooking.repository.EventSessionRepository;
import java.time.LocalDateTime;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Controller
public class VenueDetailsController {

    private final VenueRepository venueRepository;
    private final EventSessionRepository eventSessionRepository;

    public VenueDetailsController(
            VenueRepository venueRepository,
            EventSessionRepository eventSessionRepository) {

        this.venueRepository = venueRepository;
        this.eventSessionRepository = eventSessionRepository;
    }

    @GetMapping("/venues/{id}")
    public String venueDetails(@PathVariable Long id, Model model) {

        Venue venue = venueRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Venue not found"));

        model.addAttribute("venue", venue);

        model.addAttribute(
                "screenings",
                eventSessionRepository
                        .findUpcomingScreeningsByVenue(
                                id,
                                LocalDateTime.now()
                        )
        );

        return "venue-details";    }
}
