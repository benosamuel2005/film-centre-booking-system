package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Booking;
import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.model.RoomRental;
import ie.dbs.filmstudiobooking.model.EquipmentRental;
import ie.dbs.filmstudiobooking.model.Subscription;

import ie.dbs.filmstudiobooking.repository.BookingRepository;
import ie.dbs.filmstudiobooking.repository.RoomRentalRepository;
import ie.dbs.filmstudiobooking.repository.EquipmentRentalRepository;

import ie.dbs.filmstudiobooking.service.CustomerAccountService;
import ie.dbs.filmstudiobooking.service.MembershipService;
import ie.dbs.filmstudiobooking.service.MembershipPaymentService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;

@Controller
public class CustomerAccountController {

    private final CustomerAccountService customerAccountService;
    private final BookingRepository bookingRepository;
    private final RoomRentalRepository roomRentalRepository;
    private final EquipmentRentalRepository equipmentRentalRepository;
    private final MembershipService membershipService;
    private final MembershipPaymentService membershipPaymentService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public CustomerAccountController(
            CustomerAccountService customerAccountService,
            BookingRepository bookingRepository,
            RoomRentalRepository roomRentalRepository,
            EquipmentRentalRepository equipmentRentalRepository,
            MembershipService membershipService,
            MembershipPaymentService membershipPaymentService) {

        this.customerAccountService = customerAccountService;
        this.bookingRepository = bookingRepository;
        this.roomRentalRepository = roomRentalRepository;
        this.equipmentRentalRepository = equipmentRentalRepository;
        this.membershipService = membershipService;
        this.membershipPaymentService = membershipPaymentService;
    }

    // ==========================================
    // CUSTOMER DASHBOARD
    // ==========================================

