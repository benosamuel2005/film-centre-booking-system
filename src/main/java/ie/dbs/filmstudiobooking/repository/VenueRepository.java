
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.Venue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VenueRepository
        extends JpaRepository<Venue, Long> {

    // ==========================================
    // VENUE OWNER MANAGEMENT
    // ==========================================

    List<Venue> findByVenueOwner_OwnerId(
            Long ownerId);

    List<Venue> findByVenueOwner_OwnerIdOrderByNameAsc(
            Long ownerId);

    Optional<Venue> findByVenueIdAndVenueOwner_OwnerId(
            Long venueId,
            Long ownerId);

    boolean existsByVenueIdAndVenueOwner_OwnerId(
            Long venueId,
            Long ownerId);

    // ==========================================
    // VENUE SEARCH
    // ==========================================

    List<Venue> findByNameContainingIgnoreCase(
            String name);

    List<Venue> findByAddressContainingIgnoreCase(
            String address);

    List<Venue> findByNameIgnoreCase(
            String name);

    // ==========================================
    // VENUE CATALOGUE
    // ==========================================

    List<Venue> findAllByOrderByNameAsc();

    List<Venue> findByVenueOwnerIsNull();

    List<Venue> findByVenueOwnerIsNotNull();

    // ==========================================
    // VENUE STATISTICS
    // ==========================================

    long countByVenueOwner_OwnerId(
            Long ownerId);

    long countByVenueOwnerIsNull();

    long countByVenueOwnerIsNotNull();
}
