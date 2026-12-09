package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.VenueOpeningHours;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

@Repository
public interface VenueOpeningHoursRepository
        extends JpaRepository<VenueOpeningHours, Long> {

    // Find all opening hours for a venue

    List<VenueOpeningHours> findByVenue_VenueId(
            Long venueId
    );

    // Find opening hours for a specific weekday

    Optional<VenueOpeningHours> findByVenue_VenueIdAndDayOfWeek(
            Long venueId,
            DayOfWeek dayOfWeek
    );

    // Find operating days

    List<VenueOpeningHours> findByVenue_VenueIdAndClosedFalse(
            Long venueId
    );

    // Find closed days

    List<VenueOpeningHours> findByVenue_VenueIdAndClosedTrue(
            Long venueId
    );

    // Check whether opening hours exist

    boolean existsByVenue_VenueIdAndDayOfWeek(
            Long venueId,
            DayOfWeek dayOfWeek
    );

    // Count operating days

    long countByVenue_VenueIdAndClosedFalse(
            Long venueId
    );
}