    @GetMapping({"/account", "/account/dashboard"})
    @Transactional(readOnly = true)
    public String showDashboard(
            Principal principal,
            Model model) {

        Customer customer = customerAccountService
                .findCustomerByEmail(principal.getName());

        LocalDateTime now = LocalDateTime.now();

        // ==========================================
        // CINEMA BOOKINGS
        // ==========================================

        List<Booking> bookings = bookingRepository
                .findByCustomer_CustomerId(
                        customer.getCustomerId());

        // Upcoming confirmed screenings

        List<Booking> upcomingBookings = bookings.stream()

                .filter(booking ->
                        "CONFIRMED".equals(
                                booking.getBookingStatus()))

                .filter(booking ->
                        booking.getEventSession()
                                .getStartTime().isAfter(now))

                .sorted(Comparator.comparing(booking ->
                        booking.getEventSession()
                                .getStartTime()))

                .toList();

        // Previous confirmed bookings

        long completedBookings = bookings.stream()

                .filter(booking ->
                        "CONFIRMED".equals(
                                booking.getBookingStatus()))

                .filter(booking ->
                        !booking.getEventSession()
                                .getEndTime().isAfter(now))

                .count();

        // Cancelled bookings

        long cancelledBookings = bookings.stream()

                .filter(booking ->
                        "CANCELLED".equals(
                                booking.getBookingStatus()))

                .count();

        // Pending bookings

        long pendingBookings = bookings.stream()

                .filter(booking ->
                        "PENDING".equals(
                                booking.getBookingStatus()))

                .count();

        // Expired bookings

        long expiredBookings = bookings.stream()

                .filter(booking ->
                        "EXPIRED".equals(
                                booking.getBookingStatus()))

                .count();

        // Recent bookings

        List<Booking> recentBookings = bookings.stream()

                .sorted(Comparator.comparing(
                        Booking::getBookingDate).reversed())

                .limit(5)

                .toList();

        // ==========================================
        // STUDIO RENTALS
        // ==========================================

        List<RoomRental> studioRentals = roomRentalRepository
                .findByCustomer_CustomerId(
                        customer.getCustomerId());

        // Upcoming confirmed studio rentals

        List<RoomRental> upcomingStudioRentals =
                studioRentals.stream()

                        .filter(rental ->
                                "CONFIRMED".equals(
                                        rental.getStatus()))

                        .filter(rental ->
                                rental.getStartTime() != null
                                        && rental.getStartTime()
                                        .isAfter(now))

                        .sorted(Comparator.comparing(
                                RoomRental::getStartTime))

                        .toList();

        // Currently active studio rentals

        List<RoomRental> activeStudioRentals =
                studioRentals.stream()

                        .filter(rental ->
                                "CONFIRMED".equals(
                                        rental.getStatus()))

                        .filter(rental ->
                                rental.getStartTime() != null
                                        && rental.getEndTime() != null
                                        && !rental.getStartTime()
                                        .isAfter(now)
                                        && rental.getEndTime()
                                        .isAfter(now))

                        .sorted(Comparator.comparing(
                                RoomRental::getEndTime))

                        .toList();

        // Pending studio rentals

        long pendingStudioRentals = studioRentals.stream()

                .filter(rental ->
                        "PENDING".equals(
                                rental.getStatus()))

                .count();

        // Confirmed studio rentals

        long confirmedStudioRentals = studioRentals.stream()

                .filter(rental ->
                        "CONFIRMED".equals(
                                rental.getStatus()))

                .count();

        // Completed studio rentals

        long completedStudioRentals = studioRentals.stream()

                .filter(rental ->
                        "COMPLETED".equals(
                                rental.getStatus()))

                .count();

        // Cancelled studio rentals

        long cancelledStudioRentals = studioRentals.stream()

                .filter(rental ->
                        "CANCELLED".equals(
                                rental.getStatus()))

                .count();

        // Expired studio rentals

        long expiredStudioRentals = studioRentals.stream()

                .filter(rental ->
                        "EXPIRED".equals(
                                rental.getStatus()))

                .count();

        // Recent studio rentals

        List<RoomRental> recentStudioRentals =
                studioRentals.stream()

                        .sorted(Comparator.comparing(
                                RoomRental::getCreatedAt,
                                Comparator.nullsLast(
                                        Comparator.reverseOrder())))

                        .limit(5)

                        .toList();

        // ==========================================
        // EQUIPMENT RENTALS
        // ==========================================

        List<EquipmentRental> equipmentRentals =
                equipmentRentalRepository
                        .findByCustomer_CustomerId(
                                customer.getCustomerId());

        // Calculate effective equipment rental statuses

        Map<Long, String> equipmentRentalStatusMap =
                new HashMap<>();

        for (EquipmentRental rental : equipmentRentals) {

            equipmentRentalStatusMap.put(
                    rental.getEquipmentRentalId(),
                    getEquipmentDisplayStatus(rental, now));
        }

        // ==========================================
        // UPCOMING EQUIPMENT RENTALS
        // ==========================================

        List<EquipmentRental> upcomingEquipmentRentals =
                equipmentRentals.stream()

                        .filter(rental ->
                                "CONFIRMED".equals(
                                        equipmentRentalStatusMap.get(
                                                rental.getEquipmentRentalId())))

                        .filter(rental ->
                                rental.getStartTime() != null
                                        && rental.getStartTime()
                                        .isAfter(now))

                        .sorted(Comparator.comparing(
                                EquipmentRental::getStartTime))

                        .toList();

        // ==========================================
        // EQUIPMENT AWAITING COLLECTION
        // ==========================================

        List<EquipmentRental> awaitingCollectionRentals =
                equipmentRentals.stream()

                        .filter(rental ->
                                "CONFIRMED".equals(
                                        rental.getRentalStatus()))

                        .filter(rental ->
                                rental.getCollectionDate() == null
                                        && rental.getReturnDate() == null)

                        .filter(rental ->
                                rental.getStartTime() != null
                                        && rental.getEndTime() != null
                                        && !rental.getStartTime()
                                        .isAfter(now)
                                        && rental.getEndTime()
                                        .isAfter(now))

                        .sorted(Comparator.comparing(
                                EquipmentRental::getEndTime))

                        .toList();

        // ==========================================
        // MISSED COLLECTION WINDOW
        // ==========================================

        List<EquipmentRental> missedCollectionRentals =
                equipmentRentals.stream()

                        .filter(rental ->
                                "CONFIRMED".equals(
                                        rental.getRentalStatus()))

                        .filter(rental ->
                                rental.getCollectionDate() == null
                                        && rental.getReturnDate() == null)

                        .filter(rental ->
                                rental.getEndTime() != null
                                        && !rental.getEndTime()
                                        .isAfter(now))

                        .sorted(Comparator.comparing(
                                EquipmentRental::getEndTime))

                        .toList();

        // ==========================================
        // COLLECTED EQUIPMENT RENTALS
        // ==========================================

        List<EquipmentRental> activeEquipmentRentals =
                equipmentRentals.stream()

                        .filter(rental ->
                                "COLLECTED".equals(
                                        rental.getRentalStatus()))

                        .filter(rental ->
                                rental.getCollectionDate() != null
                                        && rental.getReturnDate() == null)

                        .sorted(Comparator.comparing(
                                EquipmentRental::getEndTime,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder())))

