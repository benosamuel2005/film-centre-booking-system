package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.EquipmentCategory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EquipmentCategoryRepository
        extends JpaRepository<EquipmentCategory, Long> {

    // ==========================================
    // ACTIVE AND INACTIVE CATEGORIES
    // ==========================================

    List<EquipmentCategory> findByActiveTrue();

    List<EquipmentCategory> findByActiveFalse();

    List<EquipmentCategory>
    findByActiveTrueOrderByCategoryNameAsc();

    // ==========================================
    // CATEGORY SEARCH
    // ==========================================

    Optional<EquipmentCategory>
    findByCategoryNameIgnoreCase(
            String categoryName);

    List<EquipmentCategory>
    findByCategoryNameContainingIgnoreCase(
            String categoryName);

    List<EquipmentCategory>
    findByActiveTrueAndCategoryNameContainingIgnoreCase(
            String categoryName);

    // ==========================================
    // DUPLICATE PREVENTION
    // ==========================================

    boolean existsByCategoryNameIgnoreCase(
            String categoryName);

    // ==========================================
    // CATEGORY SORTING
    // ==========================================

    List<EquipmentCategory>
    findAllByOrderByCategoryNameAsc();

    // ==========================================
    // CATEGORY STATISTICS
    // ==========================================

    long countByActiveTrue();

    long countByActiveFalse();
}