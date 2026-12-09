
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.service.MembershipManagementService;
import ie.dbs.filmstudiobooking.service.VenueManagementAccessService;
import ie.dbs.filmstudiobooking.service.MembershipRefundService;
import ie.dbs.filmstudiobooking.service.MembershipRefundService.RefundReviewPreview;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@Controller
@RequestMapping({
        "/admin/memberships/refunds",
        "/owner/memberships/refunds"
})
public class MembershipRefundManagementController
        extends MembershipManagementSupport {

    private final MembershipRefundService refundService;

    public MembershipRefundManagementController(
            MembershipManagementService managementService,
            VenueManagementAccessService accessService,
            MembershipRefundService refundService) {

        super(managementService, accessService);
        this.refundService = refundService;
    }

    // ==========================================
    // REFUND MANAGEMENT LIST
    // ==========================================

    @GetMapping
    @Transactional(readOnly = true)
    public String refundManagement(
            @RequestParam(defaultValue = "ALL") String status,
            @RequestParam(required = false) Long venueId,
            Model model) {

        addCommonAttributes(model);

        if (venueId != null) {
            managementService.getAccessibleVenue(venueId);
        }

        String selectedStatus = normaliseRefundStatus(status);

        List<RefundRequest> allRefunds =
                managementService.getMembershipRefunds()
                        .stream()
                        .filter(RefundRequest::isMembershipRefund)
                        .filter(refund -> matchesVenue(
                                refund.getCancellationRequest()
                                        .getSubscription(),
                                venueId))
                        .toList();

        List<RefundRequest> filteredRefunds =
                allRefunds.stream()
                        .filter(refund ->
                                "ALL".equals(selectedStatus)
                                        || selectedStatus.equals(
                                        refund.getRefundStatus()))
                        .toList();

        model.addAttribute("refunds", filteredRefunds);
        model.addAttribute("selectedStatus", selectedStatus);
        model.addAttribute("selectedVenueId", venueId);

        model.addAttribute("totalRefundRequests",
                allRefunds.size());

        model.addAttribute("filteredCount",
                filteredRefunds.size());

        model.addAttribute("pendingCount",
                countRefunds(allRefunds, "PENDING"));

        model.addAttribute("completedCount",
                countRefunds(allRefunds, "COMPLETED"));

        model.addAttribute("rejectedCount",
                countRefunds(allRefunds, "REJECTED"));

        model.addAttribute("refundApprovalAvailable", false);
        model.addAttribute("refundRejectionAvailable", false);
        model.addAttribute("refundProcessingAvailable", false);

        return "membership-management-refunds";
    }

    // ==========================================
    // INDIVIDUAL REFUND DETAILS
    // ==========================================

    @GetMapping("/{refundId}")
    @Transactional(readOnly = true)
    public String refundDetails(
            @PathVariable Long refundId,
            Model model) {

        if (refundId == null || refundId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid refund ID is required.");
        }

        RefundRequest refund =
                managementService.getRefundRequest(refundId);

        if (!refund.isMembershipRefund()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Membership refund was not found.");
        }

        CancellationRequest cancellation =
                refund.getCancellationRequest();

        Subscription subscription =
                managementService.getSubscription(
                        cancellation.getSubscription()
                                .getSubscriptionId());

        boolean administrator =
                accessService.isAdministrator();

        // Verify venue owner access

        if (!administrator) {

            if (!subscription.isVenueMembership()
                    || subscription.getMembershipVenue() == null) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot access this membership refund.");
            }

            accessService.verifyVenueAccess(
                    subscription.getMembershipVenue().getVenueId());
        }

        // Validate financial relationships

        Payment payment = refund.getPayment();

        Invoice invoice = payment != null
                ? payment.getInvoice()
                : null;

        boolean financialRelationshipValid =
                invoice != null
                        && invoice.isMembershipSubscriptionInvoice()
                        && invoice.getSubscription() != null
                        && Objects.equals(
                        invoice.getSubscription().getSubscriptionId(),
                        subscription.getSubscriptionId());

        if (!financialRelationshipValid) {
            payment = null;
            invoice = null;
        }

        addCommonAttributes(model);

        // Administrative refund review

        RefundReviewPreview reviewPreview = null;

        boolean paymentVerified = false;
        boolean benefitUsageVerified = false;

        String reviewMessage;

        if (!financialRelationshipValid) {

            reviewMessage =
                    "Refund financial records require "
                            + "administrative investigation.";

        } else if (administrator) {

            try {

                reviewPreview =
                        refundService.getRefundReviewPreview(refundId);

                paymentVerified =
                        reviewPreview.paymentVerified();

                benefitUsageVerified =
                        reviewPreview.benefitUsageVerified();

                reviewMessage = reviewPreview.message();

            } catch (IllegalStateException exception) {

                reviewMessage =
                        "Refund records require "
                                + "administrative investigation.";
            }

        } else {

            reviewMessage =
                    "Refund processing is restricted "
                            + "to platform administrators.";
        }

        // Customer and membership information

        model.addAttribute("refund", refund);
        model.addAttribute("refundId", refundId);
        model.addAttribute("cancellation", cancellation);
        model.addAttribute("subscription", subscription);

        model.addAttribute("subscriptionId",
                subscription.getSubscriptionId());

        model.addAttribute("customer",
                subscription.getCustomer());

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

        // Invoice and payment information

        model.addAttribute("invoice", invoice);
        model.addAttribute("payment", payment);
        model.addAttribute("hasInvoice", invoice != null);
        model.addAttribute("hasPayment", payment != null);

        model.addAttribute("financialRelationshipValid",
                financialRelationshipValid);

        model.addAttribute("paymentVerified",
                paymentVerified);

        model.addAttribute("paymentVerificationPerformed",
                administrator && reviewPreview != null);

        model.addAttribute("invoiceStatus",
                invoice != null
                        ? invoice.getPaymentStatus()
                        : "REQUIRES_REVIEW");

        model.addAttribute("paymentStatus",
                payment != null
                        ? payment.getPaymentStatus()
                        : "REQUIRES_REVIEW");

        // Refund information

        model.addAttribute("refundStatus",
                refund.getRefundStatus());

        model.addAttribute("refundAmount",
                refund.getRefundAmount());

        model.addAttribute("refundReason",
                refund.getReason());

        model.addAttribute("requestDate",
                refund.getRequestDate());

        model.addAttribute("processedDate",
                refund.getProcessedDate());

        model.addAttribute("isPendingRefund",
                refund.isPending());

        model.addAttribute("isCompletedRefund",
                refund.isCompleted());

        model.addAttribute("isRejectedRefund",
                refund.isRejected());

        // Administrative review information

        model.addAttribute("reviewPreview", reviewPreview);
        model.addAttribute("reviewMessage", reviewMessage);

        model.addAttribute("reviewNotes",
                refund.getReviewNotes());

        model.addAttribute("reviewedDate",
                refund.getReviewedDate());

        model.addAttribute("reviewedById",
                administrator && refund.getReviewedBy() != null
                        ? refund.getReviewedBy().getCustomerId()
                        : null);

        model.addAttribute("hasAdministrativeReview",
                refund.hasAdministrativeReview());

        model.addAttribute("benefitUsageVerified",
                benefitUsageVerified);

        model.addAttribute("reviewNotesMaxLength", 1000);

        // Refund processing remains disabled

        model.addAttribute("refundApprovalAvailable", false);
        model.addAttribute("refundRejectionAvailable", false);
        model.addAttribute("refundProcessingAvailable", false);
        model.addAttribute("financialTotalsReconciled", false);
        model.addAttribute("simulatedPayment", true);

        return "membership-management-refund-details";
    }

    // ==========================================
    // VENUE FILTER
    // ==========================================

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
                venueId);
    }

    // ==========================================
    // REFUND STATUS COUNTER
    // ==========================================

    private long countRefunds(
            List<RefundRequest> refunds,
            String status) {

        return refunds.stream()
                .filter(refund ->
                        status.equals(refund.getRefundStatus()))
                .count();
    }

    // ==========================================
    // NORMALISE REFUND STATUS
    // ==========================================

    private String normaliseRefundStatus(String status) {

        if (status == null || status.isBlank()) {
            return "ALL";
        }

        String normalisedStatus =
                status.trim().toUpperCase(Locale.ROOT);

        return Set.of(
                "ALL",
                "PENDING",
                "COMPLETED",
                "REJECTED"
        ).contains(normalisedStatus)
                ? normalisedStatus
                : "ALL";
    }
}
