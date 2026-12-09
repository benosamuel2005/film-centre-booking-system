
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.VenueMembershipPlan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface VenueMembershipPlanRepository
        extends JpaRepository<VenueMembershipPlan, Long> {

    // ==========================================
    // ALL VENUE MEMBERSHIP PLANS
    // ==========================================

    List<VenueMembershipPlan>
    findAllByOrderByPlanNameAsc();

    List<VenueMembershipPlan>
    findAllByOrderByMonthlyPriceAsc();

    // ==========================================
    // ACTIVE MEMBERSHIP PLANS
    // ==========================================

    List<VenueMembershipPlan>
    findByActiveTrue();

    List<VenueMembershipPlan>
    findByActiveTrueOrderByMonthlyPriceAsc();

    List<VenueMembershipPlan>
    findByActiveTrueOrderByPlanNameAsc();

    // ==========================================
    // INACTIVE MEMBERSHIP PLANS
    // ==========================================

    List<VenueMembershipPlan>
    findByActiveFalse();

    List<VenueMembershipPlan>
    findByActiveFalseOrderByPlanNameAsc();

    // ==========================================
    // MEMBERSHIP PLANS BY VENUE
    // ==========================================

    List<VenueMembershipPlan>
    findByVenue_VenueId(Long venueId);

    List<VenueMembershipPlan>
    findByVenue_VenueIdOrderByPlanNameAsc(
            Long venueId);

    List<VenueMembershipPlan>
    findByVenue_VenueIdOrderByMonthlyPriceAsc(
            Long venueId);

    // ==========================================
    // ACTIVE MEMBERSHIP PLANS BY VENUE
    // ==========================================

    List<VenueMembershipPlan>
    findByVenue_VenueIdAndActiveTrue(
            Long venueId);

    List<VenueMembershipPlan>
    findByVenue_VenueIdAndActiveTrueOrderByMonthlyPriceAsc(
            Long venueId);

    List<VenueMembershipPlan>
    findByVenue_VenueIdAndActiveTrueOrderByPlanNameAsc(
            Long venueId);

    // ==========================================
    // INACTIVE MEMBERSHIP PLANS BY VENUE
    // ==========================================

    List<VenueMembershipPlan>
    findByVenue_VenueIdAndActiveFalse(
            Long venueId);

    // ==========================================
    // FIND MEMBERSHIP PLAN BY ID
    // ==========================================

    Optional<VenueMembershipPlan>
    findByVenuePlanIdAndActiveTrue(
            Long venuePlanId);

    Optional<VenueMembershipPlan>
    findByVenuePlanIdAndVenue_VenueId(
            Long venuePlanId,
            Long venueId);

    Optional<VenueMembershipPlan>
    findByVenuePlanIdAndVenue_VenueIdAndActiveTrue(
            Long venuePlanId,
            Long venueId);

    // ==========================================
    // MEMBERSHIP PLANS BY VENUE OWNER
    // ==========================================

    List<VenueMembershipPlan>
    findByVenue_VenueOwner_OwnerId(
            Long ownerId);

    List<VenueMembershipPlan>
    findByVenue_VenueOwner_OwnerIdOrderByPlanNameAsc(
            Long ownerId);

    List<VenueMembershipPlan>
    findByVenue_VenueOwner_OwnerIdAndActiveTrue(
            Long ownerId);

    Optional<VenueMembershipPlan>
    findByVenuePlanIdAndVenue_VenueOwner_OwnerId(
            Long venuePlanId,
            Long ownerId);

    boolean existsByVenuePlanIdAndVenue_VenueOwner_OwnerId(
            Long venuePlanId,
            Long ownerId);

    // ==========================================
    // SEARCH MEMBERSHIP PLANS
    // ==========================================

    List<VenueMembershipPlan>
    findByPlanNameIgnoreCase(
            String planName);

    List<VenueMembershipPlan>
    findByPlanNameContainingIgnoreCase(
            String planName);

    List<VenueMembershipPlan>
    findByActiveTrueAndPlanNameContainingIgnoreCase(
            String planName);

    List<VenueMembershipPlan>
    findByVenue_VenueIdAndPlanNameContainingIgnoreCase(
            Long venueId,
            String planName);

    List<VenueMembershipPlan>
    findByVenue_VenueIdAndActiveTrueAndPlanNameContainingIgnoreCase(
            Long venueId,
            String planName);

    // ==========================================
    // DUPLICATE PLAN VALIDATION
    // ==========================================

    boolean existsByVenue_VenueIdAndPlanNameIgnoreCase(
            Long venueId,
            String planName);

    boolean existsByVenue_VenueIdAndPlanNameIgnoreCaseAndVenuePlanIdNot(
            Long venueId,
            String planName,
            Long venuePlanId);

    // ==========================================
    // MEMBERSHIP PRICE FILTERS
    // ==========================================

    List<VenueMembershipPlan>
    findByActiveTrueAndMonthlyPriceLessThanEqualOrderByMonthlyPriceAsc(
            BigDecimal maximumPrice);

    List<VenueMembershipPlan>
    findByActiveTrueAndAnnualPriceLessThanEqualOrderByAnnualPriceAsc(
            BigDecimal maximumPrice);

    List<VenueMembershipPlan>
    findByVenue_VenueIdAndActiveTrueAndMonthlyPriceLessThanEqualOrderByMonthlyPriceAsc(
            Long venueId,
            BigDecimal maximumPrice);

    List<VenueMembershipPlan>
    findByVenue_VenueIdAndActiveTrueAndAnnualPriceLessThanEqualOrderByAnnualPriceAsc(
            Long venueId,
            BigDecimal maximumPrice);

    // ==========================================
    // ALL PURCHASABLE VENUE MEMBERSHIP PLANS
    // ==========================================

    @Query("""
            SELECT p
            FROM VenueMembershipPlan p
            WHERE p.active = true
            AND p.venue IS NOT NULL
            AND p.monthlyPrice > 0
            AND p.durationMonths > 0
            AND (
                p.durationMonths = 1
                OR p.annualPrice > 0
            )
            ORDER BY p.monthlyPrice ASC
            """)
    List<VenueMembershipPlan>
    findPurchasablePlans();

    // ==========================================
    // PURCHASABLE MEMBERSHIP PLANS BY VENUE
    // ==========================================

    @Query("""
            SELECT p
            FROM VenueMembershipPlan p
            WHERE p.venue.venueId = :venueId
            AND p.active = true
            AND p.monthlyPrice > 0
            AND p.durationMonths > 0
            AND (
                p.durationMonths = 1
                OR p.annualPrice > 0
            )
            ORDER BY p.monthlyPrice ASC
            """)
    List<VenueMembershipPlan>
    findPurchasablePlansByVenue(
            @Param("venueId") Long venueId);

    // ==========================================
    // AVAILABLE MONTHLY MEMBERSHIP PLANS
    // ==========================================

    @Query("""
            SELECT p
            FROM VenueMembershipPlan p
            WHERE p.active = true
            AND p.venue IS NOT NULL
            AND p.monthlyPrice > 0
            AND p.durationMonths = 1
            ORDER BY p.monthlyPrice ASC
            """)
    List<VenueMembershipPlan>
    findAvailableMonthlyPlans();

    // ==========================================
    // MONTHLY MEMBERSHIP PLANS BY VENUE
    // ==========================================

    @Query("""
            SELECT p
            FROM VenueMembershipPlan p
            WHERE p.venue.venueId = :venueId
            AND p.active = true
            AND p.monthlyPrice > 0
            AND p.durationMonths = 1
            ORDER BY p.monthlyPrice ASC
            """)
    List<VenueMembershipPlan>
    findAvailableMonthlyPlansByVenue(
            @Param("venueId") Long venueId);

    // ==========================================
    // AVAILABLE ANNUAL MEMBERSHIP PLANS
    // ==========================================

    @Query("""
            SELECT p
            FROM VenueMembershipPlan p
            WHERE p.active = true
            AND p.venue IS NOT NULL
            AND p.monthlyPrice > 0
            AND p.durationMonths > 0
            AND p.annualPrice IS NOT NULL
            AND p.annualPrice > 0
            ORDER BY p.annualPrice ASC
            """)
    List<VenueMembershipPlan>
    findAvailableAnnualPlans();

    // ==========================================
    // ANNUAL MEMBERSHIP PLANS BY VENUE
    // ==========================================

    @Query("""
            SELECT p
            FROM VenueMembershipPlan p
            WHERE p.venue.venueId = :venueId
            AND p.active = true
            AND p.monthlyPrice > 0
            AND p.durationMonths > 0
            AND p.annualPrice IS NOT NULL
            AND p.annualPrice > 0
            ORDER BY p.annualPrice ASC
            """)
    List<VenueMembershipPlan>
    findAvailableAnnualPlansByVenue(
            @Param("venueId") Long venueId);

    // ==========================================
    // GLOBAL MEMBERSHIP PLAN STATISTICS
    // ==========================================

    long countByActiveTrue();

    long countByActiveFalse();

    long countByActiveTrueAndDurationMonths(
            Integer durationMonths);

    // ==========================================
    // MEMBERSHIP PLAN STATISTICS BY VENUE
    // ==========================================

    long countByVenue_VenueId(
            Long venueId);

    long countByVenue_VenueIdAndActiveTrue(
            Long venueId);

    long countByVenue_VenueIdAndActiveFalse(
            Long venueId);

    // ==========================================
    // MEMBERSHIP PLAN STATISTICS BY OWNER
    // ==========================================

    long countByVenue_VenueOwner_OwnerId(
            Long ownerId);

    long countByVenue_VenueOwner_OwnerIdAndActiveTrue(
            Long ownerId);

    long countByVenue_VenueOwner_OwnerIdAndActiveFalse(
            Long ownerId);

    // ==========================================
    // ANNUAL MEMBERSHIP PLAN STATISTICS
    // ==========================================

    @Query("""
            SELECT COUNT(p)
            FROM VenueMembershipPlan p
            WHERE p.active = true
            AND p.venue IS NOT NULL
            AND p.monthlyPrice > 0
            AND p.durationMonths > 0
            AND p.annualPrice > 0
            """)
    long countAvailableAnnualPlans();

    @Query("""
            SELECT COUNT(p)
            FROM VenueMembershipPlan p
            WHERE p.venue.venueId = :venueId
            AND p.active = true
            AND p.monthlyPrice > 0
            AND p.durationMonths > 0
            AND p.annualPrice > 0
            """)
    long countAvailableAnnualPlansByVenue(
            @Param("venueId") Long venueId);

    // ==========================================
    // DATABASE LOCKING
    // ==========================================

    @Query(
            value = """
                    SELECT *
                    FROM venue_membership_plans
                    WHERE venue_plan_id = :venuePlanId
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<VenueMembershipPlan> findByIdForUpdate(
            @Param("venuePlanId") Long venuePlanId);
}
