
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ratings")
public class Rating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rating_id")
    private Long ratingId;

    @ManyToOne
    @JoinColumn(name = "review_id", nullable = false, unique = true)
    private Review review;

    @Column(name = "overall_rating", nullable = false)
    private Integer overallRating;

    @Column(name = "service_rating")
    private Integer serviceRating;

    @Column(name = "facilities_rating")
    private Integer facilitiesRating;

    @Column(name = "value_rating")
    private Integer valueRating;

    @Column(name = "rating_date", nullable = false)
    private LocalDateTime ratingDate;

    public Rating() {
    }

    public Rating(Review review, Integer overallRating,
                  Integer serviceRating,
                  Integer facilitiesRating,
                  Integer valueRating) {
        this.review = review;
        this.overallRating = overallRating;
        this.serviceRating = serviceRating;
        this.facilitiesRating = facilitiesRating;
        this.valueRating = valueRating;
    }

    @PrePersist
    public void onCreate() {
        if (ratingDate == null) {
            ratingDate = LocalDateTime.now();
        }
    }

    public Long getRatingId() {
        return ratingId;
    }

    public void setRatingId(Long ratingId) {
        this.ratingId = ratingId;
    }

    public Review getReview() {
        return review;
    }

    public void setReview(Review review) {
        this.review = review;
    }

    public Integer getOverallRating() {
        return overallRating;
    }

    public void setOverallRating(Integer overallRating) {
        this.overallRating = overallRating;
    }

    public Integer getServiceRating() {
        return serviceRating;
    }

    public void setServiceRating(Integer serviceRating) {
        this.serviceRating = serviceRating;
    }

    public Integer getFacilitiesRating() {
        return facilitiesRating;
    }

    public void setFacilitiesRating(Integer facilitiesRating) {
        this.facilitiesRating = facilitiesRating;
    }

    public Integer getValueRating() {
        return valueRating;
    }

    public void setValueRating(Integer valueRating) {
        this.valueRating = valueRating;
    }

    public LocalDateTime getRatingDate() {
        return ratingDate;
    }

    public void setRatingDate(LocalDateTime ratingDate) {
        this.ratingDate = ratingDate;
    }
}
