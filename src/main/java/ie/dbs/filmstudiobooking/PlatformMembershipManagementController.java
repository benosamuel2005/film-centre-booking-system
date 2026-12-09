
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.PlatformMembershipPlan;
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

@Controller
@RequestMapping("/admin/memberships/platform")
public class PlatformMembershipManagementController
        extends MembershipManagementSupport {

    public PlatformMembershipManagementController(
            MembershipManagementService managementService,
            VenueManagementAccessService accessService) {

        super(managementService, accessService);
    }

    // ==========================================
    // CREATE PLATFORM PLAN PAGE
    // ==========================================

    @GetMapping("/new")
    @Transactional(readOnly = true)
    public String newPlatformPlan(Model model) {

        requireAdministrator();

        PlanDetails details = new PlanDetails(
                "", "", "", null, null,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );

        addPlanFormAttributes(
                model, details, false, null, false);

        return "membership-plan-form";
    }

    // ==========================================
    // EDIT PLATFORM PLAN PAGE
    // ==========================================

    @GetMapping("/edit/{planId}")
    @Transactional(readOnly = true)
    public String editPlatformPlan(
            @PathVariable Long planId,
            Model model) {

        requireAdministrator();

        PlatformMembershipPlan plan =
                managementService.getPlatformPlan(planId);

        PlanDetails details =
                managementService.getPlatformPlanDetails(planId);

        addPlanFormAttributes(
                model,
                details,
                true,
                planId,
                Boolean.TRUE.equals(plan.getActive())
        );

        model.addAttribute("platformPlan", plan);

        model.addAttribute(
                "subscriberCount",
                managementService
                        .getPlatformPlanSubscriberCount(planId)
        );

        return "membership-plan-form";
    }

    // ==========================================
    // CREATE PLATFORM MEMBERSHIP
    // ==========================================

    @PostMapping("/create")
    public String createPlatformPlan(
            @ModelAttribute("planDetails") PlanDetails details,
            RedirectAttributes redirectAttributes) {

        requireAdministrator();

        try {

            PlatformMembershipPlan plan =
                    managementService.createPlatformPlan(details);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Platform membership plan created. "
                            + "Activate it when ready for customers."
            );

            return "redirect:" + getBaseUrl()
                    + "/platform/edit/" + plan.getPlanId();

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            preserveFormError(
                    details,
                    exception.getMessage(),
                    redirectAttributes
            );

        } catch (DataIntegrityViolationException exception) {

            preserveFormError(
                    details,
                    "Unable to save the plan. Check for duplicate "
                            + "names or invalid database values.",
                    redirectAttributes
            );

        } catch (ResponseStatusException exception) {

            handleManagementError(exception, redirectAttributes);

            redirectAttributes.addFlashAttribute(
                    "planDetails", details);
        }

        return "redirect:" + getBaseUrl() + "/platform/new";
    }

    // ==========================================
    // UPDATE PLATFORM MEMBERSHIP
    // ==========================================

    @PostMapping("/update/{planId}")
    public String updatePlatformPlan(
            @PathVariable Long planId,
            @ModelAttribute("planDetails") PlanDetails details,
            RedirectAttributes redirectAttributes) {

        requireAdministrator();

        managementService.getPlatformPlan(planId);

        try {

            managementService.updatePlatformPlan(planId, details);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Platform membership plan updated. "
                            + "Existing purchased memberships "
                            + "remain unchanged."
            );

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            preserveFormError(
                    details,
                    exception.getMessage(),
                    redirectAttributes
            );

        } catch (DataIntegrityViolationException exception) {

            preserveFormError(
                    details,
                    "Unable to update the membership plan.",
                    redirectAttributes
            );

        } catch (ResponseStatusException exception) {

            handleManagementError(exception, redirectAttributes);

            redirectAttributes.addFlashAttribute(
                    "planDetails", details);
        }

        return "redirect:" + getBaseUrl()
                + "/platform/edit/" + planId;
    }

    // ==========================================
    // ACTIVATE PLATFORM PLAN
    // ==========================================

    @PostMapping("/{planId}/activate")
    public String activatePlatformPlan(
            @PathVariable Long planId,
            RedirectAttributes redirectAttributes) {

        return changePlanStatus(
                planId, true, redirectAttributes);
    }

    // ==========================================
    // DEACTIVATE PLATFORM PLAN
    // ==========================================

    @PostMapping("/{planId}/deactivate")
    public String deactivatePlatformPlan(
            @PathVariable Long planId,
            RedirectAttributes redirectAttributes) {

        return changePlanStatus(
                planId, false, redirectAttributes);
    }

    // ==========================================
    // CHANGE PLAN STATUS
    // ==========================================

    private String changePlanStatus(
            Long planId,
            boolean active,
            RedirectAttributes redirectAttributes) {

        requireAdministrator();

        managementService.getPlatformPlan(planId);

        try {

            managementService.setPlatformPlanActive(
                    planId, active);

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

    // ==========================================
    // PLAN FORM ATTRIBUTES
    // ==========================================

    private void addPlanFormAttributes(
            Model model,
            PlanDetails details,
            boolean editMode,
            Long planId,
            boolean active) {

        addCommonAttributes(model);

        String formAction = editMode
                ? getBaseUrl() + "/platform/update/" + planId
                : getBaseUrl() + "/platform/create";

        model.addAttribute("membershipType", "PLATFORM");
        model.addAttribute("platformMembership", true);
        model.addAttribute("venueMembership", false);
        model.addAttribute("editMode", editMode);
        model.addAttribute("planId", planId);
        model.addAttribute("selectedVenueId", null);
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
        model.addAttribute("venueSelectionLocked", false);
    }

    // ==========================================
    // FORM ERROR HANDLING
    // ==========================================

    private void preserveFormError(
            PlanDetails details,
            String message,
            RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(
                "planDetails", details);

        addErrorMessage(message, redirectAttributes);
    }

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
