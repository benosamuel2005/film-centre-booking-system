package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "equipment_maintenance")
public class EquipmentMaintenance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "maintenance_id")
    private Long maintenanceId;

    @ManyToOne
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Column(name = "maintenance_type", nullable = false)
    private String maintenanceType;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "maintenance_cost",
            precision = 10, scale = 2)
    private BigDecimal maintenanceCost;

    @Column(name = "maintenance_status", nullable = false)
    private String maintenanceStatus = "SCHEDULED";

    @Column(name = "technician_name")
    private String technicianName;

    // ==========================================
    // ADDITIONAL MAINTENANCE DETAILS
    // ==========================================

    @Column(name = "quantity")
    private Integer quantity;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt =
            LocalDateTime.now();

    @Column(name = "maintenance_notes", length = 2000)
    private String maintenanceNotes;

    // ==========================================
    // CONSTRUCTORS
    // ==========================================

    public EquipmentMaintenance() {
    }

    // Existing constructor preserved

    public EquipmentMaintenance(
            Equipment equipment,
            String maintenanceType,
            String description,
            LocalDate startDate,
            BigDecimal maintenanceCost,
            String technicianName) {

        this.equipment = equipment;
        this.maintenanceType = maintenanceType;
        this.description = description;
        this.startDate = startDate;
        this.maintenanceCost = maintenanceCost;
        this.technicianName = technicianName;
    }

    // Extended constructor

    public EquipmentMaintenance(
            Equipment equipment,
            String maintenanceType,
            String description,
            Integer quantity,
            LocalDateTime startTime,
            LocalDateTime endTime,
            BigDecimal maintenanceCost,
            String technicianName) {

        this.equipment = equipment;
        this.maintenanceType = maintenanceType;
        this.description = description;
        this.quantity = quantity;
        this.startTime = startTime;
        this.endTime = endTime;
        this.maintenanceCost = maintenanceCost;
        this.technicianName = technicianName;

        this.startDate = startTime != null
                ? startTime.toLocalDate()
                : null;

        this.endDate = endTime != null
                ? endTime.toLocalDate()
                : null;

        this.maintenanceStatus = "SCHEDULED";
        this.createdAt = LocalDateTime.now();
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getMaintenanceId() {
        return maintenanceId;
    }

    public void setMaintenanceId(Long maintenanceId) {
        this.maintenanceId = maintenanceId;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public void setEquipment(Equipment equipment) {
        this.equipment = equipment;
    }

    public String getMaintenanceType() {
        return maintenanceType;
    }

    public void setMaintenanceType(
            String maintenanceType) {

        this.maintenanceType = maintenanceType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;

        if (startDate == null) {
            this.startTime = null;
        } else if (startTime != null) {
            this.startTime = LocalDateTime.of(
                    startDate,
                    startTime.toLocalTime());
        }
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;

        if (endDate == null) {
            this.endTime = null;
        } else if (endTime != null) {
            this.endTime = LocalDateTime.of(
                    endDate,
                    endTime.toLocalTime());
        }
    }

    public BigDecimal getMaintenanceCost() {
        return maintenanceCost;
    }

    public void setMaintenanceCost(
            BigDecimal maintenanceCost) {

        this.maintenanceCost = maintenanceCost;
    }

    public String getMaintenanceStatus() {
        return maintenanceStatus;
    }

    public void setMaintenanceStatus(
            String maintenanceStatus) {

        this.maintenanceStatus = maintenanceStatus;
    }

    public String getTechnicianName() {
        return technicianName;
    }

    public void setTechnicianName(
            String technicianName) {

        this.technicianName = technicianName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(
            LocalDateTime startTime) {

        this.startTime = startTime;

        if (startTime != null) {
            this.startDate = startTime.toLocalDate();
        }
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(
            LocalDateTime endTime) {

        this.endTime = endTime;

        this.endDate = endTime != null
                ? endTime.toLocalDate()
                : null;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(
            LocalDateTime completedAt) {

        this.completedAt = completedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(
            LocalDateTime createdAt) {

        this.createdAt = createdAt;
    }

    public String getMaintenanceNotes() {
        return maintenanceNotes;
    }

    public void setMaintenanceNotes(
            String maintenanceNotes) {

        this.maintenanceNotes = maintenanceNotes;
    }

    // ==========================================
    // INITIALISE MAINTENANCE
    // ==========================================

    @PrePersist
    private void initialiseMaintenance() {

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }

        if (maintenanceStatus == null
                || maintenanceStatus.isBlank()) {

            maintenanceStatus = "SCHEDULED";
        }

        validateMaintenance();
    }

    // ==========================================
    // VALIDATE MAINTENANCE
    // ==========================================

    @PreUpdate
    private void validateMaintenance() {

        if (equipment == null) {

            throw new IllegalStateException(
                    "Equipment is required.");
        }

        if (maintenanceType == null
                || maintenanceType.isBlank()) {

            throw new IllegalStateException(
                    "Maintenance type is required.");
        }

        if (startTime != null) {
            startDate = startTime.toLocalDate();
        }

        if (endTime != null) {
            endDate = endTime.toLocalDate();
        }

        if (startDate == null) {

            throw new IllegalStateException(
                    "Maintenance start date is required.");
        }

        if (endDate != null
                && endDate.isBefore(startDate)) {

            throw new IllegalStateException(
                    "Maintenance end date cannot "
                            + "be before start date.");
        }

        LocalDateTime effectiveStart =
                getEffectiveStartTime();

        LocalDateTime effectiveEnd =
                getEffectiveEndTime();

        if (effectiveEnd != null
                && !effectiveEnd.isAfter(effectiveStart)) {

            throw new IllegalStateException(
                    "Maintenance end time must "
                            + "be after start time.");
        }

        if (quantity != null && quantity <= 0) {

            throw new IllegalStateException(
                    "Maintenance quantity must "
                            + "be greater than zero.");
        }

        if (quantity != null
                && equipment.getQuantity() != null
                && quantity > equipment.getQuantity()) {

            throw new IllegalStateException(
                    "Maintenance quantity cannot "
                            + "exceed equipment inventory.");
        }

        if (maintenanceCost != null
                && maintenanceCost.compareTo(
                BigDecimal.ZERO) < 0) {

            throw new IllegalStateException(
                    "Maintenance cost cannot be negative.");
        }

        if (maintenanceNotes != null
                && maintenanceNotes.length() > 2000) {

            throw new IllegalStateException(
                    "Maintenance notes cannot "
                            + "exceed 2000 characters.");
        }

        if (completedAt != null
                && completedAt.isBefore(effectiveStart)) {

            throw new IllegalStateException(
                    "Completion time cannot "
                            + "be before maintenance starts.");
        }
    }

    // ==========================================
    // BACKWARD COMPATIBILITY SUPPORT
    // ==========================================

    @Transient
    public LocalDateTime getEffectiveStartTime() {

        if (startTime != null) {
            return startTime;
        }

        return startDate != null
                ? startDate.atStartOfDay()
                : null;
    }

    @Transient
    public LocalDateTime getEffectiveEndTime() {

        if (endTime != null) {
            return endTime;
        }

        // Legacy date-only maintenance includes
        // the entire final maintenance day.

        return endDate != null
                ? endDate.plusDays(1).atStartOfDay()
                : null;
    }

    @Transient
    public int getEffectiveQuantity() {

        if (quantity != null) {
            return quantity;
        }

        // Legacy maintenance records without
        // a quantity block the entire inventory.

        if (equipment != null
                && equipment.getQuantity() != null) {

            return equipment.getQuantity();
        }

        return 0;
    }

    // ==========================================
    // MAINTENANCE STATUS SUPPORT
    // ==========================================

    @Transient
    public boolean isScheduled() {

        return "SCHEDULED".equals(
                maintenanceStatus);
    }

    @Transient
    public boolean isInProgress() {

        return "IN_PROGRESS".equals(
                maintenanceStatus);
    }

    @Transient
    public boolean isCompleted() {

        return "COMPLETED".equals(
                maintenanceStatus);
    }

    @Transient
    public boolean isCancelled() {

        return "CANCELLED".equals(
                maintenanceStatus);
    }

    @Transient
    public boolean isOverdue() {

        LocalDateTime effectiveEnd =
                getEffectiveEndTime();

        return isInProgress()
                && effectiveEnd != null
                && !LocalDateTime.now()
                .isBefore(effectiveEnd);
    }

    // ==========================================
    // EQUIPMENT AVAILABILITY SUPPORT
    // ==========================================

    @Transient
    public boolean blocksAvailability(
            LocalDateTime requestedStart,
            LocalDateTime requestedEnd) {

        if (requestedStart == null
                || requestedEnd == null
                || !requestedEnd.isAfter(requestedStart)) {

            throw new IllegalArgumentException(
                    "Invalid requested rental period.");
        }

        if (isCompleted() || isCancelled()) {
            return false;
        }

        LocalDateTime effectiveStart =
                getEffectiveStartTime();

        LocalDateTime effectiveEnd =
                getEffectiveEndTime();

        if (effectiveStart == null) {

            // Invalid maintenance data:
            // conservatively block availability.

            return true;
        }

        if (isInProgress()) {

            // Equipment remains unavailable
            // until maintenance is completed.

            return effectiveStart.isBefore(requestedEnd);
        }

        return effectiveStart.isBefore(requestedEnd)
                && (effectiveEnd == null
                || effectiveEnd.isAfter(requestedStart));
    }
}