
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.PaymentMethod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentMethodRepository
        extends JpaRepository<PaymentMethod, Long> {

    List<PaymentMethod> findByActiveTrue();

    Optional<PaymentMethod> findByName(String name);
}
