package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.Studio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudioRepository extends JpaRepository<Studio, Long> {

    // Find all available studios
    List<Studio> findByAvailableTrue();

    // Find unavailable studios
    List<Studio> findByAvailableFalse();

    // Search studios by name
    List<Studio> findByNameContainingIgnoreCase(String name);

    // Search studios by location
    List<Studio> findByLocationContainingIgnoreCase(String location);

    // Filter studios by minimum capacity
    List<Studio> findByCapacityGreaterThanEqual(int capacity);

    // Find available studios by location
    List<Studio> findByAvailableTrueAndLocationContainingIgnoreCase(
            String location
    );

    // Find available studios by minimum capacity
    List<Studio> findByAvailableTrueAndCapacityGreaterThanEqual(
            int capacity
    );

    // Search by studio name or location
    List<Studio> findByNameContainingIgnoreCaseOrLocationContainingIgnoreCase(
            String name,
            String location
    );

    // Count available studios
    long countByAvailableTrue();

    // Count unavailable studios
    long countByAvailableFalse();
}