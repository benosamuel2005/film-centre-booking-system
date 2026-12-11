
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.Payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository
        extends JpaRepository<Payment, Long> {

    // ==========================================
    // INVOICE PAYMENTS
    // ==========================================

    List<Payment> findByInvoice_InvoiceId(
            Long invoiceId);

    List<Payment>
    findByInvoice_InvoiceIdOrderByPaymentDateDesc(
            Long invoiceId);

    boolean existsByInvoice_InvoiceId(
            Long invoiceId);

    // ==========================================
    // CINEMA BOOKING PAYMENTS
    // ==========================================

    List<Payment>
    findByInvoice_Booking_BookingId(
            Long bookingId);

    List<Payment>
    findByInvoice_BookingIsNotNull();

    // ==========================================
    // STUDIO RENTAL PAYMENTS
    // ==========================================

    List<Payment>
    findByInvoice_RoomRental_RentalId(
            Long rentalId);

    List<Payment>
    findByInvoice_RoomRentalIsNotNull();

    // ==========================================
    // EQUIPMENT RENTAL PAYMENTS
    // ==========================================

    List<Payment>
    findByInvoice_EquipmentRental_EquipmentRentalId(
            Long equipmentRentalId);

    List<Payment>
    findByInvoice_EquipmentRentalIsNotNull();

    // ==========================================
    // MEMBERSHIP SUBSCRIPTION PAYMENTS
    // ==========================================

    List<Payment>
    findByInvoice_Subscription_SubscriptionId(
            Long subscriptionId);

    List<Payment>
    findByInvoice_Subscription_SubscriptionIdOrderByPaymentDateDesc(
            Long subscriptionId);

    List<Payment>
    findByInvoice_SubscriptionIsNotNull();

    List<Payment>
    findByInvoice_SubscriptionIsNotNullOrderByPaymentDateDesc();

    boolean existsByInvoice_Subscription_SubscriptionId(
            Long subscriptionId);

    // ==========================================
    // MEMBERSHIP PAYMENT VERIFICATION
    // ==========================================

    List<Payment>
    findByInvoice_Subscription_SubscriptionIdAndPaymentStatus(
            Long subscriptionId,
            String paymentStatus);

    boolean existsByInvoice_Subscription_SubscriptionIdAndPaymentStatus(
            Long subscriptionId,
            String paymentStatus);

    long countByInvoice_Subscription_SubscriptionId(
            Long subscriptionId);

    long countByInvoice_Subscription_SubscriptionIdAndPaymentStatus(
            Long subscriptionId,
            String paymentStatus);

    // ==========================================
    // PLATFORM MEMBERSHIP PAYMENTS
    // ==========================================

    List<Payment>
    findByInvoice_Subscription_PlatformPlanIsNotNull();

    List<Payment>
    findByInvoice_Subscription_PlatformPlanIsNotNullOrderByPaymentDateDesc();

    List<Payment>
    findByInvoice_Subscription_PlatformPlan_PlanId(
            Long planId);

    List<Payment>
    findByInvoice_Subscription_PlatformPlanIsNotNullAndPaymentStatus(
            String paymentStatus);

    // ==========================================
    // VENUE MEMBERSHIP PAYMENTS
    // ==========================================

    List<Payment>
    findByInvoice_Subscription_VenuePlanIsNotNull();

    List<Payment>
    findByInvoice_Subscription_VenuePlanIsNotNullOrderByPaymentDateDesc();

    List<Payment>
    findByInvoice_Subscription_VenuePlan_VenuePlanId(
            Long venuePlanId);

    List<Payment>
    findByInvoice_Subscription_VenuePlanIsNotNullAndPaymentStatus(
            String paymentStatus);

    // ==========================================
    // CUSTOMER PAYMENT HISTORY
    // ==========================================

    List<Payment>
    findByInvoice_Booking_Customer_CustomerId(
            Long customerId);

    List<Payment>
    findByInvoice_RoomRental_Customer_CustomerId(
            Long customerId);

    List<Payment>
    findByInvoice_EquipmentRental_Customer_CustomerId(
            Long customerId);

    // ==========================================
    // CUSTOMER MEMBERSHIP PAYMENT HISTORY
    // ==========================================

    List<Payment>
    findByInvoice_Subscription_Customer_CustomerId(
            Long customerId);

    List<Payment>
    findByInvoice_Subscription_Customer_CustomerIdOrderByPaymentDateDesc(
            Long customerId);

    List<Payment>
    findByInvoice_Subscription_Customer_CustomerIdAndPaymentStatus(
            Long customerId,
            String paymentStatus);

    // ==========================================
    // CUSTOMER MEMBERSHIP PAYMENT OWNERSHIP
    // ==========================================

    Optional<Payment>
    findByPaymentIdAndInvoice_Subscription_Customer_CustomerId(
            Long paymentId,
            Long customerId);

    List<Payment>
    findByInvoice_Subscription_SubscriptionIdAndInvoice_Subscription_Customer_CustomerId(
            Long subscriptionId,
            Long customerId);

    // ==========================================
    // VENUE EQUIPMENT PAYMENTS
    // ==========================================

    List<Payment>
    findByInvoice_EquipmentRental_Equipment_Venue_VenueId(
            Long venueId);

    List<Payment>
    findByInvoice_EquipmentRental_Equipment_Venue_VenueIdAndPaymentStatus(
            Long venueId,
            String paymentStatus);

    // ==========================================
    // VENUE MEMBERSHIP PAYMENTS BY VENUE
    // ==========================================

    List<Payment>
    findByInvoice_Subscription_VenuePlan_Venue_VenueId(
            Long venueId);

    List<Payment>
    findByInvoice_Subscription_VenuePlan_Venue_VenueIdOrderByPaymentDateDesc(
            Long venueId);

    List<Payment>
    findByInvoice_Subscription_VenuePlan_Venue_VenueIdAndPaymentStatus(
            Long venueId,
            String paymentStatus);

    // ==========================================
    // VENUE OWNER MEMBERSHIP PAYMENTS
    // ==========================================

    List<Payment>
    findByInvoice_Subscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long ownerId);

    List<Payment>
    findByInvoice_Subscription_VenuePlan_Venue_VenueOwner_OwnerIdOrderByPaymentDateDesc(
            Long ownerId);

    List<Payment>
    findByInvoice_Subscription_VenuePlan_Venue_VenueOwner_OwnerIdAndPaymentStatus(
            Long ownerId,
            String paymentStatus);

    Optional<Payment>
    findByPaymentIdAndInvoice_Subscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long paymentId,
            Long ownerId);

    // ==========================================
    // PAYMENT STATUS
    // ==========================================

    List<Payment> findByPaymentStatus(
            String paymentStatus);

    List<Payment>
    findByInvoice_InvoiceIdAndPaymentStatus(
            Long invoiceId,
            String paymentStatus);

    boolean existsByInvoice_InvoiceIdAndPaymentStatus(
            Long invoiceId,
            String paymentStatus);

    List<Payment>
    findByPaymentStatusOrderByPaymentDateDesc(
            String paymentStatus);

    // ==========================================
    // MEMBERSHIP PAYMENT STATUS
    // ==========================================

    List<Payment>
    findByInvoice_SubscriptionIsNotNullAndPaymentStatus(
            String paymentStatus);

    List<Payment>
    findByInvoice_SubscriptionIsNotNullAndPaymentStatusOrderByPaymentDateDesc(
            String paymentStatus);

    // ==========================================
    // MEMBERSHIP BILLING CYCLE
    // ==========================================

    List<Payment>
    findByInvoice_Subscription_BillingCycle(
            String billingCycle);

    List<Payment>
    findByInvoice_Subscription_BillingCycleAndPaymentStatus(
            String billingCycle,
            String paymentStatus);

    // ==========================================
    // TRANSACTION REFERENCES
    // ==========================================

    Optional<Payment> findByTransactionReference(
            String transactionReference);

    boolean existsByTransactionReference(
            String transactionReference);

    // ==========================================
    // PAYMENT HISTORY
    // ==========================================

    List<Payment> findAllByOrderByPaymentDateDesc();

    // ==========================================
    // PAYMENT STATISTICS
    // ==========================================

    long countByPaymentStatus(
            String paymentStatus);

    long countByInvoice_BookingIsNotNull();

    long countByInvoice_RoomRentalIsNotNull();

    long countByInvoice_EquipmentRentalIsNotNull();

    long countByInvoice_EquipmentRentalIsNotNullAndPaymentStatus(
            String paymentStatus);

    long countByInvoice_EquipmentRental_Equipment_Venue_VenueId(
            Long venueId);

    long countByInvoice_EquipmentRental_Equipment_Venue_VenueIdAndPaymentStatus(
            Long venueId,
            String paymentStatus);

    // ==========================================
    // MEMBERSHIP PAYMENT STATISTICS
    // ==========================================

    long countByInvoice_SubscriptionIsNotNull();

    long countByInvoice_SubscriptionIsNotNullAndPaymentStatus(
            String paymentStatus);

    long countByInvoice_Subscription_PlatformPlanIsNotNull();

    long countByInvoice_Subscription_VenuePlanIsNotNull();

    long countByInvoice_Subscription_PlatformPlanIsNotNullAndPaymentStatus(
            String paymentStatus);

    long countByInvoice_Subscription_VenuePlanIsNotNullAndPaymentStatus(
            String paymentStatus);

    long countByInvoice_Subscription_Customer_CustomerId(
            Long customerId);

    long countByInvoice_Subscription_Customer_CustomerIdAndPaymentStatus(
            Long customerId,
            String paymentStatus);

    // ==========================================
    // VENUE MEMBERSHIP PAYMENT STATISTICS
    // ==========================================

    long countByInvoice_Subscription_VenuePlan_Venue_VenueId(
            Long venueId);

    long countByInvoice_Subscription_VenuePlan_Venue_VenueIdAndPaymentStatus(
            Long venueId,
            String paymentStatus);

    // ==========================================
    // VENUE OWNER PAYMENT STATISTICS
    // ==========================================

    long countByInvoice_Subscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long ownerId);

    long countByInvoice_Subscription_VenuePlan_Venue_VenueOwner_OwnerIdAndPaymentStatus(
            Long ownerId,
            String paymentStatus);

    // ==========================================
    // BILLING CYCLE STATISTICS
    // ==========================================

    long countByInvoice_Subscription_BillingCycleAndPaymentStatus(
            String billingCycle,
            String paymentStatus);

    // ==========================================
    // COMPLETED PAYMENTS BY SUBSCRIPTION
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription.subscriptionId
                = :subscriptionId
            AND p.paymentStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedPaymentBySubscription(
            @Param("subscriptionId") Long subscriptionId);

    // ==========================================
    // COMPLETED PAYMENTS BY INVOICE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.invoiceId = :invoiceId
            AND p.paymentStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedPaymentByInvoice(
            @Param("invoiceId") Long invoiceId);

    // ==========================================
    // TOTAL COMPLETED MEMBERSHIP PAYMENTS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription IS NOT NULL
            AND p.invoice.paymentStatus = 'PAID'
            AND p.paymentStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedMembershipPayments();

    // ==========================================
    // PLATFORM MEMBERSHIP COMPLETED PAYMENTS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription.platformPlan
                IS NOT NULL
            AND p.invoice.subscription.venuePlan IS NULL
            AND p.invoice.paymentStatus = 'PAID'
            AND p.paymentStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedPlatformMembershipPayments();

    // ==========================================
    // VENUE MEMBERSHIP COMPLETED PAYMENTS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription.venuePlan
                IS NOT NULL
            AND p.invoice.subscription.platformPlan IS NULL
            AND p.invoice.paymentStatus = 'PAID'
            AND p.paymentStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedVenueMembershipPayments();

    // ==========================================
    // COMPLETED MEMBERSHIP PAYMENTS BY VENUE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription.venuePlan.venue.venueId
                = :venueId
            AND p.invoice.subscription.platformPlan IS NULL
            AND p.invoice.paymentStatus = 'PAID'
            AND p.paymentStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedMembershipPaymentsByVenue(
            @Param("venueId") Long venueId);

    // ==========================================
    // COMPLETED MEMBERSHIP PAYMENTS BY OWNER
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription.venuePlan.venue.venueOwner.ownerId
                = :ownerId
            AND p.invoice.subscription.platformPlan IS NULL
            AND p.invoice.paymentStatus = 'PAID'
            AND p.paymentStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedMembershipPaymentsByOwner(
            @Param("ownerId") Long ownerId);

    // ==========================================
    // COMPLETED PAYMENTS BY PLATFORM PLAN
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription.platformPlan.planId
                = :planId
            AND p.invoice.subscription.venuePlan IS NULL
            AND p.invoice.paymentStatus = 'PAID'
            AND p.paymentStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedMembershipPaymentsByPlatformPlan(
            @Param("planId") Long planId);

    // ==========================================
    // COMPLETED PAYMENTS BY VENUE PLAN
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription.venuePlan.venuePlanId
                = :venuePlanId
            AND p.invoice.subscription.platformPlan IS NULL
            AND p.invoice.paymentStatus = 'PAID'
            AND p.paymentStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedMembershipPaymentsByVenuePlan(
            @Param("venuePlanId") Long venuePlanId);

    // ==========================================
    // COMPLETED PAYMENTS BY BILLING CYCLE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription.billingCycle
                = :billingCycle
            AND p.invoice.paymentStatus = 'PAID'
            AND p.paymentStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedMembershipPaymentsByBillingCycle(
            @Param("billingCycle") String billingCycle);

    // ==========================================
    // CUSTOMER COMPLETED MEMBERSHIP PAYMENTS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription.customer.customerId
                = :customerId
            AND p.invoice.paymentStatus = 'PAID'
            AND p.paymentStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedMembershipPaymentsByCustomer(
            @Param("customerId") Long customerId);

    // ==========================================
    // PENDING MEMBERSHIP PAYMENT TOTALS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription IS NOT NULL
            AND p.invoice.paymentStatus = 'UNPAID'
            AND p.paymentStatus = 'PENDING'
            """)
    BigDecimal getTotalPendingMembershipPayments();

    // ==========================================
    // REFUNDED MEMBERSHIP PAYMENT TOTALS
    // Represents original amounts of payments
    // marked as fully refunded.
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription IS NOT NULL
            AND p.paymentStatus = 'REFUNDED'
            """)
    BigDecimal getTotalRefundedMembershipPayments();

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription.venuePlan.venue.venueId
                = :venueId
            AND p.paymentStatus = 'REFUNDED'
            """)
    BigDecimal getTotalRefundedMembershipPaymentsByVenue(
            @Param("venueId") Long venueId);

    // ==========================================
    // MEMBERSHIP PAYMENTS BY DATE RANGE
    // End time is exclusive.
    // ==========================================

    List<Payment>
    findByInvoice_SubscriptionIsNotNullAndPaymentDateGreaterThanEqualAndPaymentDateLessThan(
            LocalDateTime startTime,
            LocalDateTime endTime);

    List<Payment>
    findByInvoice_Subscription_VenuePlan_Venue_VenueIdAndPaymentDateGreaterThanEqualAndPaymentDateLessThan(
            Long venueId,
            LocalDateTime startTime,
            LocalDateTime endTime);

    // ==========================================
    // COMPLETED MEMBERSHIP PAYMENTS
    // BY PAYMENT DATE RANGE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription IS NOT NULL
            AND p.invoice.paymentStatus = 'PAID'
            AND p.paymentStatus = 'COMPLETED'
            AND p.paymentDate >= :startTime
            AND p.paymentDate < :endTime
            """)
    BigDecimal getTotalCompletedMembershipPaymentsBetween(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // ==========================================
    // VENUE COMPLETED MEMBERSHIP PAYMENTS
    // BY PAYMENT DATE RANGE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoice.subscription.venuePlan.venue.venueId
                = :venueId
            AND p.invoice.subscription.platformPlan IS NULL
            AND p.invoice.paymentStatus = 'PAID'
            AND p.paymentStatus = 'COMPLETED'
            AND p.paymentDate >= :startTime
            AND p.paymentDate < :endTime
            """)
    BigDecimal getTotalCompletedMembershipPaymentsByVenueBetween(
            @Param("venueId") Long venueId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    // ==========================================
    // PAYMENT DATABASE LOCKING
    // Must be called inside a transaction.
    // ==========================================

    @Query(
            value = """
                    SELECT *
                    FROM payments
                    WHERE payment_id = :paymentId
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<Payment> findByIdForUpdate(
            @Param("paymentId") Long paymentId);

    // ==========================================
// ADMIN DASHBOARD - TOTAL COMPLETED PAYMENTS
// ==========================================

    @Query("""
        SELECT COALESCE(SUM(p.amount), 0)
        FROM Payment p
        WHERE p.paymentStatus = 'COMPLETED'
        """)
    BigDecimal getTotalCompletedPayments();
}
