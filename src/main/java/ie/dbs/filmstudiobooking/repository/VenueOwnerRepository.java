
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.VenueOwner;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VenueOwnerRepository
        extends JpaRepository<VenueOwner, Long> {

    // ==========================================
    // OWNER ACCOUNT LOOKUP
    // ==========================================

    Optional<VenueOwner> findByEmail(String email);

    List<VenueOwner> findByEmailIgnoreCase(
            String email);

    boolean existsByEmailIgnoreCase(
            String email);

    // ==========================================
    // OWNER ACCOUNT STATUS
    // ==========================================

    List<VenueOwner> findByActiveTrue();

    List<VenueOwner> findByActiveFalse();

    // ==========================================
    // OWNER SEARCH
    // ==========================================

    List<VenueOwner>
    findByBusinessNameContainingIgnoreCase(
            String businessName);

    // ==========================================
    // OWNER STATISTICS
    // ==========================================

    long countByActiveTrue();

    long countByActiveFalse();
}
