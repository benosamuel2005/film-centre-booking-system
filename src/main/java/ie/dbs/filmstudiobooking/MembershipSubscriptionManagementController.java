
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.service.MembershipManagementService;
import ie.dbs.filmstudiobooking.service.VenueManagementAccessService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Controller
@RequestMapping({
        "/admin/memberships/subscriptions",
        "/owner/memberships/subscriptions"
})
public class MembershipSubscriptionManagementController
        extends MembershipManagementSupport {

    public MembershipSubscriptionManagementController(
            MembershipManagementService managementService,
            VenueManagementAccessService accessService) {

        super(managementService, accessService);
    }

    // Subscription management list

    @GetMapping
    @Transactional(readOnly = true)
    public String subscriptions(
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(defaultValue = "ALL") String membershipType,
            @RequestParam(required = false) Long venueId,
            @RequestParam(required = false) Long planId,
            Model model) {

        addCommonAttributes(model);

        boolean administrator = accessService.isAdministrator();

        String selectedStatus = normaliseFilter(
                status,
                Set.of("ALL", "ACTIVE", "PENDING", "EXPIRED",
                        "CANCELLED", "SCHEDULED",
                        "REQUIRES_REVIEW", "UNKNOWN")
        );

        String selectedType = normaliseFilter(
                membershipType,
                Set.of("ALL", "PLATFORM", "VENUE")
        );

        if (!administrator && "PLATFORM".equals(selectedType)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Platform subscriptions are restricted to administrators."
            );
        }

        if (!administrator) {
            selectedType = "VENUE";
        }

        if (venueId != null) {

            managementService.getAccessibleVenue(venueId);

            if ("PLATFORM".equals(selectedType)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A platform membership cannot be filtered by venue."
                );
            }
        }

        List<Subscription> allSubscriptions;

        // Filter subscriptions by membership plan

        if (planId != null) {

            if ("PLATFORM".equals(selectedType)) {

                allSubscriptions = managementService
                        .getSubscriptionsByPlatformPlan(planId);

            } else if ("VENUE".equals(selectedType)) {

                VenueMembershipPlan plan =
                        managementService.getVenuePlan(planId);

                if (venueId != null && !Objects.equals(
                        venueId, plan.getVenue().getVenueId())) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "The plan does not belong to the selected venue."
                    );
                }

                allSubscriptions = managementService
                        .getSubscriptionsByVenuePlan(planId);

            } else {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Select a membership type when filtering by plan."
                );
            }

        } else if (venueId != null) {

            allSubscriptions = managementService
                    .getSubscriptionsByVenue(venueId);

        } else if ("PLATFORM".equals(selectedType)) {

            allSubscriptions = managementService
                    .getPlatformSubscriptions();

        } else if ("VENUE".equals(selectedType)) {

            allSubscriptions = managementService
                    .getVenueSubscriptions();

        } else {

            allSubscriptions = managementService
                    .getSubscriptions();
        }

        // Effective subscription statuses

        Map<Long, String> statusMap =
                buildSubscriptionStatusMap(allSubscriptions);

        List<Subscription> filteredSubscriptions =
                allSubscriptions.stream()
                        .filter(subscription ->
                                "ALL".equals(selectedStatus)
                                        || selectedStatus.equals(
                                        statusMap.get(
                                                subscription.getSubscriptionId()
                                        )
                                ))
                        .toList();

        // Subscription list model

        model.addAttribute("subscriptions", filteredSubscriptions);
        model.addAttribute("subscriptionStatusMap", statusMap);
        model.addAttribute("selectedStatus", selectedStatus);
        model.addAttribute("selectedMembershipType", selectedType);
        model.addAttribute("selectedVenueId", venueId);
        model.addAttribute("selectedPlanId", planId);

        model.addAttribute("totalSubscriptions",
                allSubscriptions.size());

        model.addAttribute("filteredCount",
                filteredSubscriptions.size());

        model.addAttribute("activeCount",
                countStatus(statusMap, "ACTIVE"));

        model.addAttribute("pendingCount",
                countStatus(statusMap, "PENDING"));

        model.addAttribute("expiredCount",
                countStatus(statusMap, "EXPIRED"));

        model.addAttribute("cancelledCount",
                countStatus(statusMap, "CANCELLED"));

        model.addAttribute("reviewCount",
                countStatus(statusMap, "REQUIRES_REVIEW"));

        model.addAttribute("platformPlans",
                administrator
                        ? managementService.getPlatformPlans()
                        : List.of());

        model.addAttribute("venuePlans",
                venueId == null
                        ? managementService.getVenuePlans()
                        : managementService.getVenuePlansByVenue(venueId));

        return "membership-management-subscriptions";
    }

    // Individual subscription details

    @GetMapping("/{subscriptionId}")
    @Transactional(readOnly = true)
    public String subscriptionDetails(
            @PathVariable Long subscriptionId,
            Model model) {

        Subscription subscription =
                managementService.getSubscription(subscriptionId);

        addCommonAttributes(model);

        String effectiveStatus =
                managementService.getSubscriptionStatus(subscriptionId);

        List<Invoice> invoices =
                managementService.getSubscriptionInvoices(subscriptionId);

        List<Payment> payments =
                managementService.getSubscriptionPayments(subscriptionId);

        List<CancellationRequest> cancellations =
                managementService.getSubscriptionCancellations(subscriptionId);

        List<RefundRequest> refunds =
                managementService.getSubscriptionRefunds(subscriptionId);

        Invoice invoice = invoices.size() == 1
                ? invoices.getFirst()
                : null;

        String paymentStatus = invoice != null
                ? invoice.getPaymentStatus()
                : invoices.isEmpty()
                ? "NOT_CREATED"
                : "REQUIRES_REVIEW";

        boolean hasPendingRefund = refunds.stream()
                .anyMatch(refund ->
                        "PENDING".equals(refund.getRefundStatus()));

        // Customer and membership information

        model.addAttribute("subscription", subscription);
        model.addAttribute("subscriptionId", subscriptionId);
        model.addAttribute("customer", subscription.getCustomer());

        model.addAttribute("membershipName",
                subscription.getMembershipName());

        model.addAttribute("membershipType",
                subscription.getMembershipType());

        model.addAttribute("platformMembership",
                subscription.isPlatformMembership());

        model.addAttribute("venueMembership",
                subscription.isVenueMembership());

        model.addAttribute("venue",
                subscription.getMembershipVenue());

        model.addAttribute("billingCycle",
                subscription.getBillingCycle());

        model.addAttribute("membershipPrice",
                subscription.getSubscriptionPrice());

        model.addAttribute("purchasedBenefits",
                subscription.getPurchasedBenefits());

        // Purchased membership discounts

        model.addAttribute("cinemaDiscountPercentage",
                subscription.getCinemaDiscountPercentage());

        model.addAttribute("studioDiscountPercentage",
                subscription.getStudioDiscountPercentage());

        model.addAttribute("equipmentDiscountPercentage",
                subscription.getEquipmentDiscountPercentage());

        // Membership dates and statuses

        model.addAttribute("startDate", subscription.getStartDate());
        model.addAttribute("endDate", subscription.getEndDate());
        model.addAttribute("activatedAt", subscription.getActivatedAt());
        model.addAttribute("cancelledAt", subscription.getCancelledAt());
        model.addAttribute("effectiveStatus", effectiveStatus);

        model.addAttribute("isActive",
                "ACTIVE".equals(effectiveStatus));

        model.addAttribute("isPending",
                "PENDING".equals(effectiveStatus));

        model.addAttribute("isExpired",
                "EXPIRED".equals(effectiveStatus));

        model.addAttribute("isCancelled",
                "CANCELLED".equals(effectiveStatus));

        // Financial and cancellation records

        model.addAttribute("invoices", invoices);
        model.addAttribute("invoice", invoice);
        model.addAttribute("hasInvoice", invoice != null);
        model.addAttribute("paymentStatus", paymentStatus);
        model.addAttribute("payments", payments);
        model.addAttribute("cancellations", cancellations);
        model.addAttribute("refunds", refunds);

        model.addAttribute("hasCancellation",
                !cancellations.isEmpty());

        model.addAttribute("hasRefund",
                !refunds.isEmpty());

        model.addAttribute("hasPendingRefund", hasPendingRefund);

        model.addAttribute("financialTotalsReconciled", false);
        model.addAttribute("recordPaymentAvailable", false);
        model.addAttribute("managementCancellationAvailable", false);

        return "membership-management-details";
    }

    // Subscription status map

    private Map<Long, String> buildSubscriptionStatusMap(
            List<Subscription> subscriptions) {

        Map<Long, String> statusMap = new LinkedHashMap<>();

        for (Subscription subscription : subscriptions) {

            Long subscriptionId = subscription.getSubscriptionId();

            statusMap.put(
                    subscriptionId,
                    managementService.getSubscriptionStatus(subscriptionId)
            );
        }

        return statusMap;
    }

    // Count subscriptions by status

    private long countStatus(
            Map<Long, String> statusMap,
            String status) {

        return statusMap.values()
                .stream()
                .filter(status::equals)
                .count();
    }

    // Validate and normalise filters

    private String normaliseFilter(
            String value,
            Set<String> validValues) {

        if (value == null || value.isBlank()) {
            return "ALL";
        }

        String normalisedValue =
                value.trim().toUpperCase(Locale.ROOT);

        return validValues.contains(normalisedValue)
                ? normalisedValue
                : "ALL";
    }
}
