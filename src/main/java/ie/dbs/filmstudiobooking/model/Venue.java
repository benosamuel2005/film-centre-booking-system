package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;

@Entity
@Table(name = "venues")
public class Venue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "venue_id")
    private Long venueId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "address", nullable = false)
    private String address;

    // Venue image
    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    // Many venues can belong to one owner
    @ManyToOne
    @JoinColumn(name = "owner_id")
    private VenueOwner venueOwner;

    // Default constructor
    public Venue() {
    }

    // Existing constructor
    public Venue(String name, String address) {
        this.name = name;
        this.address = address;
    }

    // Constructor with owner
    public Venue(String name, String address,
                 VenueOwner venueOwner) {
        this.name = name;
        this.address = address;
        this.venueOwner = venueOwner;
    }

    // Constructor with owner and image
    public Venue(String name, String address,
                 VenueOwner venueOwner, String imageUrl) {
        this.name = name;
        this.address = address;
        this.venueOwner = venueOwner;
        this.imageUrl = imageUrl;
    }

    // Getters and Setters

    public Long getVenueId() {
        return venueId;
    }

    public void setVenueId(Long venueId) {
        this.venueId = venueId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public VenueOwner getVenueOwner() {
        return venueOwner;
    }

    public void setVenueOwner(VenueOwner venueOwner) {
        this.venueOwner = venueOwner;
    }
}