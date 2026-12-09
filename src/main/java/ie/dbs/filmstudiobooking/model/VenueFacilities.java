
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;

@Entity
@Table(name = "venue_facilities")
public class VenueFacilities {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "facility_id")
    private Long facilityId;

    @ManyToOne
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column(name = "facility_name", nullable = false)
    private String facilityName;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "is_available", nullable = false)
    private Boolean available = true;

    public VenueFacilities() {
    }

    public VenueFacilities(Venue venue,
                           String facilityName,
                           String description,
                           Boolean available) {
        this.venue = venue;
        this.facilityName = facilityName;
        this.description = description;
        this.available = available;
    }

    public Long getFacilityId() {
        return facilityId;
    }

    public void setFacilityId(Long facilityId) {
        this.facilityId = facilityId;
    }

    public Venue getVenue() {
        return venue;
    }

    public void setVenue(Venue venue) {
        this.venue = venue;
    }

    public String getFacilityName() {
        return facilityName;
    }

    public void setFacilityName(String facilityName) {
        this.facilityName = facilityName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Boolean getAvailable() {
        return available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }
}
