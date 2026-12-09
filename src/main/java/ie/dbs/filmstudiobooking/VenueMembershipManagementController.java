
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.service.MembershipManagementService;
import ie.dbs.filmstudiobooking.service.MembershipManagementService.PlanDetails;
import ie.dbs.filmstudiobooking.service.VenueManagementAccessService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping({
        "/admin/memberships/venue",
        "/owner/memberships/venue"
})
public class VenueMembershipManagementController
        extends MembershipManagementSupport {

    public VenueMembershipManagementController(
            MembershipManagementService managementService,
            VenueManagementAccessService accessService) {

        super(managementService, accessService);
    }

    // Create venue membership page

    @GetMapping("/new")
    @Transactional(readOnly = true)
    public String newVenuePlan(
            @RequestParam(required = false) Long venueId,
            Model model) {

        List<Venue> venues =
                managementService.getAccessibleVenues();

        Long selectedVenueId = venueId;

        if (selectedVenueId == null && !venues.isEmpty()) {
            selectedVenueId = venues.getFirst().getVenueId();
        }

        Venue selectedVenue = null;

        if (selectedVenueId != null) {
            selectedVenue = managementService
                    .getAccessibleVenue(selectedVenueId);
        }

        PlanDetails details = new PlanDetails(
                "", "", "", null, null,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );

        addPlanFormAttributes(
                model, details, false,
                null, selectedVenueId, false
        );

        model.addAttribute("selectedVenue", selectedVenue);
        model.addAttribute("venueAvailable", !venues.isEmpty());

        return "membership-plan-form";
    }

    // Edit venue membership page

    @GetMapping("/edit/{venuePlanId}")
    @Transactional(readOnly = true)
    public String editVenuePlan(
            @PathVariable Long venuePlanId,
            Model model) {

        VenueMembershipPlan plan =
                managementService.getVenuePlan(venuePlanId);

        PlanDetails details =
                managementService.getVenuePlanDetails(venuePlanId);

        addPlanFormAttributes(
                model,
                details,
                true,
                venuePlanId,
                plan.getVenue().getVenueId(),
                Boolean.TRUE.equals(plan.getActive())
        );

        model.addAttribute("venuePlan", plan);
        model.addAttribute("selectedVenue", plan.getVenue());
        model.addAttribute("venueAvailable", true);

        model.addAttribute(
                "subscriberCount",
                managementService
                        .getVenuePlanSubscriberCount(venuePlanId)
        );

        return "membership-plan-form";
    }

    // Create venue membership

    @PostMapping("/create")
    public String createVenuePlan(
            @RequestParam Long venueId,
            @ModelAttribute("planDetails") PlanDetails details,
            RedirectAttributes redirectAttributes) {

        managementService.getAccessibleVenue(venueId);

        try {

            VenueMembershipPlan plan =
                    managementService.createVenuePlan(
                            venueId, details);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Venue membership plan created. "
                            + "Activate the plan when ready for customers."
            );

            return "redirect:" + getBaseUrl()
                    + "/venue/edit/" + plan.getVenuePlanId();

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            preservePlanFormError(
                    details,
                    exception.getMessage(),
                    redirectAttributes
            );

        } catch (DataIntegrityViolationException exception) {

            preservePlanFormError(
                    details,
                    "Unable to save the venue plan. "
                            + "Check the plan name and values.",
                    redirectAttributes
            );

        } catch (ResponseStatusException exception) {

            handleManagementError(exception, redirectAttributes);

            redirectAttributes.addFlashAttribute(
                    "planDetails", details);
        }

        redirectAttributes.addAttribute("venueId", venueId);

        return "redirect:" + getBaseUrl() + "/venue/new";
    }

    // Update venue membership

    @PostMapping("/update/{venuePlanId}")
    public String updateVenuePlan(
            @PathVariable Long venuePlanId,
            @ModelAttribute("planDetails") PlanDetails details,
            RedirectAttributes redirectAttributes) {

        managementService.getVenuePlan(venuePlanId);

        try {

            managementService.updateVenuePlan(
                    venuePlanId, details);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Venue membership plan updated. "
                            + "Existing purchased memberships "
                            + "remain unchanged."
            );

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            preservePlanFormError(
                    details,
                    exception.getMessage(),
                    redirectAttributes
            );

        } catch (DataIntegrityViolationException exception) {

            preservePlanFormError(
                    details,
                    "Unable to update the venue plan.",
                    redirectAttributes
            );

        } catch (ResponseStatusException exception) {

            handleManagementError(exception, redirectAttributes);

            redirectAttributes.addFlashAttribute(
                    "planDetails", details);
        }

        return "redirect:" + getBaseUrl()
                + "/venue/edit/" + venuePlanId;
    }

    // Activate venue membership

    @PostMapping("/{venuePlanId}/activate")
    public String activateVenuePlan(
            @PathVariable Long venuePlanId,
            RedirectAttributes redirectAttributes) {

        return changeVenuePlanStatus(
                venuePlanId, true, redirectAttributes);
    }

    // Deactivate venue membership

    @PostMapping("/{venuePlanId}/deactivate")
    public String deactivateVenuePlan(
            @PathVariable Long venuePlanId,
            RedirectAttributes redirectAttributes) {

        return changeVenuePlanStatus(
                venuePlanId, false, redirectAttributes);
    }

    // Change membership status

    private String changeVenuePlanStatus(
            Long venuePlanId,
            boolean active,
            RedirectAttributes redirectAttributes) {

        managementService.getVenuePlan(venuePlanId);

        try {

            managementService.setVenuePlanActive(
                    venuePlanId, active);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    active
                            ? "Membership plan activated successfully."
                            : "Membership plan deactivated. "
                            + "Existing paid memberships remain unchanged."
            );

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            addErrorMessage(
                    exception.getMessage(),
                    redirectAttributes
            );

        } catch (ResponseStatusException exception) {

            handleManagementError(exception, redirectAttributes);

        } catch (DataIntegrityViolationException exception) {

            addErrorMessage(
                    "Unable to change membership plan status.",
                    redirectAttributes
            );
        }

        return "redirect:" + getBaseUrl();
    }

    // Membership form attributes

    private void addPlanFormAttributes(
            Model model,
            PlanDetails details,
            boolean editMode,
            Long planId,
            Long selectedVenueId,
            boolean active) {

        addCommonAttributes(model);

        String formAction = editMode
                ? getBaseUrl() + "/venue/update/" + planId
                : getBaseUrl() + "/venue/create";

        model.addAttribute("membershipType", "VENUE");
        model.addAttribute("platformMembership", false);
        model.addAttribute("venueMembership", true);
        model.addAttribute("editMode", editMode);
        model.addAttribute("planId", planId);
        model.addAttribute("selectedVenueId", selectedVenueId);
        model.addAttribute("planActive", active);
        model.addAttribute("formAction", formAction);

        model.addAttribute(
                "formTitle",
                editMode
                        ? "Edit membership plan"
                        : "Create membership plan"
        );

        if (!model.containsAttribute("planDetails")) {
            model.addAttribute("planDetails", details);
        }

        model.addAttribute(
                "maximumDiscount", new BigDecimal("99.99"));

        model.addAttribute(
                "maximumPrice", new BigDecimal("99999999.99"));

        model.addAttribute("durationMonths", 1);
        model.addAttribute("annualMembershipOptional", true);
        model.addAttribute("venueSelectionLocked", editMode);
    }

    // Preserve form values when validation fails

    private void preservePlanFormError(
            PlanDetails details,
            String message,
            RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(
                "planDetails", details);

        addErrorMessage(message, redirectAttributes);
    }

    // Error message helper

    private void addErrorMessage(
            String message,
            RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(
                "errorMessage",
                message == null || message.isBlank()
                        ? "Unable to complete the requested action."
                        : message
        );
    }

    // Preserve security and resource errors

    private void handleManagementError(
            ResponseStatusException exception,
            RedirectAttributes redirectAttributes) {

        int status = exception.getStatusCode().value();

        if (status != 400 && status != 409) {
            throw exception;
        }

        addErrorMessage(
                exception.getReason(),
                redirectAttributes
        );
    }
}
