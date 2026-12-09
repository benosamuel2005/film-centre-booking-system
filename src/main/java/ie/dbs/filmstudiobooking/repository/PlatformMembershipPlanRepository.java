
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.PlatformMembershipPlan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface PlatformMembershipPlanRepository
        extends JpaRepository<PlatformMembershipPlan, Long> {

    // ==========================================
    // ALL MEMBERSHIP PLANS
    // ==========================================

    List<PlatformMembershipPlan>
    findAllByOrderByPlanNameAsc();

    List<PlatformMembershipPlan>
    findAllByOrderByMonthlyPriceAsc();

    // ==========================================
    // ACTIVE MEMBERSHIP PLANS
    // ==========================================

    List<PlatformMembershipPlan>
    findByActiveTrue();

    List<PlatformMembershipPlan>
    findByActiveTrueOrderByMonthlyPriceAsc();

    List<PlatformMembershipPlan>
    findByActiveTrueOrderByPlanNameAsc();

    // ==========================================
    // INACTIVE MEMBERSHIP PLANS
    // ==========================================

    List<PlatformMembershipPlan>
    findByActiveFalse();

    List<PlatformMembershipPlan>
    findByActiveFalseOrderByPlanNameAsc();

    // ==========================================
    // FIND MEMBERSHIP PLAN BY ID AND STATUS
    // ==========================================

    Optional<PlatformMembershipPlan>
    findByPlanIdAndActiveTrue(Long planId);

    // ==========================================
    // SEARCH MEMBERSHIP PLANS
    // ==========================================

    List<PlatformMembershipPlan>
    findByPlanNameIgnoreCase(String planName);

    List<PlatformMembershipPlan>
    findByPlanNameContainingIgnoreCase(
            String planName);

    List<PlatformMembershipPlan>
    findByActiveTrueAndPlanNameContainingIgnoreCase(
            String planName);

    // ==========================================
    // DUPLICATE PLAN VALIDATION
    // ==========================================

    boolean existsByPlanNameIgnoreCase(
            String planName);

    boolean existsByPlanNameIgnoreCaseAndPlanIdNot(
            String planName,
            Long planId);

    // ==========================================
    // MEMBERSHIP PRICE FILTERS
    // ==========================================

    List<PlatformMembershipPlan>
    findByActiveTrueAndMonthlyPriceLessThanEqualOrderByMonthlyPriceAsc(
            BigDecimal maximumPrice);

    List<PlatformMembershipPlan>
    findByActiveTrueAndAnnualPriceLessThanEqualOrderByAnnualPriceAsc(
            BigDecimal maximumPrice);

    // ==========================================
    // PURCHASABLE MEMBERSHIP PLANS
    // ==========================================

    @Query("""
            SELECT p
            FROM PlatformMembershipPlan p
            WHERE p.active = true
            AND p.monthlyPrice > 0
            AND p.durationMonths > 0
            AND (
                p.durationMonths = 1
                OR p.annualPrice > 0
            )
            ORDER BY p.monthlyPrice ASC
            """)
    List<PlatformMembershipPlan>
    findPurchasablePlans();

    // ==========================================
    // MONTHLY MEMBERSHIP PLANS
    // ==========================================

    @Query("""
            SELECT p
            FROM PlatformMembershipPlan p
            WHERE p.active = true
            AND p.monthlyPrice > 0
            AND p.durationMonths = 1
            ORDER BY p.monthlyPrice ASC
            """)
    List<PlatformMembershipPlan>
    findAvailableMonthlyPlans();

    // ==========================================
    // ANNUAL MEMBERSHIP PLANS
    // ==========================================

    @Query("""
            SELECT p
            FROM PlatformMembershipPlan p
            WHERE p.active = true
            AND p.monthlyPrice > 0
            AND p.durationMonths > 0
            AND p.annualPrice IS NOT NULL
            AND p.annualPrice > 0
            ORDER BY p.annualPrice ASC
            """)
    List<PlatformMembershipPlan>
    findAvailableAnnualPlans();

    // ==========================================
    // MEMBERSHIP PLAN STATISTICS
    // ==========================================

    long countByActiveTrue();

    long countByActiveFalse();

    long countByActiveTrueAndDurationMonths(
            Integer durationMonths);

    @Query("""
            SELECT COUNT(p)
            FROM PlatformMembershipPlan p
            WHERE p.active = true
            AND p.monthlyPrice > 0
            AND p.durationMonths > 0
            AND p.annualPrice > 0
            """)
    long countAvailableAnnualPlans();

    // ==========================================
    // DATABASE LOCKING
    // ==========================================

    @Query(
            value = """
                    SELECT *
                    FROM platform_membership_plans
                    WHERE plan_id = :planId
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<PlatformMembershipPlan> findByIdForUpdate(
            @Param("planId") Long planId);
}
