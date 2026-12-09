
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.service.MembershipManagementService;
import ie.dbs.filmstudiobooking.service.VenueManagementAccessService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;

public abstract class MembershipManagementSupport {

    protected final MembershipManagementService managementService;
    protected final VenueManagementAccessService accessService;

    protected MembershipManagementSupport(
            MembershipManagementService managementService,
            VenueManagementAccessService accessService) {

        this.managementService = managementService;
        this.accessService = accessService;
    }

    @ModelAttribute
    public void verifyManagementAccess(HttpServletRequest request) {

        boolean administrator = accessService.isAdministrator();
        String path = request.getServletPath();

        if (path.startsWith("/admin/") && !administrator) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Administrator access is required.");
        }

        if (path.startsWith("/owner/") && administrator) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Venue owner access is required.");
        }

        if (!administrator) {
            accessService.getCurrentVenueOwner();
        }
    }

    protected String getBaseUrl() {
        return accessService.isAdministrator()
                ? "/admin/memberships"
                : "/owner/memberships";
    }

    protected void requireAdministrator() {
        if (!accessService.isAdministrator()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Administrator access is required.");
        }
    }

    protected void addCommonAttributes(Model model) {

        boolean administrator = accessService.isAdministrator();

        model.addAttribute("baseUrl", getBaseUrl());
        model.addAttribute("isAdministrator", administrator);
        model.addAttribute("isVenueOwner", !administrator);
        model.addAttribute("venues",
                managementService.getAccessibleVenues());

        model.addAttribute("membershipManagementPage", true);
        model.addAttribute("currentDate", LocalDate.now());
        model.addAttribute("currentTime", LocalDateTime.now());
        model.addAttribute("refundProcessingAvailable", false);
        model.addAttribute("simulatedPayment", true);
    }
}
