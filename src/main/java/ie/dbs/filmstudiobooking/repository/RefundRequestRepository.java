
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.RefundRequest;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefundRequestRepository
        extends JpaRepository<RefundRequest, Long> {

    // ==========================================
    // EXISTING REFUND METHODS
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_CancellationId(
            Long cancellationId);

    List<RefundRequest> findByPayment_PaymentId(
            Long paymentId);

    boolean existsByPayment_PaymentIdAndRefundStatus(
            Long paymentId,
            String refundStatus);

    // ==========================================
    // ADDITIONAL REFUND VALIDATION
    // ==========================================

    boolean existsByPayment_PaymentId(
            Long paymentId);

    boolean existsByPayment_PaymentIdAndRefundStatusIn(
            Long paymentId,
            List<String> refundStatuses);

    boolean existsByCancellationRequest_CancellationIdAndRefundStatus(
            Long cancellationId,
            String refundStatus);

    long countByPayment_PaymentId(
            Long paymentId);

    long countByPayment_PaymentIdAndRefundStatus(
            Long paymentId,
            String refundStatus);

    // ==========================================
    // CINEMA BOOKING REFUNDS
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_Booking_BookingId(
            Long bookingId);

    List<RefundRequest>
    findByCancellationRequest_BookingIsNotNull();

    // ==========================================
    // STUDIO RENTAL REFUNDS
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_RoomRental_RentalId(
            Long rentalId);

    List<RefundRequest>
    findByCancellationRequest_RoomRentalIsNotNull();

    // ==========================================
    // EQUIPMENT RENTAL REFUNDS
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_EquipmentRental_EquipmentRentalId(
            Long equipmentRentalId);

    List<RefundRequest>
    findByCancellationRequest_EquipmentRentalIsNotNull();

    List<RefundRequest>
    findByCancellationRequest_EquipmentRentalIsNotNullAndRefundStatus(
            String refundStatus);

    List<RefundRequest>
    findByCancellationRequest_EquipmentRentalIsNotNullOrderByRequestDateDesc();

    List<RefundRequest>
    findByCancellationRequest_EquipmentRental_EquipmentRentalIdAndRefundStatus(
            Long equipmentRentalId,
            String refundStatus);

    // ==========================================
    // MEMBERSHIP SUBSCRIPTION REFUNDS
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_Subscription_SubscriptionId(
            Long subscriptionId);

    List<RefundRequest>
    findByCancellationRequest_Subscription_SubscriptionIdOrderByRequestDateDesc(
            Long subscriptionId);

    List<RefundRequest>
    findByCancellationRequest_Subscription_SubscriptionIdAndRefundStatus(
            Long subscriptionId,
            String refundStatus);

    boolean existsByCancellationRequest_Subscription_SubscriptionId(
            Long subscriptionId);

    boolean existsByCancellationRequest_Subscription_SubscriptionIdAndRefundStatus(
            Long subscriptionId,
            String refundStatus);

    boolean existsByCancellationRequest_Subscription_SubscriptionIdAndRefundStatusIn(
            Long subscriptionId,
            List<String> refundStatuses);

    List<RefundRequest>
    findByCancellationRequest_SubscriptionIsNotNull();

    List<RefundRequest>
    findByCancellationRequest_SubscriptionIsNotNullAndRefundStatus(
            String refundStatus);

    List<RefundRequest>
    findByCancellationRequest_SubscriptionIsNotNullOrderByRequestDateDesc();

    Optional<RefundRequest>
    findFirstByCancellationRequest_Subscription_SubscriptionIdAndRefundStatusOrderByRequestDateDescRefundIdDesc(
            Long subscriptionId,
            String refundStatus);

    // ==========================================
    // MEMBERSHIP PAYMENT REFUNDS
    // ==========================================

    List<RefundRequest>
    findByPayment_Invoice_Subscription_SubscriptionId(
            Long subscriptionId);

    List<RefundRequest>
    findByPayment_Invoice_Subscription_SubscriptionIdAndRefundStatus(
            Long subscriptionId,
            String refundStatus);

    boolean existsByPayment_Invoice_Subscription_SubscriptionIdAndRefundStatus(
            Long subscriptionId,
            String refundStatus);

    // ==========================================
    // PLATFORM MEMBERSHIP REFUNDS
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_Subscription_PlatformPlanIsNotNull();

    List<RefundRequest>
    findByCancellationRequest_Subscription_PlatformPlanIsNotNullOrderByRequestDateDesc();

    List<RefundRequest>
    findByCancellationRequest_Subscription_PlatformPlanIsNotNullAndRefundStatus(
            String refundStatus);

    List<RefundRequest>
    findByCancellationRequest_Subscription_PlatformPlan_PlanId(
            Long planId);

    List<RefundRequest>
    findByCancellationRequest_Subscription_PlatformPlan_PlanIdAndRefundStatus(
            Long planId,
            String refundStatus);

    // ==========================================
    // VENUE MEMBERSHIP REFUNDS
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_Subscription_VenuePlanIsNotNull();

    List<RefundRequest>
    findByCancellationRequest_Subscription_VenuePlanIsNotNullOrderByRequestDateDesc();

    List<RefundRequest>
    findByCancellationRequest_Subscription_VenuePlanIsNotNullAndRefundStatus(
            String refundStatus);

    List<RefundRequest>
    findByCancellationRequest_Subscription_VenuePlan_VenuePlanId(
            Long venuePlanId);

    List<RefundRequest>
    findByCancellationRequest_Subscription_VenuePlan_VenuePlanIdAndRefundStatus(
            Long venuePlanId,
            String refundStatus);

    // ==========================================
    // CUSTOMER REFUND HISTORY
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_Booking_Customer_CustomerId(
            Long customerId);

    List<RefundRequest>
    findByCancellationRequest_RoomRental_Customer_CustomerId(
            Long customerId);

    List<RefundRequest>
    findByCancellationRequest_EquipmentRental_Customer_CustomerId(
            Long customerId);

    List<RefundRequest>
    findByCancellationRequest_EquipmentRental_Customer_CustomerIdOrderByRequestDateDesc(
            Long customerId);

    // ==========================================
    // CUSTOMER MEMBERSHIP REFUND HISTORY
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_Subscription_Customer_CustomerId(
            Long customerId);

    List<RefundRequest>
    findByCancellationRequest_Subscription_Customer_CustomerIdOrderByRequestDateDesc(
            Long customerId);

    List<RefundRequest>
    findByCancellationRequest_Subscription_Customer_CustomerIdAndRefundStatus(
            Long customerId,
            String refundStatus);

    Optional<RefundRequest>
    findByRefundIdAndCancellationRequest_Subscription_Customer_CustomerId(
            Long refundId,
            Long customerId);

    List<RefundRequest>
    findByCancellationRequest_Subscription_SubscriptionIdAndCancellationRequest_Subscription_Customer_CustomerId(
            Long subscriptionId,
            Long customerId);

    // ==========================================
    // EQUIPMENT VENUE REFUNDS
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_EquipmentRental_Equipment_Venue_VenueId(
            Long venueId);

    List<RefundRequest>
    findByCancellationRequest_EquipmentRental_Equipment_Venue_VenueIdAndRefundStatus(
            Long venueId,
            String refundStatus);

    List<RefundRequest>
    findByCancellationRequest_EquipmentRental_Equipment_Venue_VenueIdOrderByRequestDateDesc(
            Long venueId);

    // ==========================================
    // MEMBERSHIP REFUNDS BY VENUE
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_Subscription_VenuePlan_Venue_VenueId(
            Long venueId);

    List<RefundRequest>
    findByCancellationRequest_Subscription_VenuePlan_Venue_VenueIdAndRefundStatus(
            Long venueId,
            String refundStatus);

    List<RefundRequest>
    findByCancellationRequest_Subscription_VenuePlan_Venue_VenueIdOrderByRequestDateDesc(
            Long venueId);

    Optional<RefundRequest>
    findByRefundIdAndCancellationRequest_Subscription_VenuePlan_Venue_VenueId(
            Long refundId,
            Long venueId);

    // ==========================================
    // MEMBERSHIP REFUNDS BY VENUE OWNER
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_Subscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long ownerId);

    List<RefundRequest>
    findByCancellationRequest_Subscription_VenuePlan_Venue_VenueOwner_OwnerIdAndRefundStatus(
            Long ownerId,
            String refundStatus);

    List<RefundRequest>
    findByCancellationRequest_Subscription_VenuePlan_Venue_VenueOwner_OwnerIdOrderByRequestDateDesc(
            Long ownerId);

    Optional<RefundRequest>
    findByRefundIdAndCancellationRequest_Subscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long refundId,
            Long ownerId);

    // ==========================================
    // MEMBERSHIP REFUNDS BY BILLING CYCLE
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_Subscription_BillingCycle(
            String billingCycle);

    List<RefundRequest>
    findByCancellationRequest_Subscription_BillingCycleAndRefundStatus(
            String billingCycle,
            String refundStatus);

    // ==========================================
    // MEMBERSHIP REFUNDS BY REQUEST DATE
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_SubscriptionIsNotNullAndRequestDateGreaterThanEqualAndRequestDateLessThan(
            LocalDateTime startTime,
            LocalDateTime endTime);

    List<RefundRequest>
    findByCancellationRequest_SubscriptionIsNotNullAndRefundStatusAndRequestDateGreaterThanEqualAndRequestDateLessThan(
            String refundStatus,
            LocalDateTime startTime,
            LocalDateTime endTime);

    // ==========================================
    // MEMBERSHIP REFUNDS BY PROCESSED DATE
    // ==========================================

    List<RefundRequest>
    findByCancellationRequest_SubscriptionIsNotNullAndRefundStatusAndProcessedDateGreaterThanEqualAndProcessedDateLessThan(
            String refundStatus,
            LocalDateTime startTime,
            LocalDateTime endTime);

    // ==========================================
    // REFUND STATUS AND HISTORY
    // ==========================================

    List<RefundRequest> findByRefundStatus(
            String refundStatus);

    List<RefundRequest>
    findAllByOrderByRequestDateDesc();

    List<RefundRequest>
    findByRefundStatusOrderByRequestDateDesc(
            String refundStatus);

    // ==========================================
    // REFUND STATISTICS
    // ==========================================

    long countByRefundStatus(
            String refundStatus);

    long countByCancellationRequest_BookingIsNotNull();

    long countByCancellationRequest_RoomRentalIsNotNull();

    long countByCancellationRequest_BookingIsNotNullAndRefundStatus(
            String refundStatus);

    long countByCancellationRequest_RoomRentalIsNotNullAndRefundStatus(
            String refundStatus);

    // ==========================================
    // EQUIPMENT REFUND STATISTICS
    // ==========================================

    long countByCancellationRequest_EquipmentRentalIsNotNull();

    long countByCancellationRequest_EquipmentRentalIsNotNullAndRefundStatus(
            String refundStatus);

    long countByCancellationRequest_EquipmentRental_Customer_CustomerId(
            Long customerId);

    long countByCancellationRequest_EquipmentRental_Customer_CustomerIdAndRefundStatus(
            Long customerId,
            String refundStatus);

    long countByCancellationRequest_EquipmentRental_Equipment_Venue_VenueId(
            Long venueId);

    long countByCancellationRequest_EquipmentRental_Equipment_Venue_VenueIdAndRefundStatus(
            Long venueId,
            String refundStatus);

    // ==========================================
    // MEMBERSHIP REFUND STATISTICS
    // ==========================================

    long countByCancellationRequest_SubscriptionIsNotNull();

    long countByCancellationRequest_SubscriptionIsNotNullAndRefundStatus(
            String refundStatus);

    long countByCancellationRequest_Subscription_SubscriptionId(
            Long subscriptionId);

    long countByCancellationRequest_Subscription_SubscriptionIdAndRefundStatus(
            Long subscriptionId,
            String refundStatus);

    // ==========================================
    // PLATFORM MEMBERSHIP REFUND STATISTICS
    // ==========================================

    long countByCancellationRequest_Subscription_PlatformPlanIsNotNull();

    long countByCancellationRequest_Subscription_PlatformPlanIsNotNullAndRefundStatus(
            String refundStatus);

    long countByCancellationRequest_Subscription_PlatformPlan_PlanId(
            Long planId);

    long countByCancellationRequest_Subscription_PlatformPlan_PlanIdAndRefundStatus(
            Long planId,
            String refundStatus);

    // ==========================================
    // VENUE MEMBERSHIP REFUND STATISTICS
    // ==========================================

    long countByCancellationRequest_Subscription_VenuePlanIsNotNull();

    long countByCancellationRequest_Subscription_VenuePlanIsNotNullAndRefundStatus(
            String refundStatus);

    long countByCancellationRequest_Subscription_VenuePlan_VenuePlanId(
            Long venuePlanId);

    long countByCancellationRequest_Subscription_VenuePlan_VenuePlanIdAndRefundStatus(
            Long venuePlanId,
            String refundStatus);

    // ==========================================
    // CUSTOMER MEMBERSHIP REFUND STATISTICS
    // ==========================================

    long countByCancellationRequest_Subscription_Customer_CustomerId(
            Long customerId);

    long countByCancellationRequest_Subscription_Customer_CustomerIdAndRefundStatus(
            Long customerId,
            String refundStatus);

    // ==========================================
    // VENUE REFUND STATISTICS
    // ==========================================

    long countByCancellationRequest_Subscription_VenuePlan_Venue_VenueId(
            Long venueId);

    long countByCancellationRequest_Subscription_VenuePlan_Venue_VenueIdAndRefundStatus(
            Long venueId,
            String refundStatus);

    // ==========================================
    // VENUE OWNER REFUND STATISTICS
    // ==========================================

    long countByCancellationRequest_Subscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long ownerId);

    long countByCancellationRequest_Subscription_VenuePlan_Venue_VenueOwner_OwnerIdAndRefundStatus(
            Long ownerId,
            String refundStatus);

    // ==========================================
    // BILLING CYCLE REFUND STATISTICS
    // ==========================================

    long countByCancellationRequest_Subscription_BillingCycle(
            String billingCycle);

    long countByCancellationRequest_Subscription_BillingCycleAndRefundStatus(
            String billingCycle,
            String refundStatus);

    // ==========================================
    // TOTAL COMPLETED EQUIPMENT REFUNDS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            WHERE r.cancellationRequest.equipmentRental IS NOT NULL
            AND r.refundStatus = 'COMPLETED'
            """)
    BigDecimal getTotalEquipmentRefundAmount();

    // ==========================================
    // TOTAL REFUNDS BY EQUIPMENT RENTAL
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            WHERE r.cancellationRequest.equipmentRental.equipmentRentalId
                  = :equipmentRentalId
            AND r.refundStatus = 'COMPLETED'
            """)
    BigDecimal getTotalEquipmentRefundAmountByRental(
            @Param("equipmentRentalId")
            Long equipmentRentalId);

    // ==========================================
    // TOTAL EQUIPMENT REFUNDS BY CUSTOMER
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            WHERE r.cancellationRequest.equipmentRental.customer.customerId
                  = :customerId
            AND r.refundStatus = 'COMPLETED'
            """)
    BigDecimal getTotalEquipmentRefundAmountByCustomer(
            @Param("customerId")
            Long customerId);

    // ==========================================
    // TOTAL EQUIPMENT REFUNDS BY VENUE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            WHERE r.cancellationRequest.equipmentRental.equipment.venue.venueId
                  = :venueId
            AND r.refundStatus = 'COMPLETED'
            """)
    BigDecimal getTotalEquipmentRefundAmountByVenue(
            @Param("venueId")
            Long venueId);

    // ==========================================
    // TOTAL COMPLETED REFUNDS BY PAYMENT
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            WHERE r.payment.paymentId = :paymentId
            AND r.refundStatus = 'COMPLETED'
            """)
    BigDecimal getTotalCompletedRefundAmountByPayment(
            @Param("paymentId")
            Long paymentId);

    // ==========================================
    // TOTAL COMPLETED MEMBERSHIP REFUNDS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate IS NOT NULL
            """)
    BigDecimal getTotalMembershipRefundAmount();

    // ==========================================
    // TOTAL REFUNDS BY SUBSCRIPTION
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE s.subscriptionId = :subscriptionId
            AND i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate IS NOT NULL
            """)
    BigDecimal getTotalMembershipRefundAmountBySubscription(
            @Param("subscriptionId")
            Long subscriptionId);

    // ==========================================
    // TOTAL PLATFORM MEMBERSHIP REFUNDS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE s.platformPlan IS NOT NULL
            AND s.venuePlan IS NULL
            AND i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate IS NOT NULL
            """)
    BigDecimal getTotalPlatformMembershipRefundAmount();

    // ==========================================
    // TOTAL VENUE MEMBERSHIP REFUNDS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE s.venuePlan IS NOT NULL
            AND s.platformPlan IS NULL
            AND i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate IS NOT NULL
            """)
    BigDecimal getTotalVenueMembershipRefundAmount();

    // ==========================================
    // TOTAL MEMBERSHIP REFUNDS BY CUSTOMER
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE s.customer.customerId = :customerId
            AND i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate IS NOT NULL
            """)
    BigDecimal getTotalMembershipRefundAmountByCustomer(
            @Param("customerId")
            Long customerId);

    // ==========================================
    // TOTAL MEMBERSHIP REFUNDS BY VENUE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE s.venuePlan.venue.venueId = :venueId
            AND s.platformPlan IS NULL
            AND i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate IS NOT NULL
            """)
    BigDecimal getTotalMembershipRefundAmountByVenue(
            @Param("venueId")
            Long venueId);

    // ==========================================
    // TOTAL MEMBERSHIP REFUNDS BY VENUE OWNER
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE s.venuePlan.venue.venueOwner.ownerId = :ownerId
            AND s.platformPlan IS NULL
            AND i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate IS NOT NULL
            """)
    BigDecimal getTotalMembershipRefundAmountByOwner(
            @Param("ownerId")
            Long ownerId);

    // ==========================================
    // TOTAL REFUNDS BY PLATFORM MEMBERSHIP PLAN
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE s.platformPlan.planId = :planId
            AND s.venuePlan IS NULL
            AND i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate IS NOT NULL
            """)
    BigDecimal getTotalMembershipRefundAmountByPlatformPlan(
            @Param("planId")
            Long planId);

    // ==========================================
    // TOTAL REFUNDS BY VENUE MEMBERSHIP PLAN
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE s.venuePlan.venuePlanId = :venuePlanId
            AND s.platformPlan IS NULL
            AND i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate IS NOT NULL
            """)
    BigDecimal getTotalMembershipRefundAmountByVenuePlan(
            @Param("venuePlanId")
            Long venuePlanId);

    // ==========================================
    // TOTAL REFUNDS BY BILLING CYCLE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE s.billingCycle = :billingCycle
            AND i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate IS NOT NULL
            """)
    BigDecimal getTotalMembershipRefundAmountByBillingCycle(
            @Param("billingCycle")
            String billingCycle);

    // ==========================================
    // TOTAL PENDING MEMBERSHIP REFUNDS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE i.subscription = s
            AND r.refundStatus = 'PENDING'
            """)
    BigDecimal getTotalPendingMembershipRefundAmount();

    // ==========================================
    // TOTAL PENDING REFUNDS BY VENUE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE s.venuePlan.venue.venueId = :venueId
            AND s.platformPlan IS NULL
            AND i.subscription = s
            AND r.refundStatus = 'PENDING'
            """)
    BigDecimal getTotalPendingMembershipRefundAmountByVenue(
            @Param("venueId")
            Long venueId);

    // ==========================================
    // COMPLETED MEMBERSHIP REFUNDS BY DATE
    // Start inclusive, end exclusive.
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate >= :startTime
            AND r.processedDate < :endTime
            """)
    BigDecimal getTotalMembershipRefundAmountBetween(
            @Param("startTime")
            LocalDateTime startTime,
            @Param("endTime")
            LocalDateTime endTime);

    // ==========================================
    // COMPLETED VENUE REFUNDS BY DATE
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(r.refundAmount), 0)
            FROM RefundRequest r
            JOIN r.cancellationRequest c
            JOIN c.subscription s
            JOIN r.payment p
            JOIN p.invoice i
            WHERE s.venuePlan.venue.venueId = :venueId
            AND s.platformPlan IS NULL
            AND i.subscription = s
            AND c.status = 'APPROVED'
            AND r.refundStatus = 'COMPLETED'
            AND r.processedDate >= :startTime
            AND r.processedDate < :endTime
            """)
    BigDecimal getTotalMembershipRefundAmountByVenueBetween(
            @Param("venueId")
            Long venueId,
            @Param("startTime")
            LocalDateTime startTime,
            @Param("endTime")
            LocalDateTime endTime);
}
