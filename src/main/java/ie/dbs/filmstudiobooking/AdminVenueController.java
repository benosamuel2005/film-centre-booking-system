package ie.dbs.filmstudiobooking.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;

@Controller
@RequestMapping("/admin/venues")
public class AdminVenueController {

    // ==========================================
    // VENUE MANAGEMENT PAGE
    // ==========================================

    @GetMapping({"", "/"})
    public String manageVenues(
            Model model,
            Principal principal) {

        model.addAttribute(
                "adminEmail",
                principal.getName()
        );

        return "admin/venues";
    }
}