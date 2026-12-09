
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.Invoice;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository
        extends JpaRepository<Invoice, Long> {

    // ==========================================
    // CINEMA BOOKING INVOICES
    // ==========================================

    Optional<Invoice> findByBooking_BookingId(
            Long bookingId
    );

    boolean existsByBooking_BookingId(
            Long bookingId
    );

    List<Invoice> findByBookingIsNotNull();

    // ==========================================
    // STUDIO RENTAL INVOICES
    // ==========================================

    Optional<Invoice> findByRoomRental_RentalId(
            Long rentalId
    );

    boolean existsByRoomRental_RentalId(
            Long rentalId
    );

    List<Invoice> findByRoomRentalIsNotNull();

    // ==========================================
    // EQUIPMENT RENTAL INVOICES
    // ==========================================

    Optional<Invoice>
    findByEquipmentRental_EquipmentRentalId(
            Long equipmentRentalId
    );

    boolean existsByEquipmentRental_EquipmentRentalId(
            Long equipmentRentalId
    );

    List<Invoice> findByEquipmentRentalIsNotNull();

    List<Invoice>
    findByEquipmentRentalIsNotNullOrderByInvoiceDateDesc();

    // ==========================================
    // MEMBERSHIP SUBSCRIPTION INVOICES
    // ==========================================

    Optional<Invoice>
    findBySubscription_SubscriptionId(
            Long subscriptionId
    );

    boolean existsBySubscription_SubscriptionId(
            Long subscriptionId
    );

    List<Invoice> findBySubscriptionIsNotNull();

    List<Invoice>
    findBySubscriptionIsNotNullOrderByInvoiceDateDesc();

    Optional<Invoice>
    findBySubscription_SubscriptionIdAndPaymentStatus(
            Long subscriptionId,
            String paymentStatus
    );

    // ==========================================
    // PLATFORM MEMBERSHIP INVOICES
    // ==========================================

    List<Invoice>
    findBySubscription_PlatformPlanIsNotNull();

    List<Invoice>
    findBySubscription_PlatformPlanIsNotNullOrderByInvoiceDateDesc();

    List<Invoice>
    findBySubscription_PlatformPlan_PlanId(
            Long planId
    );

    List<Invoice>
    findBySubscription_PlatformPlanIsNotNullAndPaymentStatus(
            String paymentStatus
    );

    // ==========================================
    // VENUE MEMBERSHIP INVOICES
    // ==========================================

    List<Invoice>
    findBySubscription_VenuePlanIsNotNull();

    List<Invoice>
    findBySubscription_VenuePlanIsNotNullOrderByInvoiceDateDesc();

    List<Invoice>
    findBySubscription_VenuePlan_VenuePlanId(
            Long venuePlanId
    );

    List<Invoice>
    findBySubscription_VenuePlanIsNotNullAndPaymentStatus(
            String paymentStatus
    );

    // ==========================================
    // CUSTOMER INVOICES
    // ==========================================

    List<Invoice> findByBooking_Customer_CustomerId(
            Long customerId
    );

    List<Invoice> findByRoomRental_Customer_CustomerId(
            Long customerId
    );

    List<Invoice>
    findByEquipmentRental_Customer_CustomerId(
            Long customerId
    );

    List<Invoice>
    findByEquipmentRental_Customer_CustomerIdOrderByInvoiceDateDesc(
            Long customerId
    );

    // ==========================================
    // CUSTOMER MEMBERSHIP INVOICES
    // ==========================================

    List<Invoice>
    findBySubscription_Customer_CustomerId(
            Long customerId
    );

    List<Invoice>
    findBySubscription_Customer_CustomerIdOrderByInvoiceDateDesc(
            Long customerId
    );

    List<Invoice>
    findBySubscription_Customer_CustomerIdAndPaymentStatus(
            Long customerId,
            String paymentStatus
    );

    // ==========================================
    // CUSTOMER EQUIPMENT INVOICE OWNERSHIP
    // ==========================================

    Optional<Invoice>
    findByEquipmentRental_EquipmentRentalIdAndEquipmentRental_Customer_CustomerId(
            Long equipmentRentalId,
            Long customerId
    );

    // ==========================================
    // CUSTOMER MEMBERSHIP INVOICE OWNERSHIP
    // ==========================================

    Optional<Invoice>
    findBySubscription_SubscriptionIdAndSubscription_Customer_CustomerId(
            Long subscriptionId,
            Long customerId
    );

    Optional<Invoice>
    findByInvoiceIdAndSubscription_Customer_CustomerId(
            Long invoiceId,
            Long customerId
    );

    boolean existsBySubscription_SubscriptionIdAndSubscription_Customer_CustomerId(
            Long subscriptionId,
            Long customerId
    );

    // ==========================================
    // VENUE EQUIPMENT INVOICES
    // ==========================================

    List<Invoice>
    findByEquipmentRental_Equipment_Venue_VenueId(
            Long venueId
    );

    List<Invoice>
    findByEquipmentRental_Equipment_Venue_VenueIdOrderByInvoiceDateDesc(
            Long venueId
    );

    List<Invoice>
    findByEquipmentRental_Equipment_Venue_VenueIdAndPaymentStatus(
            Long venueId,
            String paymentStatus
    );

    // ==========================================
    // VENUE MEMBERSHIP INVOICES BY VENUE
    // ==========================================

    List<Invoice>
    findBySubscription_VenuePlan_Venue_VenueId(
            Long venueId
    );

    List<Invoice>
    findBySubscription_VenuePlan_Venue_VenueIdOrderByInvoiceDateDesc(
            Long venueId
    );

    List<Invoice>
    findBySubscription_VenuePlan_Venue_VenueIdAndPaymentStatus(
            Long venueId,
            String paymentStatus
    );

    // ==========================================
    // VENUE OWNER MEMBERSHIP INVOICES
    // ==========================================

    List<Invoice>
    findBySubscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long ownerId
    );

    List<Invoice>
    findBySubscription_VenuePlan_Venue_VenueOwner_OwnerIdOrderByInvoiceDateDesc(
            Long ownerId
    );

    List<Invoice>
    findBySubscription_VenuePlan_Venue_VenueOwner_OwnerIdAndPaymentStatus(
            Long ownerId,
            String paymentStatus
    );

    Optional<Invoice>
    findByInvoiceIdAndSubscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long invoiceId,
            Long ownerId
    );

    // ==========================================
    // PAYMENT STATUS
    // ==========================================

    List<Invoice> findByPaymentStatus(
            String paymentStatus
    );

    long countByPaymentStatus(
            String paymentStatus
    );

    List<Invoice>
    findByEquipmentRentalIsNotNullAndPaymentStatus(
            String paymentStatus
    );

    long countByEquipmentRentalIsNotNullAndPaymentStatus(
            String paymentStatus
    );

    long countByEquipmentRental_Equipment_Venue_VenueIdAndPaymentStatus(
            Long venueId,
            String paymentStatus
    );

    // ==========================================
    // MEMBERSHIP PAYMENT STATUS
    // ==========================================

    List<Invoice>
    findBySubscriptionIsNotNullAndPaymentStatus(
            String paymentStatus
    );

    long countBySubscriptionIsNotNullAndPaymentStatus(
            String paymentStatus
    );

    long countBySubscription_PlatformPlanIsNotNullAndPaymentStatus(
            String paymentStatus
    );

    long countBySubscription_VenuePlanIsNotNullAndPaymentStatus(
            String paymentStatus
    );

    long countBySubscription_VenuePlan_Venue_VenueIdAndPaymentStatus(
            Long venueId,
            String paymentStatus
    );

    long countBySubscription_VenuePlan_Venue_VenueOwner_OwnerIdAndPaymentStatus(
            Long ownerId,
            String paymentStatus
    );

    // ==========================================
    // REPORTING AND ANALYTICS
    // ==========================================

    long countByBookingIsNotNull();

    long countByRoomRentalIsNotNull();

    long countByEquipmentRentalIsNotNull();

    long countByEquipmentRental_Equipment_Venue_VenueId(
            Long venueId
    );

    List<Invoice> findAllByOrderByInvoiceDateDesc();

    // ==========================================
    // MEMBERSHIP INVOICE STATISTICS
    // ==========================================

    long countBySubscriptionIsNotNull();

    long countBySubscription_PlatformPlanIsNotNull();

    long countBySubscription_VenuePlanIsNotNull();

    long countBySubscription_PlatformPlan_PlanId(
            Long planId
    );

    long countBySubscription_VenuePlan_VenuePlanId(
            Long venuePlanId
    );

    long countBySubscription_Customer_CustomerId(
            Long customerId
    );

    long countBySubscription_VenuePlan_Venue_VenueId(
            Long venueId
    );

    long countBySubscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long ownerId
    );

    // ==========================================
    // MEMBERSHIP BILLING CYCLE
    // ==========================================

    List<Invoice>
    findBySubscription_BillingCycle(
            String billingCycle
    );

    List<Invoice>
    findBySubscription_BillingCycleAndPaymentStatus(
            String billingCycle,
            String paymentStatus
    );

    long countBySubscription_BillingCycleAndPaymentStatus(
            String billingCycle,
            String paymentStatus
    );

    // ==========================================
    // EQUIPMENT RENTAL PAID INVOICE TOTALS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.equipmentRental IS NOT NULL
            AND i.paymentStatus = 'PAID'
            """)
    BigDecimal getTotalPaidEquipmentRentalRevenue();

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.equipmentRental.equipment.venue.venueId
                = :venueId
            AND i.paymentStatus = 'PAID'
            """)
    BigDecimal getTotalPaidEquipmentRentalRevenueByVenue(
            @Param("venueId") Long venueId
    );

    // ==========================================
    // OUTSTANDING EQUIPMENT PAYMENTS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.equipmentRental IS NOT NULL
            AND i.paymentStatus = 'UNPAID'
            """)
    BigDecimal getTotalOutstandingEquipmentPayments();

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.equipmentRental.equipment.venue.venueId
                = :venueId
            AND i.paymentStatus = 'UNPAID'
            """)
    BigDecimal getTotalOutstandingEquipmentPaymentsByVenue(
            @Param("venueId") Long venueId
    );

    // ==========================================
    // REFUNDED EQUIPMENT INVOICE TOTALS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.equipmentRental IS NOT NULL
            AND i.paymentStatus = 'REFUNDED'
            """)
    BigDecimal getTotalRefundedEquipmentInvoiceAmount();

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.equipmentRental.equipment.venue.venueId
                = :venueId
            AND i.paymentStatus = 'REFUNDED'
            """)
    BigDecimal getTotalRefundedEquipmentInvoiceAmountByVenue(
            @Param("venueId") Long venueId
    );

    // ==========================================
    // TOTAL PAID MEMBERSHIP INVOICE AMOUNT
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription IS NOT NULL
            AND i.paymentStatus = 'PAID'
            """)
    BigDecimal getTotalPaidMembershipRevenue();

    // ==========================================
    // PLATFORM MEMBERSHIP PAID INVOICE AMOUNT
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription.platformPlan IS NOT NULL
            AND i.subscription.venuePlan IS NULL
            AND i.paymentStatus = 'PAID'
            """)
    BigDecimal getTotalPaidPlatformMembershipRevenue();

    // ==========================================
    // VENUE MEMBERSHIP PAID INVOICE AMOUNT
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription.venuePlan IS NOT NULL
            AND i.subscription.platformPlan IS NULL
            AND i.paymentStatus = 'PAID'
            """)
    BigDecimal getTotalPaidVenueMembershipRevenue();

    // ==========================================
    // MEMBERSHIP REVENUE BY VENUE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription.venuePlan.venue.venueId
                = :venueId
            AND i.subscription.platformPlan IS NULL
            AND i.paymentStatus = 'PAID'
            """)
    BigDecimal getTotalPaidMembershipRevenueByVenue(
            @Param("venueId") Long venueId
    );

    // ==========================================
    // MEMBERSHIP REVENUE BY VENUE OWNER
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription.venuePlan.venue.venueOwner.ownerId
                = :ownerId
            AND i.subscription.platformPlan IS NULL
            AND i.paymentStatus = 'PAID'
            """)
    BigDecimal getTotalPaidMembershipRevenueByOwner(
            @Param("ownerId") Long ownerId
    );

    // ==========================================
    // MEMBERSHIP REVENUE BY PLATFORM PLAN
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription.platformPlan.planId
                = :planId
            AND i.subscription.venuePlan IS NULL
            AND i.paymentStatus = 'PAID'
            """)
    BigDecimal getTotalPaidMembershipRevenueByPlatformPlan(
            @Param("planId") Long planId
    );

    // ==========================================
    // MEMBERSHIP REVENUE BY VENUE PLAN
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription.venuePlan.venuePlanId
                = :venuePlanId
            AND i.subscription.platformPlan IS NULL
            AND i.paymentStatus = 'PAID'
            """)
    BigDecimal getTotalPaidMembershipRevenueByVenuePlan(
            @Param("venuePlanId") Long venuePlanId
    );

    // ==========================================
    // MEMBERSHIP REVENUE BY BILLING CYCLE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription.billingCycle
                = :billingCycle
            AND i.paymentStatus = 'PAID'
            """)
    BigDecimal getTotalPaidMembershipRevenueByBillingCycle(
            @Param("billingCycle") String billingCycle
    );

    // ==========================================
    // CUSTOMER MEMBERSHIP PAID INVOICE TOTAL
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription.customer.customerId
                = :customerId
            AND i.paymentStatus = 'PAID'
            """)
    BigDecimal getTotalPaidMembershipAmountByCustomer(
            @Param("customerId") Long customerId
    );

    // ==========================================
    // OUTSTANDING MEMBERSHIP INVOICE TOTALS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription IS NOT NULL
            AND i.paymentStatus = 'UNPAID'
            """)
    BigDecimal getTotalOutstandingMembershipPayments();

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription.venuePlan.venue.venueId
                = :venueId
            AND i.paymentStatus = 'UNPAID'
            """)
    BigDecimal getTotalOutstandingMembershipPaymentsByVenue(
            @Param("venueId") Long venueId
    );

    // ==========================================
    // REFUNDED MEMBERSHIP INVOICE TOTALS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription IS NOT NULL
            AND i.paymentStatus = 'REFUNDED'
            """)
    BigDecimal getTotalRefundedMembershipInvoiceAmount();

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription.venuePlan.venue.venueId
                = :venueId
            AND i.paymentStatus = 'REFUNDED'
            """)
    BigDecimal getTotalRefundedMembershipInvoiceAmountByVenue(
            @Param("venueId") Long venueId
    );

    // ==========================================
    // MEMBERSHIP INVOICES BY DATE RANGE
    // End time is exclusive.
    // ==========================================

    List<Invoice>
    findBySubscriptionIsNotNullAndInvoiceDateGreaterThanEqualAndInvoiceDateLessThan(
            LocalDateTime startTime,
            LocalDateTime endTime
    );

    List<Invoice>
    findBySubscription_VenuePlan_Venue_VenueIdAndInvoiceDateGreaterThanEqualAndInvoiceDateLessThan(
            Long venueId,
            LocalDateTime startTime,
            LocalDateTime endTime
    );

    // ==========================================
    // MEMBERSHIP PAID INVOICE TOTAL BY DATE RANGE
    // Based on invoice date, not payment date.
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription IS NOT NULL
            AND i.paymentStatus = 'PAID'
            AND i.invoiceDate >= :startTime
            AND i.invoiceDate < :endTime
            """)
    BigDecimal getTotalPaidMembershipRevenueBetween(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0)
            FROM Invoice i
            WHERE i.subscription.venuePlan.venue.venueId
                = :venueId
            AND i.paymentStatus = 'PAID'
            AND i.invoiceDate >= :startTime
            AND i.invoiceDate < :endTime
            """)
    BigDecimal getTotalPaidMembershipRevenueByVenueBetween(
            @Param("venueId") Long venueId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    // ==========================================
    // MEMBERSHIP INVOICE DATABASE LOCKING
    // Must be called inside a transaction.
    // ==========================================

    @Query(
            value = """
                    SELECT *
                    FROM invoices
                    WHERE subscription_id = :subscriptionId
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<Invoice> findMembershipInvoiceForUpdate(
            @Param("subscriptionId") Long subscriptionId
    );
}
