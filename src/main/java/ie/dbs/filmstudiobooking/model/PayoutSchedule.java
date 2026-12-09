
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.time.DayOfWeek;
import java.time.LocalDate;

@Entity
@Table(name = "payout_schedules")
public class PayoutSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "schedule_id")
    private Long scheduleId;

    @ManyToOne
    @JoinColumn(name = "owner_id", nullable = false)
    private VenueOwner venueOwner;

    @ManyToOne
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Enumerated(EnumType.STRING)
    @Column(name = "payout_day", nullable = false)
    private DayOfWeek payoutDay = DayOfWeek.FRIDAY;

    @Column(name = "payout_frequency", nullable = false)
    private String payoutFrequency = "WEEKLY";

    @Column(name = "next_payout_date", nullable = false)
    private LocalDate nextPayoutDate;

    @Column(name = "last_payout_date")
    private LocalDate lastPayoutDate;

    @Column(name = "minimum_payout_amount",
            precision = 10, scale = 2)
    private java.math.BigDecimal minimumPayoutAmount;

    @Column(name = "schedule_status", nullable = false)
    private String scheduleStatus = "ACTIVE";

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    public PayoutSchedule() {
    }

    public PayoutSchedule(
            VenueOwner venueOwner,
            Venue venue,
            DayOfWeek payoutDay,
            LocalDate nextPayoutDate,
            java.math.BigDecimal minimumPayoutAmount) {

        this.venueOwner = venueOwner;
        this.venue = venue;
        this.payoutDay = payoutDay;
        this.nextPayoutDate = nextPayoutDate;
        this.minimumPayoutAmount = minimumPayoutAmount;
    }

    public Long getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(Long scheduleId) {
        this.scheduleId = scheduleId;
    }

    public VenueOwner getVenueOwner() {
        return venueOwner;
    }

    public void setVenueOwner(VenueOwner venueOwner) {
        this.venueOwner = venueOwner;
    }

    public Venue getVenue() {
        return venue;
    }

    public void setVenue(Venue venue) {
        this.venue = venue;
    }

    public DayOfWeek getPayoutDay() {
        return payoutDay;
    }

    public void setPayoutDay(DayOfWeek payoutDay) {
        this.payoutDay = payoutDay;
    }

    public String getPayoutFrequency() {
        return payoutFrequency;
    }

    public void setPayoutFrequency(String payoutFrequency) {
        this.payoutFrequency = payoutFrequency;
    }

    public LocalDate getNextPayoutDate() {
        return nextPayoutDate;
    }

    public void setNextPayoutDate(LocalDate nextPayoutDate) {
        this.nextPayoutDate = nextPayoutDate;
    }

    public LocalDate getLastPayoutDate() {
        return lastPayoutDate;
    }

    public void setLastPayoutDate(LocalDate lastPayoutDate) {
        this.lastPayoutDate = lastPayoutDate;
    }

    public java.math.BigDecimal getMinimumPayoutAmount() {
        return minimumPayoutAmount;
    }

    public void setMinimumPayoutAmount(
            java.math.BigDecimal minimumPayoutAmount) {
        this.minimumPayoutAmount = minimumPayoutAmount;
    }

    public String getScheduleStatus() {
        return scheduleStatus;
    }

    public void setScheduleStatus(String scheduleStatus) {
        this.scheduleStatus = scheduleStatus;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