                        .toList();

        // ==========================================
        // OVERDUE EQUIPMENT RENTALS
        // ==========================================

        List<EquipmentRental> overdueEquipmentRentals =
                equipmentRentals.stream()

                        .filter(rental ->
                                "OVERDUE".equals(
                                        equipmentRentalStatusMap.get(
                                                rental.getEquipmentRentalId())))

                        .sorted(Comparator.comparing(
                                EquipmentRental::getEndTime,
                                Comparator.nullsLast(
                                        Comparator.naturalOrder())))

                        .toList();

        // ==========================================
        // EQUIPMENT RENTAL STATISTICS
        // ==========================================

        long pendingEquipmentRentals =
                countEquipmentStatus(
                        equipmentRentals,
                        equipmentRentalStatusMap,
                        "PENDING");

        long confirmedEquipmentRentals =
                countEquipmentStatus(
                        equipmentRentals,
                        equipmentRentalStatusMap,
                        "CONFIRMED");

        long collectedEquipmentRentals =
                equipmentRentals.stream()

                        .filter(rental ->
                                "COLLECTED".equals(
                                        rental.getRentalStatus()))

                        .count();

        long completedEquipmentRentals =
                countEquipmentStatus(
                        equipmentRentals,
                        equipmentRentalStatusMap,
                        "COMPLETED");

        long cancelledEquipmentRentals =
                countEquipmentStatus(
                        equipmentRentals,
                        equipmentRentalStatusMap,
                        "CANCELLED");

        long expiredEquipmentRentals =
                countEquipmentStatus(
                        equipmentRentals,
                        equipmentRentalStatusMap,
                        "EXPIRED");

        long overdueEquipmentRentalCount =
                overdueEquipmentRentals.size();

        // ==========================================
        // RECENT EQUIPMENT RENTALS
        // ==========================================

        List<EquipmentRental> recentEquipmentRentals =
                equipmentRentals.stream()

                        .sorted(Comparator.comparing(
                                EquipmentRental::getCreatedAt,
                                Comparator.nullsLast(
                                        Comparator.reverseOrder())))

                        .limit(5)

                        .toList();

        // ==========================================
        // COMBINED CUSTOMER STATISTICS
        // ==========================================

        long totalReservations =
                (long) bookings.size()
                        + studioRentals.size()
                        + equipmentRentals.size();

        long totalUpcomingReservations =
                (long) upcomingBookings.size()
                        + upcomingStudioRentals.size()
                        + upcomingEquipmentRentals.size();

        long totalPendingReservations =
                pendingBookings
                        + pendingStudioRentals
                        + pendingEquipmentRentals;

        long totalCompletedReservations =
                completedBookings
                        + completedStudioRentals
                        + completedEquipmentRentals;

        long totalCancelledReservations =
                cancelledBookings
                        + cancelledStudioRentals
                        + cancelledEquipmentRentals;

        long totalExpiredReservations =
                expiredBookings
                        + expiredStudioRentals
                        + expiredEquipmentRentals;

        long totalActiveRentals =
                (long) activeStudioRentals.size()
                        + activeEquipmentRentals.size();

        // ==========================================
        // CUSTOMER MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute("customer", customer);

        model.addAttribute("currentTime", now);

        // ==========================================
        // CINEMA BOOKING MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "totalBookings", bookings.size());

        model.addAttribute(
                "upcomingCount", upcomingBookings.size());

        model.addAttribute(
                "completedCount", completedBookings);

        model.addAttribute(
                "cancelledCount", cancelledBookings);

        model.addAttribute(
                "pendingCount", pendingBookings);

        model.addAttribute(
                "expiredCount", expiredBookings);

        model.addAttribute(
                "upcomingBookings", upcomingBookings);

        model.addAttribute(
                "recentBookings", recentBookings);

