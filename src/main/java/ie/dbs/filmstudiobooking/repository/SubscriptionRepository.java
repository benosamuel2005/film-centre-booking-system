
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.Subscription;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubscriptionRepository
        extends JpaRepository<Subscription, Long> {

    // ==========================================
    // ALL SUBSCRIPTIONS
    // ==========================================

    List<Subscription>
    findAllByOrderByCreatedAtDesc();

    List<Subscription>
    findAllByOrderByStartDateDesc();

    // ==========================================
    // CUSTOMER SUBSCRIPTIONS
    // ==========================================

    List<Subscription>
    findByCustomer_CustomerId(
            Long customerId);

    List<Subscription>
    findByCustomer_CustomerIdOrderByCreatedAtDesc(
            Long customerId);

    List<Subscription>
    findByCustomer_CustomerIdOrderByStartDateDesc(
            Long customerId);

    List<Subscription>
    findByCustomer_CustomerIdAndSubscriptionStatus(
            Long customerId,
            String subscriptionStatus);

    // ==========================================
    // CUSTOMER OWNERSHIP
    // ==========================================

    Optional<Subscription>
    findBySubscriptionIdAndCustomer_CustomerId(
            Long subscriptionId,
            Long customerId);

    boolean existsBySubscriptionIdAndCustomer_CustomerId(
            Long subscriptionId,
            Long customerId);

    // ==========================================
    // SUBSCRIPTIONS BY STATUS
    // ==========================================

    List<Subscription>
    findBySubscriptionStatus(
            String subscriptionStatus);

    List<Subscription>
    findBySubscriptionStatusOrderByCreatedAtDesc(
            String subscriptionStatus);

    List<Subscription>
    findBySubscriptionStatusOrderByEndDateAsc(
            String subscriptionStatus);

    // ==========================================
    // PLATFORM MEMBERSHIPS
    // ==========================================

    List<Subscription>
    findByPlatformPlanIsNotNull();

    List<Subscription>
    findByPlatformPlan_PlanId(
            Long planId);

    List<Subscription>
    findByPlatformPlan_PlanIdAndSubscriptionStatus(
            Long planId,
            String subscriptionStatus);

    List<Subscription>
    findByCustomer_CustomerIdAndPlatformPlanIsNotNull(
            Long customerId);

    // ==========================================
    // VENUE MEMBERSHIPS
    // ==========================================

    List<Subscription>
    findByVenuePlanIsNotNull();

    List<Subscription>
    findByVenuePlan_VenuePlanId(
            Long venuePlanId);

    List<Subscription>
    findByVenuePlan_VenuePlanIdAndSubscriptionStatus(
            Long venuePlanId,
            String subscriptionStatus);

    List<Subscription>
    findByCustomer_CustomerIdAndVenuePlanIsNotNull(
            Long customerId);

    // ==========================================
    // SUBSCRIPTIONS BY VENUE
    // ==========================================

    List<Subscription>
    findByVenuePlan_Venue_VenueId(
            Long venueId);

    List<Subscription>
    findByVenuePlan_Venue_VenueIdOrderByCreatedAtDesc(
            Long venueId);

    List<Subscription>
    findByVenuePlan_Venue_VenueIdAndSubscriptionStatus(
            Long venueId,
            String subscriptionStatus);

    List<Subscription>
    findByCustomer_CustomerIdAndVenuePlan_Venue_VenueId(
            Long customerId,
            Long venueId);

    // ==========================================
    // SUBSCRIPTIONS BY VENUE OWNER
    // ==========================================

    List<Subscription>
    findByVenuePlan_Venue_VenueOwner_OwnerId(
            Long ownerId);

    List<Subscription>
    findByVenuePlan_Venue_VenueOwner_OwnerIdOrderByCreatedAtDesc(
            Long ownerId);

    Optional<Subscription>
    findBySubscriptionIdAndVenuePlan_Venue_VenueOwner_OwnerId(
            Long subscriptionId,
            Long ownerId);

    // ==========================================
    // SUBSCRIPTIONS BY BILLING CYCLE
    // ==========================================

    List<Subscription>
    findByBillingCycle(
            String billingCycle);

    List<Subscription>
    findByCustomer_CustomerIdAndBillingCycle(
            Long customerId,
            String billingCycle);

    // ==========================================
    // ACTIVE CUSTOMER MEMBERSHIP CANDIDATES
    // Final payment and snapshot validation
    // must be performed in the service layer.
    // ==========================================

    @Query("""
            SELECT s
            FROM Subscription s
            WHERE s.customer.customerId = :customerId
            AND s.subscriptionStatus = 'ACTIVE'
            AND s.activatedAt IS NOT NULL
            AND s.cancelledAt IS NULL
            AND s.startDate <= :currentDate
            AND s.endDate > :currentDate
            ORDER BY s.endDate ASC
            """)
    List<Subscription> findActiveCustomerSubscriptions(
            @Param("customerId") Long customerId,
            @Param("currentDate") LocalDate currentDate);

    // ==========================================
    // ACTIVE PLATFORM MEMBERSHIP CANDIDATES
    // ==========================================

    @Query("""
            SELECT s
            FROM Subscription s
            WHERE s.customer.customerId = :customerId
            AND s.platformPlan IS NOT NULL
            AND s.venuePlan IS NULL
            AND s.subscriptionStatus = 'ACTIVE'
            AND s.activatedAt IS NOT NULL
            AND s.cancelledAt IS NULL
            AND s.startDate <= :currentDate
            AND s.endDate > :currentDate
            ORDER BY s.endDate ASC
            """)
    List<Subscription> findActivePlatformSubscriptions(
            @Param("customerId") Long customerId,
            @Param("currentDate") LocalDate currentDate);

    // ==========================================
    // ACTIVE VENUE MEMBERSHIP CANDIDATES
    // ==========================================

    @Query("""
            SELECT s
            FROM Subscription s
            WHERE s.customer.customerId = :customerId
            AND s.platformPlan IS NULL
            AND s.venuePlan.venue.venueId = :venueId
            AND s.subscriptionStatus = 'ACTIVE'
            AND s.activatedAt IS NOT NULL
            AND s.cancelledAt IS NULL
            AND s.startDate <= :currentDate
            AND s.endDate > :currentDate
            ORDER BY s.endDate ASC
            """)
    List<Subscription> findActiveVenueSubscriptions(
            @Param("customerId") Long customerId,
            @Param("venueId") Long venueId,
            @Param("currentDate") LocalDate currentDate);

    // ==========================================
    // MEMBERSHIP DISCOUNT CANDIDATES
    // Platform and venue memberships applicable
    // to the selected venue.
    // ==========================================

    @Query("""
            SELECT s
            FROM Subscription s
            LEFT JOIN s.venuePlan vp
            WHERE s.customer.customerId = :customerId
            AND s.subscriptionStatus = 'ACTIVE'
            AND s.activatedAt IS NOT NULL
            AND s.cancelledAt IS NULL
            AND s.startDate <= :currentDate
            AND s.endDate > :currentDate
            AND (
                (
                    s.platformPlan IS NOT NULL
                    AND s.venuePlan IS NULL
                )
                OR
                (
                    s.platformPlan IS NULL
                    AND vp.venue.venueId = :venueId
                )
            )
            """)
    List<Subscription> findEligibleMembershipCandidates(
            @Param("customerId") Long customerId,
            @Param("venueId") Long venueId,
            @Param("currentDate") LocalDate currentDate);

    // ==========================================
    // PLATFORM MEMBERSHIP OVERLAP CHECK
    // Includes future paid membership periods
    // and pending purchases with valid deadlines.
    // ==========================================

    @Query("""
            SELECT s
            FROM Subscription s
            WHERE s.customer.customerId = :customerId
            AND s.platformPlan IS NOT NULL
            AND s.startDate < :requestedEndDate
            AND s.endDate > :requestedStartDate
            AND (
                s.subscriptionStatus = 'ACTIVE'
                OR (
                    s.subscriptionStatus = 'PENDING'
                    AND (
                        s.expiryTime IS NULL
                        OR s.expiryTime > :currentTime
                    )
                )
            )
            """)
    List<Subscription> findOverlappingPlatformSubscriptions(
            @Param("customerId") Long customerId,
            @Param("requestedStartDate") LocalDate requestedStartDate,
            @Param("requestedEndDate") LocalDate requestedEndDate,
            @Param("currentTime") LocalDateTime currentTime);

    // ==========================================
    // VENUE MEMBERSHIP OVERLAP CHECK
    // ==========================================

    @Query("""
            SELECT s
            FROM Subscription s
            WHERE s.customer.customerId = :customerId
            AND s.venuePlan.venue.venueId = :venueId
            AND s.startDate < :requestedEndDate
            AND s.endDate > :requestedStartDate
            AND (
                s.subscriptionStatus = 'ACTIVE'
                OR (
                    s.subscriptionStatus = 'PENDING'
                    AND (
                        s.expiryTime IS NULL
                        OR s.expiryTime > :currentTime
                    )
                )
            )
            """)
    List<Subscription> findOverlappingVenueSubscriptions(
            @Param("customerId") Long customerId,
            @Param("venueId") Long venueId,
            @Param("requestedStartDate") LocalDate requestedStartDate,
            @Param("requestedEndDate") LocalDate requestedEndDate,
            @Param("currentTime") LocalDateTime currentTime);

    // ==========================================
    // PENDING SUBSCRIPTIONS
    // ==========================================

    @Query("""
            SELECT s
            FROM Subscription s
            WHERE s.customer.customerId = :customerId
            AND s.subscriptionStatus = 'PENDING'
            AND s.expiryTime > :currentTime
            AND s.activatedAt IS NULL
            AND s.cancelledAt IS NULL
            ORDER BY s.createdAt DESC
            """)
    List<Subscription> findPendingCustomerSubscriptions(
            @Param("customerId") Long customerId,
            @Param("currentTime") LocalDateTime currentTime);

    // ==========================================
    // EXPIRED PENDING SUBSCRIPTION IDS
    // Used by the scheduled expiry service.
    // ==========================================

    @Query("""
            SELECT s.subscriptionId
            FROM Subscription s
            WHERE s.subscriptionStatus = 'PENDING'
            AND s.expiryTime IS NOT NULL
            AND s.expiryTime <= :currentTime
            ORDER BY s.subscriptionId ASC
            """)
    List<Long> findExpiredPendingSubscriptionIds(
            @Param("currentTime") LocalDateTime currentTime);

    // ==========================================
    // EXPIRED ACTIVE SUBSCRIPTION IDS
    // End date is exclusive.
    // ==========================================

    @Query("""
            SELECT s.subscriptionId
            FROM Subscription s
            WHERE s.subscriptionStatus = 'ACTIVE'
            AND s.endDate <= :currentDate
            ORDER BY s.subscriptionId ASC
            """)
    List<Long> findExpiredActiveSubscriptionIds(
            @Param("currentDate") LocalDate currentDate);

    // ==========================================
    // MEMBERSHIPS EXPIRING SOON
    // Used for renewal reminders.
    // ==========================================

    @Query("""
            SELECT s
            FROM Subscription s
            WHERE s.subscriptionStatus = 'ACTIVE'
            AND s.activatedAt IS NOT NULL
            AND s.cancelledAt IS NULL
            AND s.startDate <= :currentDate
            AND s.endDate > :currentDate
            AND s.endDate <= :reminderDate
            ORDER BY s.endDate ASC
            """)
    List<Subscription> findSubscriptionsExpiringSoon(
            @Param("currentDate") LocalDate currentDate,
            @Param("reminderDate") LocalDate reminderDate);

    // ==========================================
    // CUSTOMER MEMBERSHIPS EXPIRING SOON
    // ==========================================

    @Query("""
            SELECT s
            FROM Subscription s
            WHERE s.customer.customerId = :customerId
            AND s.subscriptionStatus = 'ACTIVE'
            AND s.activatedAt IS NOT NULL
            AND s.cancelledAt IS NULL
            AND s.startDate <= :currentDate
            AND s.endDate > :currentDate
            AND s.endDate <= :reminderDate
            ORDER BY s.endDate ASC
            """)
    List<Subscription> findCustomerSubscriptionsExpiringSoon(
            @Param("customerId") Long customerId,
            @Param("currentDate") LocalDate currentDate,
            @Param("reminderDate") LocalDate reminderDate);

    // ==========================================
    // GLOBAL SUBSCRIPTION STATISTICS
    // Counts based on stored database status.
    // ==========================================

    long countBySubscriptionStatus(
            String subscriptionStatus);

    long countByBillingCycle(
            String billingCycle);

    long countByPlatformPlanIsNotNull();

    long countByVenuePlanIsNotNull();

    long countByPlatformPlanIsNotNullAndSubscriptionStatus(
            String subscriptionStatus);

    long countByVenuePlanIsNotNullAndSubscriptionStatus(
            String subscriptionStatus);

    // ==========================================
    // CUSTOMER SUBSCRIPTION STATISTICS
    // ==========================================

    long countByCustomer_CustomerId(
            Long customerId);

    long countByCustomer_CustomerIdAndSubscriptionStatus(
            Long customerId,
            String subscriptionStatus);

    long countByCustomer_CustomerIdAndPlatformPlanIsNotNull(
            Long customerId);

    long countByCustomer_CustomerIdAndVenuePlanIsNotNull(
            Long customerId);

    // ==========================================
    // PLATFORM PLAN STATISTICS
    // ==========================================

    long countByPlatformPlan_PlanId(
            Long planId);

    long countByPlatformPlan_PlanIdAndSubscriptionStatus(
            Long planId,
            String subscriptionStatus);

    boolean existsByPlatformPlan_PlanId(
            Long planId);

    // ==========================================
    // VENUE PLAN STATISTICS
    // ==========================================

    long countByVenuePlan_VenuePlanId(
            Long venuePlanId);

    long countByVenuePlan_VenuePlanIdAndSubscriptionStatus(
            Long venuePlanId,
            String subscriptionStatus);

    boolean existsByVenuePlan_VenuePlanId(
            Long venuePlanId);

    // ==========================================
    // VENUE MEMBERSHIP STATISTICS
    // ==========================================

    long countByVenuePlan_Venue_VenueId(
            Long venueId);

    long countByVenuePlan_Venue_VenueIdAndSubscriptionStatus(
            Long venueId,
            String subscriptionStatus);

    // ==========================================
    // VENUE OWNER STATISTICS
    // ==========================================

    long countByVenuePlan_Venue_VenueOwner_OwnerId(
            Long ownerId);

    long countByVenuePlan_Venue_VenueOwner_OwnerIdAndSubscriptionStatus(
            Long ownerId,
            String subscriptionStatus);

    // ==========================================
    // SUBSCRIPTION DATE RANGE
    // ==========================================

    List<Subscription>
    findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            LocalDateTime startTime,
            LocalDateTime endTime);

    List<Subscription>
    findByVenuePlan_Venue_VenueIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Long venueId,
            LocalDateTime startTime,
            LocalDateTime endTime);

    // ==========================================
    // DATABASE LOCKING
    // Must be called inside a transaction.
    // ==========================================

    @Query(
            value = """
                    SELECT *
                    FROM subscriptions
                    WHERE subscription_id = :subscriptionId
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<Subscription> findByIdForUpdate(
            @Param("subscriptionId") Long subscriptionId);
}
