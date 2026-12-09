
package ie.dbs.filmstudiobooking.controller;

import ie.dbs.filmstudiobooking.model.Venue;
import ie.dbs.filmstudiobooking.repository.VenueRepository;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class VenueController {

    private final VenueRepository venueRepository;

    public VenueController(VenueRepository venueRepository) {
        this.venueRepository = venueRepository;
    }

    @GetMapping("/venues")
    public String showVenues(Model model) {

        List<Venue> venues = venueRepository.findAll();

        model.addAttribute("venues", venues);

        return "venues";
    }
}
