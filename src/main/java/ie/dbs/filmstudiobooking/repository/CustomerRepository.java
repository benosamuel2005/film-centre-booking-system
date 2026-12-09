
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.Customer;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerRepository
        extends JpaRepository<Customer, Long> {

    // ==========================================
    // CUSTOMER EMAIL LOOKUP
    // ==========================================

    Optional<Customer> findByEmail(
            String email);

    Optional<Customer> findByEmailIgnoreCase(
            String email);

    boolean existsByEmailIgnoreCase(
            String email);

    // ==========================================
    // ACTIVE CUSTOMER ACCOUNT
    // ==========================================

    Optional<Customer> findByEmailIgnoreCaseAndActiveTrue(
            String email);

    Optional<Customer> findByCustomerIdAndActiveTrue(
            Long customerId);

    boolean existsByCustomerIdAndActiveTrue(
            Long customerId);

    // ==========================================
    // CUSTOMER ACCOUNT STATISTICS
    // ==========================================

    long countByActiveTrue();

    long countByActiveFalse();

    // ==========================================
    // CUSTOMER DATABASE LOCKING
    // Must be called inside a transaction.
    // ==========================================

    @Query(
            value = """
                    SELECT *
                    FROM customers
                    WHERE customer_id = :customerId
                    FOR UPDATE
                    """,
            nativeQuery = true
    )
    Optional<Customer> findByIdForUpdate(
            @Param("customerId") Long customerId);
}