        // ==========================================
        // STUDIO RENTAL MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "totalStudioRentals",
                studioRentals.size());

        model.addAttribute(
                "upcomingStudioRentalCount",
                upcomingStudioRentals.size());

        model.addAttribute(
                "activeStudioRentalCount",
                activeStudioRentals.size());

        model.addAttribute(
                "pendingStudioRentalCount",
                pendingStudioRentals);

        model.addAttribute(
                "confirmedStudioRentalCount",
                confirmedStudioRentals);

        model.addAttribute(
                "completedStudioRentalCount",
                completedStudioRentals);

        model.addAttribute(
                "cancelledStudioRentalCount",
                cancelledStudioRentals);

        model.addAttribute(
                "expiredStudioRentalCount",
                expiredStudioRentals);

        model.addAttribute(
                "upcomingStudioRentals",
                upcomingStudioRentals);

        model.addAttribute(
                "activeStudioRentals",
                activeStudioRentals);

        model.addAttribute(
                "recentStudioRentals",
                recentStudioRentals);

        // ==========================================
        // EQUIPMENT RENTAL MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "totalEquipmentRentals",
                equipmentRentals.size());

        model.addAttribute(
                "upcomingEquipmentRentalCount",
                upcomingEquipmentRentals.size());

        model.addAttribute(
                "pendingEquipmentRentalCount",
                pendingEquipmentRentals);

        model.addAttribute(
                "confirmedEquipmentRentalCount",
                confirmedEquipmentRentals);

        model.addAttribute(
                "collectedEquipmentRentalCount",
                collectedEquipmentRentals);

        model.addAttribute(
                "activeEquipmentRentalCount",
                activeEquipmentRentals.size());

        model.addAttribute(
                "completedEquipmentRentalCount",
                completedEquipmentRentals);

        model.addAttribute(
                "cancelledEquipmentRentalCount",
                cancelledEquipmentRentals);

        model.addAttribute(
                "expiredEquipmentRentalCount",
                expiredEquipmentRentals);

        model.addAttribute(
                "overdueEquipmentRentalCount",
                overdueEquipmentRentalCount);

        model.addAttribute(
                "awaitingCollectionCount",
                awaitingCollectionRentals.size());

        model.addAttribute(
                "missedCollectionCount",
                missedCollectionRentals.size());

        model.addAttribute(
                "upcomingEquipmentRentals",
                upcomingEquipmentRentals);

        model.addAttribute(
                "activeEquipmentRentals",
                activeEquipmentRentals);

        model.addAttribute(
                "overdueEquipmentRentals",
                overdueEquipmentRentals);

        model.addAttribute(
                "awaitingCollectionRentals",
                awaitingCollectionRentals);

        model.addAttribute(
                "missedCollectionRentals",
                missedCollectionRentals);

        model.addAttribute(
                "recentEquipmentRentals",
                recentEquipmentRentals);

        model.addAttribute(
                "equipmentRentalStatusMap",
                equipmentRentalStatusMap);

        // ==========================================
        // COMBINED MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "totalReservations",
                totalReservations);

        model.addAttribute(
                "totalUpcomingReservations",
                totalUpcomingReservations);

        model.addAttribute(
                "totalPendingReservations",
                totalPendingReservations);

        model.addAttribute(
                "totalCompletedReservations",
                totalCompletedReservations);

        model.addAttribute(
                "totalCancelledReservations",
                totalCancelledReservations);

        model.addAttribute(
                "totalExpiredReservations",
                totalExpiredReservations);

        model.addAttribute(
                "totalActiveRentals",
                totalActiveRentals);

        // ==========================================
        // MEMBERSHIP DASHBOARD INTEGRATION
        // ==========================================

        addMembershipDashboardAttributes(
                customer,
                model,
                now.toLocalDate());

        return "customer-dashboard";
    }

    // ==========================================
    // CUSTOMER MEMBERSHIP DASHBOARD HELPER
    // ==========================================

    private void addMembershipDashboardAttributes(
            Customer customer,
            Model model,
            LocalDate today) {

        Long customerId = customer.getCustomerId();

        // Retrieve customer membership history

        List<Subscription> subscriptions =
                membershipService.getCustomerSubscriptions(
                        customerId);

        // Calculate effective membership statuses.
        // Active memberships must have verified payments.

        Map<Long, String> membershipStatusMap =
                new HashMap<>();

        for (Subscription subscription : subscriptions) {

            String effectiveStatus =
                    subscription.getEffectiveStatus();

            if ("ACTIVE".equals(effectiveStatus)
                    && !membershipPaymentService
                    .isVerifiedActiveMembership(subscription)) {

                effectiveStatus = "REQUIRES_REVIEW";
            }

            if (effectiveStatus == null) {
                effectiveStatus = "REQUIRES_REVIEW";
            }

            membershipStatusMap.put(
                    subscription.getSubscriptionId(),
                    effectiveStatus);
        }

        // ==========================================
        // VERIFIED ACTIVE MEMBERSHIPS
        // ==========================================

        List<Subscription> activeSubscriptions =
                subscriptions.stream()

                        .filter(subscription ->
                                "ACTIVE".equals(
                                        membershipStatusMap.get(
                                                subscription
                                                        .getSubscriptionId())))

                        .toList();

        // ==========================================
        // PENDING MEMBERSHIPS
        // ==========================================

        List<Subscription> pendingSubscriptions =
                subscriptions.stream()

                        .filter(subscription ->
                                "PENDING".equals(
                                        membershipStatusMap.get(
                                                subscription
                                                        .getSubscriptionId())))

                        .toList();

        // ==========================================
        // EXPIRED MEMBERSHIPS
        // ==========================================

        List<Subscription> expiredSubscriptions =
                subscriptions.stream()

                        .filter(subscription ->
                                "EXPIRED".equals(
                                        membershipStatusMap.get(
                                                subscription
                                                        .getSubscriptionId())))

                        .toList();

        // ==========================================
        // CANCELLED MEMBERSHIPS
        // ==========================================

        List<Subscription> cancelledSubscriptions =
                subscriptions.stream()

                        .filter(subscription ->
                                "CANCELLED".equals(
                                        membershipStatusMap.get(
                                                subscription
                                                        .getSubscriptionId())))

                        .toList();

        // ==========================================
        // MEMBERSHIPS REQUIRING REVIEW
        // ==========================================

        List<Subscription> reviewSubscriptions =
                subscriptions.stream()

                        .filter(subscription ->
                                !List.of(
                                        "ACTIVE",
                                        "PENDING",
                                        "EXPIRED",
                                        "CANCELLED"
                                ).contains(
                                        membershipStatusMap.get(
                                                subscription
                                                        .getSubscriptionId())))

                        .toList();

        // ==========================================
        // MEMBERSHIPS EXPIRING WITHIN SEVEN DAYS
        // ==========================================

        LocalDate reminderDate = today.plusDays(7);

        List<Subscription> expiringSoonSubscriptions =
                activeSubscriptions.stream()

                        .filter(subscription ->
                                subscription.getEndDate() != null)

                        .filter(subscription ->
                                !subscription.getEndDate()
                                        .isBefore(today))

                        .filter(subscription ->
                                !subscription.getEndDate()
                                        .isAfter(reminderDate))

                        .sorted(Comparator.comparing(
                                Subscription::getEndDate))

                        .toList();

        // ==========================================
        // ACTIVE PLATFORM MEMBERSHIPS
        // ==========================================

        List<Subscription> activePlatformSubscriptions =
                activeSubscriptions.stream()

                        .filter(Subscription::isPlatformMembership)

                        .toList();

        // ==========================================
        // ACTIVE VENUE MEMBERSHIPS
        // ==========================================

        List<Subscription> activeVenueSubscriptions =
                activeSubscriptions.stream()

                        .filter(Subscription::isVenueMembership)

                        .toList();

        // ==========================================
        // MEMBERSHIP STATISTICS
        // ==========================================

        model.addAttribute(
                "totalMemberships",
                subscriptions.size());

        model.addAttribute(
                "totalActiveMemberships",
                activeSubscriptions.size());

        model.addAttribute(
                "totalPendingMemberships",
                pendingSubscriptions.size());

        model.addAttribute(
                "totalExpiredMemberships",
                expiredSubscriptions.size());

        model.addAttribute(
                "totalCancelledMemberships",
                cancelledSubscriptions.size());

        model.addAttribute(
                "totalReviewMemberships",
                reviewSubscriptions.size());

        model.addAttribute(
                "totalExpiringSoonMemberships",
                expiringSoonSubscriptions.size());

        model.addAttribute(
                "activePlatformMemberships",
                (long) activePlatformSubscriptions.size());

        model.addAttribute(
                "activeVenueMemberships",
                (long) activeVenueSubscriptions.size());

        // ==========================================
        // MEMBERSHIP LIST MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "allSubscriptions",
                subscriptions);

        model.addAttribute(
                "activeSubscriptions",
                activeSubscriptions);

        model.addAttribute(
                "pendingSubscriptions",
                pendingSubscriptions);

        model.addAttribute(
                "expiredSubscriptions",
                expiredSubscriptions);

        model.addAttribute(
                "cancelledSubscriptions",
                cancelledSubscriptions);

        model.addAttribute(
                "reviewSubscriptions",
                reviewSubscriptions);

        model.addAttribute(
                "expiringSoonSubscriptions",
                expiringSoonSubscriptions);

        model.addAttribute(
                "activePlatformSubscriptions",
                activePlatformSubscriptions);

        model.addAttribute(
                "activeVenueSubscriptions",
                activeVenueSubscriptions);

        model.addAttribute(
                "membershipStatusMap",
                membershipStatusMap);

        model.addAttribute(
                "effectiveStatuses",
                membershipStatusMap);

        // ==========================================
        // MEMBERSHIP DISPLAY FLAGS
        // ==========================================

        model.addAttribute(
                "hasActiveMembership",
                !activeSubscriptions.isEmpty());

        model.addAttribute(
                "hasActivePlatformMembership",
                !activePlatformSubscriptions.isEmpty());

        model.addAttribute(
                "hasActiveVenueMembership",
                !activeVenueSubscriptions.isEmpty());

        model.addAttribute(
                "hasPendingMembership",
                !pendingSubscriptions.isEmpty());

        model.addAttribute(
                "hasExpiringMembership",
                !expiringSoonSubscriptions.isEmpty());

        model.addAttribute(
                "hasMembershipRequiringReview",
                !reviewSubscriptions.isEmpty());

        model.addAttribute(
                "currentDate",
                today);
    }

    // ==========================================
    // EQUIPMENT DISPLAY STATUS HELPER
    // ==========================================

    private String getEquipmentDisplayStatus(
            EquipmentRental rental,
            LocalDateTime now) {

        String status = rental.getRentalStatus();

        if (status == null) {
            return "UNKNOWN";
        }

        // Pending reservations that have expired

        if ("PENDING".equals(status)) {

            boolean expiryReached =
                    rental.getExpiryTime() != null
                            && !rental.getExpiryTime()
                            .isAfter(now);

            boolean startReached =
                    rental.getStartTime() != null
                            && !rental.getStartTime()
                            .isAfter(now);

            if (expiryReached || startReached) {

                return "EXPIRED";
            }
        }

        // Collected equipment not returned on time

        if ("COLLECTED".equals(status)

                && rental.getCollectionDate() != null

                && rental.getReturnDate() == null

                && rental.getEndTime() != null

                && now.isAfter(rental.getEndTime())) {

            return "OVERDUE";
        }

        return status;
    }

    // ==========================================
    // EQUIPMENT STATUS COUNT HELPER
    // ==========================================

    private long countEquipmentStatus(
            List<EquipmentRental> rentals,
            Map<Long, String> statusMap,
            String status) {

        return rentals.stream()

                .filter(rental ->
                        status.equals(
                                statusMap.get(
                                        rental.getEquipmentRentalId())))

                .count();
    }

    // ==========================================
    // CUSTOMER BOOKING HISTORY
    // ==========================================

    @GetMapping("/account/bookings")
    @Transactional(readOnly = true)
    public String showBookingHistory(

            @RequestParam(defaultValue = "ALL")
            String status,

            Principal principal,
            Model model) {

        Customer customer = customerAccountService
                .findCustomerByEmail(principal.getName());

        List<Booking> allBookings = bookingRepository
                .findByCustomer_CustomerId(
                        customer.getCustomerId());

        LocalDateTime now = LocalDateTime.now();

        String selectedStatus =
                status.trim().toUpperCase(Locale.ROOT);

        List<String> allowedStatuses = List.of(
                "ALL",
                "UPCOMING",
                "COMPLETED",
                "CONFIRMED",
                "PENDING",
                "CANCELLED",
                "EXPIRED"
        );

        if (!allowedStatuses.contains(selectedStatus)) {

            selectedStatus = "ALL";
        }

        final String filterStatus = selectedStatus;

        // Filter booking history

        List<Booking> filteredBookings = allBookings.stream()

                .filter(booking ->
                        matchesBookingFilter(
                                booking,
                                filterStatus,
                                now))

                .sorted(Comparator.comparing(
                        Booking::getBookingDate).reversed())

                .toList();

        // Calculate booking statistics

        long upcomingCount = allBookings.stream()

                .filter(booking ->
                        matchesBookingFilter(
                                booking, "UPCOMING", now))

                .count();

        long completedCount = allBookings.stream()

                .filter(booking ->
                        matchesBookingFilter(
                                booking, "COMPLETED", now))

                .count();

        long pendingCount = allBookings.stream()

                .filter(booking ->
                        matchesBookingFilter(
                                booking, "PENDING", now))

                .count();

        long cancelledCount = allBookings.stream()

                .filter(booking ->
                        matchesBookingFilter(
                                booking, "CANCELLED", now))

                .count();

        long expiredCount = allBookings.stream()

                .filter(booking ->
                        matchesBookingFilter(
                                booking, "EXPIRED", now))

                .count();

        // Send data to Thymeleaf

        model.addAttribute("customer", customer);

        model.addAttribute(
                "bookings", filteredBookings);

        model.addAttribute(
                "selectedStatus", selectedStatus);

        model.addAttribute(
                "totalBookings", allBookings.size());

        model.addAttribute(
                "filteredCount", filteredBookings.size());

        model.addAttribute(
                "upcomingCount", upcomingCount);

        model.addAttribute(
                "completedCount", completedCount);

        model.addAttribute(
                "pendingCount", pendingCount);

        model.addAttribute(
                "cancelledCount", cancelledCount);

        model.addAttribute(
                "expiredCount", expiredCount);

        return "customer-bookings";
    }

    // ==========================================
    // BOOKING FILTER HELPER METHOD
    // ==========================================

    private boolean matchesBookingFilter(
            Booking booking,
            String status,
            LocalDateTime now) {

        return switch (status) {

            case "ALL" -> true;

            case "UPCOMING" ->

                    "CONFIRMED".equals(
                            booking.getBookingStatus())

                            && booking.getEventSession()
                            .getStartTime().isAfter(now);

            case "COMPLETED" ->

                    "CONFIRMED".equals(
                            booking.getBookingStatus())

                            && !booking.getEventSession()
                            .getEndTime().isAfter(now);

            case "CONFIRMED" ->

                    "CONFIRMED".equals(
                            booking.getBookingStatus());

            case "PENDING" ->

                    "PENDING".equals(
                            booking.getBookingStatus());

            case "CANCELLED" ->

                    "CANCELLED".equals(
                            booking.getBookingStatus());

            case "EXPIRED" ->

                    "EXPIRED".equals(
                            booking.getBookingStatus());

            default -> false;
        };
    }

    // ==========================================
    // CUSTOMER PROFILE PAGE
    // ==========================================

    @GetMapping("/account/profile")
    @Transactional(readOnly = true)
    public String showProfile(
            Principal principal,
            Model model) {

        Customer customer = customerAccountService
                .findCustomerByEmail(principal.getName());

        model.addAttribute("customer", customer);

        return "customer-profile";
    }

    // ==========================================
    // UPDATE CUSTOMER PROFILE
    // ==========================================

    @PostMapping("/account/profile/update")
    public String updateProfile(

            @RequestParam String firstName,
            @RequestParam String lastName,

            @RequestParam(required = false)
            String phoneNumber,

            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {

            customerAccountService.updateProfile(
                    principal.getName(),
                    firstName,
                    lastName,
                    phoneNumber
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your profile has been updated successfully."
            );

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );
        }

        return "redirect:/account/profile";
    }

    // ==========================================
    // CHANGE CUSTOMER PASSWORD
    // ==========================================

    @PostMapping("/account/profile/password")
    public String changePassword(

            @RequestParam String currentPassword,
            @RequestParam String newPassword,
            @RequestParam String confirmPassword,

            Authentication authentication,

            HttpServletRequest request,
            HttpServletResponse response,

            RedirectAttributes redirectAttributes) {

        try {

            customerAccountService.changePassword(
                    authentication.getName(),
                    currentPassword,
                    newPassword,
                    confirmPassword
            );

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "passwordError",
                    exception.getMessage()
            );

            return "redirect:/account/profile";
        }

        // Invalidate the current authenticated session

        SecurityContextLogoutHandler logoutHandler =
                new SecurityContextLogoutHandler();

        logoutHandler.setInvalidateHttpSession(true);

        logoutHandler.setClearAuthentication(true);

        logoutHandler.logout(
                request,
                response,
                authentication
        );

        // Redirect customer to the login page

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Password changed successfully. "
                        + "Please log in with your new password."
        );

        return "redirect:/login";
    }
}