package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.EquipmentMaintenance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface EquipmentMaintenanceRepository
        extends JpaRepository<EquipmentMaintenance, Long> {

    // ==========================================
    // EQUIPMENT MAINTENANCE HISTORY
    // ==========================================

    List<EquipmentMaintenance>
    findByEquipment_EquipmentId(
            Long equipmentId);

    List<EquipmentMaintenance>
    findByEquipment_EquipmentIdOrderByStartDateDesc(
            Long equipmentId);

    List<EquipmentMaintenance>
    findByEquipment_EquipmentIdAndMaintenanceStatus(
            Long equipmentId,
            String maintenanceStatus);

    // ==========================================
    // VENUE MAINTENANCE
    // ==========================================

    List<EquipmentMaintenance>
    findByEquipment_Venue_VenueId(
            Long venueId);

    List<EquipmentMaintenance>
    findByEquipment_Venue_VenueIdAndMaintenanceStatus(
            Long venueId,
            String maintenanceStatus);

    List<EquipmentMaintenance>
    findByEquipment_Venue_VenueIdOrderByStartDateDesc(
            Long venueId);

    // ==========================================
    // MAINTENANCE STATUS
    // ==========================================

    List<EquipmentMaintenance>
    findByMaintenanceStatus(
            String maintenanceStatus);

    List<EquipmentMaintenance>
    findByMaintenanceStatusOrderByStartDateAsc(
            String maintenanceStatus);

    List<EquipmentMaintenance>
    findAllByOrderByStartDateDesc();

    // ==========================================
    // MAINTENANCE TYPE
    // ==========================================

    List<EquipmentMaintenance>
    findByMaintenanceTypeIgnoreCase(
            String maintenanceType);

    List<EquipmentMaintenance>
    findByMaintenanceTypeContainingIgnoreCase(
            String maintenanceType);

    // ==========================================
    // TECHNICIAN SEARCH
    // ==========================================

    List<EquipmentMaintenance>
    findByTechnicianNameContainingIgnoreCase(
            String technicianName);

    // ==========================================
    // ACTIVE MAINTENANCE RECORDS
    // ==========================================

    @Query("""
            SELECT m
            FROM EquipmentMaintenance m
            WHERE m.equipment.equipmentId = :equipmentId
            AND UPPER(m.maintenanceStatus)
                NOT IN ('COMPLETED', 'CANCELLED')
            ORDER BY m.startDate ASC
            """)
    List<EquipmentMaintenance> findActiveMaintenance(
            @Param("equipmentId")
            Long equipmentId);

    // ==========================================
    // ACTIVE VENUE MAINTENANCE
    // ==========================================

    @Query("""
            SELECT m
            FROM EquipmentMaintenance m
            WHERE m.equipment.venue.venueId = :venueId
            AND UPPER(m.maintenanceStatus)
                NOT IN ('COMPLETED', 'CANCELLED')
            ORDER BY m.startDate ASC
            """)
    List<EquipmentMaintenance>
    findActiveMaintenanceByVenue(
            @Param("venueId")
            Long venueId);

    // ==========================================
    // UPCOMING SCHEDULED MAINTENANCE
    // ==========================================

    List<EquipmentMaintenance>
    findByMaintenanceStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(
            String maintenanceStatus,
            LocalDate currentDate);

    List<EquipmentMaintenance>
    findByEquipment_Venue_VenueIdAndMaintenanceStatusAndStartDateGreaterThanEqualOrderByStartDateAsc(
            Long venueId,
            String maintenanceStatus,
            LocalDate currentDate);

    // ==========================================
    // MAINTENANCE STATISTICS
    // ==========================================

    long countByMaintenanceStatus(
            String maintenanceStatus);

    long countByEquipment_EquipmentId(
            Long equipmentId);

    long countByEquipment_Venue_VenueId(
            Long venueId);

    long countByEquipment_EquipmentIdAndMaintenanceStatus(
            Long equipmentId,
            String maintenanceStatus);

    long countByEquipment_Venue_VenueIdAndMaintenanceStatus(
            Long venueId,
            String maintenanceStatus);

    // ==========================================
    // MAINTENANCE COST ANALYTICS
    // ==========================================

    @Query("""
            SELECT COALESCE(SUM(m.maintenanceCost), 0)
            FROM EquipmentMaintenance m
            WHERE UPPER(m.maintenanceStatus) = 'COMPLETED'
            """)
    BigDecimal getTotalMaintenanceCost();

    @Query("""
            SELECT COALESCE(SUM(m.maintenanceCost), 0)
            FROM EquipmentMaintenance m
            WHERE m.equipment.equipmentId = :equipmentId
            AND UPPER(m.maintenanceStatus) = 'COMPLETED'
            """)
    BigDecimal getTotalMaintenanceCostByEquipment(
            @Param("equipmentId")
            Long equipmentId);

    @Query("""
            SELECT COALESCE(SUM(m.maintenanceCost), 0)
            FROM EquipmentMaintenance m
            WHERE m.equipment.venue.venueId = :venueId
            AND UPPER(m.maintenanceStatus) = 'COMPLETED'
            """)
    BigDecimal getTotalMaintenanceCostByVenue(
            @Param("venueId")
            Long venueId);
}