
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.CancellationRequest;
import ie.dbs.filmstudiobooking.model.Subscription;
import ie.dbs.filmstudiobooking.service.MembershipManagementService;
import ie.dbs.filmstudiobooking.service.VenueManagementAccessService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Controller
@RequestMapping({
        "/admin/memberships/cancellations",
        "/owner/memberships/cancellations"
})
public class MembershipCancellationManagementController
        extends MembershipManagementSupport {

    public MembershipCancellationManagementController(
            MembershipManagementService managementService,
            VenueManagementAccessService accessService) {

        super(managementService, accessService);
    }

    // Membership cancellation history

    @GetMapping
    @Transactional(readOnly = true)
    public String cancellationHistory(
            @RequestParam(required = false) Long venueId,
            Model model) {

        addCommonAttributes(model);

        // Verify venue access

        if (venueId != null) {
            managementService.getAccessibleVenue(venueId);
        }

        // Retrieve accessible membership cancellations

        List<CancellationRequest> cancellations =
                managementService.getMembershipCancellations()
                        .stream()
                        .filter(cancellation ->
                                matchesVenue(
                                        cancellation.getSubscription(),
                                        venueId
                                ))
                        .toList();

        // Cancellation page attributes

        model.addAttribute("cancellations", cancellations);

        model.addAttribute(
                "totalCancellations",
                cancellations.size()
        );

        model.addAttribute("selectedVenueId", venueId);

        return "membership-management-cancellations";
    }

    // Filter cancellations by venue

    private boolean matchesVenue(
            Subscription subscription,
            Long venueId) {

        if (venueId == null) {
            return true;
        }

        return subscription != null
                && subscription.isVenueMembership()
                && subscription.getMembershipVenue() != null
                && Objects.equals(
                subscription.getMembershipVenue().getVenueId(),
                venueId
        );
    }
}
