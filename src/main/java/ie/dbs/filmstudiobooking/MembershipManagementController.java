
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.service.MembershipManagementService;
import ie.dbs.filmstudiobooking.service.MembershipManagementService.MembershipSummary;
import ie.dbs.filmstudiobooking.service.VenueManagementAccessService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Controller
@RequestMapping({
        "/admin/memberships",
        "/owner/memberships"
})
public class MembershipManagementController
        extends MembershipManagementSupport {

    public MembershipManagementController(
            MembershipManagementService managementService,
            VenueManagementAccessService accessService) {

        super(managementService, accessService);
    }

    // Management dashboard

    @GetMapping
    @Transactional(readOnly = true)
    public String managementDashboard(Model model) {

        addCommonAttributes(model);

        boolean administrator = accessService.isAdministrator();

        List<PlatformMembershipPlan> platformPlans =
                administrator
                        ? managementService.getPlatformPlans()
                        : List.of();

        List<VenueMembershipPlan> venuePlans =
                managementService.getVenuePlans();

        MembershipSummary summary =
                managementService.getDashboardSummary();

        // Platform membership statistics

        Map<Long, Long> platformSubscriberCounts =
                new LinkedHashMap<>();

        Map<Long, Long> platformActiveSubscriberCounts =
                new LinkedHashMap<>();

        for (PlatformMembershipPlan plan : platformPlans) {

            Long planId = plan.getPlanId();

            platformSubscriberCounts.put(
                    planId,
                    managementService
                            .getPlatformPlanSubscriberCount(planId));

            platformActiveSubscriberCounts.put(
                    planId,
                    managementService
                            .getActivePlatformPlanSubscriberCount(planId));
        }

        // Venue membership statistics

        Map<Long, Long> venueSubscriberCounts =
                new LinkedHashMap<>();

        Map<Long, Long> venueActiveSubscriberCounts =
                new LinkedHashMap<>();

        for (VenueMembershipPlan plan : venuePlans) {

            Long planId = plan.getVenuePlanId();

            venueSubscriberCounts.put(
                    planId,
                    managementService
                            .getVenuePlanSubscriberCount(planId));

            venueActiveSubscriberCounts.put(
                    planId,
                    managementService
                            .getActiveVenuePlanSubscriberCount(planId));
        }

        // Recent subscriptions and refunds

        List<Subscription> recentSubscriptions =
                managementService.getSubscriptions()
                        .stream()
                        .limit(10)
                        .toList();

        List<RefundRequest> pendingRefunds =
                managementService.getPendingRefunds();

        Map<Long, String> subscriptionStatusMap =
                buildSubscriptionStatusMap(recentSubscriptions);

        // Dashboard model attributes

        model.addAttribute("platformPlans", platformPlans);
        model.addAttribute("venuePlans", venuePlans);

        model.addAttribute("platformSubscriberCounts",
                platformSubscriberCounts);

        model.addAttribute("platformActiveSubscriberCounts",
                platformActiveSubscriberCounts);

        model.addAttribute("venueSubscriberCounts",
                venueSubscriberCounts);

        model.addAttribute("venueActiveSubscriberCounts",
                venueActiveSubscriberCounts);

        model.addAttribute("recentSubscriptions",
                recentSubscriptions);

        model.addAttribute("subscriptionStatusMap",
                subscriptionStatusMap);

        model.addAttribute("pendingRefunds", pendingRefunds);
        model.addAttribute("summary", summary);

        model.addAttribute("totalPlatformPlans",
                platformPlans.size());

        model.addAttribute("totalVenuePlans",
                venuePlans.size());

        addSummaryAttributes(summary, model);

        return "membership-management";
    }

    // Dashboard summary

    private void addSummaryAttributes(
            MembershipSummary summary,
            Model model) {

        model.addAttribute("totalPlans",
                summary.totalPlans());

        model.addAttribute("activePlans",
                summary.activePlans());

        model.addAttribute("inactivePlans",
                summary.inactivePlans());

        model.addAttribute("totalSubscriptions",
                summary.totalSubscriptions());

        model.addAttribute("activeSubscriptions",
                summary.activeSubscriptions());

        model.addAttribute("pendingSubscriptions",
                summary.pendingSubscriptions());

        model.addAttribute("expiredSubscriptions",
                summary.expiredSubscriptions());

        model.addAttribute("cancelledSubscriptions",
                summary.cancelledSubscriptions());

        model.addAttribute("subscriptionsRequiringReview",
                summary.subscriptionsRequiringReview());

        model.addAttribute("totalCancellations",
                summary.totalCancellations());

        model.addAttribute("pendingRefundRequests",
                summary.pendingRefundRequests());

        model.addAttribute("completedRefundRequests",
                summary.completedRefundRequests());

        model.addAttribute("rejectedRefundRequests",
                summary.rejectedRefundRequests());

        model.addAttribute("paidInvoiceAmount",
                summary.paidInvoiceAmount());

        model.addAttribute("completedPaymentAmount",
                summary.completedPaymentAmount());

        model.addAttribute("completedRefundAmount",
                summary.completedRefundAmount());

        model.addAttribute("pendingRefundAmount",
                summary.pendingRefundAmount());

        model.addAttribute("financialTotalsReconciled", false);
    }

    // Subscription status helper

    private Map<Long, String> buildSubscriptionStatusMap(
            List<Subscription> subscriptions) {

        Map<Long, String> statusMap = new LinkedHashMap<>();

        for (Subscription subscription : subscriptions) {

            Long subscriptionId =
                    subscription.getSubscriptionId();

            statusMap.put(
                    subscriptionId,
                    managementService
                            .getSubscriptionStatus(subscriptionId));
        }

        return statusMap;
    }
}
