package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.Equipment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface EquipmentRepository
        extends JpaRepository<Equipment, Long> {

    // ==========================================
    // EQUIPMENT AVAILABILITY
    // ==========================================

    List<Equipment> findByAvailableTrue();

    List<Equipment> findByAvailableFalse();

    List<Equipment>
    findByAvailableTrueAndQuantityGreaterThan(
            Integer quantity);

    // ==========================================
    // EQUIPMENT CATEGORY
    // ==========================================

    List<Equipment>
    findByEquipmentCategory_CategoryId(
            Long categoryId);

    List<Equipment>
    findByEquipmentCategory_CategoryIdAndAvailableTrue(
            Long categoryId);

    // ==========================================
    // VENUE EQUIPMENT
    // ==========================================

    List<Equipment>
    findByVenue_VenueId(Long venueId);

    List<Equipment>
    findByVenue_VenueIdAndAvailableTrue(
            Long venueId);

    List<Equipment>
    findByVenue_VenueIdAndEquipmentCategory_CategoryId(
            Long venueId,
            Long categoryId);

    // ==========================================
    // EQUIPMENT SEARCH
    // ==========================================

    List<Equipment>
    findByEquipmentNameContainingIgnoreCase(
            String equipmentName);

    List<Equipment>
    findByBrandContainingIgnoreCase(
            String brand);

    List<Equipment>
    findByModelNumberContainingIgnoreCase(
            String modelNumber);

    List<Equipment>
    findByEquipmentNameContainingIgnoreCaseOrBrandContainingIgnoreCaseOrModelNumberContainingIgnoreCase(
            String equipmentName,
            String brand,
            String modelNumber);

    // ==========================================
    // PRICE FILTERING
    // ==========================================

    List<Equipment>
    findByAvailableTrueAndHourlyRateLessThanEqual(
            BigDecimal maximumPrice);

    List<Equipment>
    findByAvailableTrueAndDailyRateLessThanEqual(
            BigDecimal maximumPrice);

    // ==========================================
    // INVENTORY FILTERING
    // ==========================================

    List<Equipment>
    findByAvailableTrueAndQuantityGreaterThanEqual(
            Integer quantity);

    // ==========================================
    // RENTABLE EQUIPMENT CATALOGUE
    // ==========================================

    @Query("""
            SELECT e
            FROM Equipment e
            WHERE e.available = true
            AND e.quantity > 0
            AND e.hourlyRate > 0
            AND e.equipmentCategory.active = true
            ORDER BY e.equipmentName ASC
            """)
    List<Equipment> findRentableEquipment();

    // ==========================================
    // EQUIPMENT DATABASE LOCKING
    // ==========================================

    @Query(value = """
            SELECT *
            FROM equipment
            WHERE equipment_id = :equipmentId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<Equipment> findByIdForUpdate(
            @Param("equipmentId") Long equipmentId);

    // ==========================================
    // SAMPLE DATA DUPLICATE PREVENTION
    // ==========================================

    boolean
    existsByVenue_VenueIdAndEquipmentNameIgnoreCase(
            Long venueId,
            String equipmentName);

    // ==========================================
    // EQUIPMENT STATISTICS
    // ==========================================

    long countByAvailableTrue();

    long countByAvailableFalse();

    long countByVenue_VenueId(
            Long venueId);

    long countByEquipmentCategory_CategoryId(
            Long categoryId);

    @Query("""
            SELECT COALESCE(SUM(e.quantity), 0)
            FROM Equipment e
            """)
    Long getTotalInventoryQuantity();

    @Query("""
            SELECT COALESCE(SUM(e.quantity), 0)
            FROM Equipment e
            WHERE e.venue.venueId = :venueId
            """)
    Long getTotalInventoryQuantityByVenue(
            @Param("venueId") Long venueId);
}