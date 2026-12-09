
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.model.Venue;
import ie.dbs.filmstudiobooking.model.VenueOwner;

import ie.dbs.filmstudiobooking.repository.CustomerRepository;
import ie.dbs.filmstudiobooking.repository.VenueRepository;
import ie.dbs.filmstudiobooking.repository.VenueOwnerRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class VenueManagementAccessService {

    private final CustomerRepository customerRepository;
    private final VenueRepository venueRepository;
    private final VenueOwnerRepository venueOwnerRepository;

    public VenueManagementAccessService(
            CustomerRepository customerRepository,
            VenueRepository venueRepository,
            VenueOwnerRepository venueOwnerRepository) {

        this.customerRepository = customerRepository;
        this.venueRepository = venueRepository;
        this.venueOwnerRepository = venueOwnerRepository;
    }

    // ==========================================
    // AUTHENTICATED MANAGEMENT ACCOUNT
    // ==========================================

    private Customer getManagementAccount() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof
                AnonymousAuthenticationToken) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please log in to continue.");
        }

        Customer account = customerRepository
                .findByEmailIgnoreCaseAndActiveTrue(
                        authentication.getName())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Account is unavailable."));

        if (!account.isRegistered()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid management account.");
        }

        String role = account.getRole();

        if (!"ADMIN".equals(role)
                && !"VENUE_OWNER".equals(role)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Management access is required.");
        }

        boolean matchingAuthority =
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                ("ROLE_" + role).equals(
                                        authority.getAuthority()));

        if (!matchingAuthority) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Account permissions have changed. "
                            + "Please log in again.");
        }

        return account;
    }

    // ==========================================
    // ADMINISTRATOR CHECK
    // ==========================================

    public boolean isAdministrator() {

        Customer account = getManagementAccount();

        return "ADMIN".equals(account.getRole());
    }

    // ==========================================
    // RESOLVE VENUE OWNER
    // ==========================================

    private VenueOwner resolveVenueOwner(
            Customer account) {

        if (!"VENUE_OWNER".equals(account.getRole())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Venue owner access is required.");
        }

        List<VenueOwner> owners =
                venueOwnerRepository
                        .findByEmailIgnoreCase(
                                account.getEmail());

        if (owners.size() != 1) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "A unique venue owner account "
                            + "could not be identified.");
        }

        VenueOwner owner = owners.get(0);

        if (!Boolean.TRUE.equals(owner.getActive())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "The venue owner account is inactive.");
        }

        return owner;
    }

    // ==========================================
    // CURRENT VENUE OWNER
    // ==========================================

    public VenueOwner getCurrentVenueOwner() {

        return resolveVenueOwner(
                getManagementAccount());
    }

    // ==========================================
    // ACCESSIBLE VENUES
    // ==========================================

    public List<Venue> getAccessibleVenues() {

        Customer account = getManagementAccount();

        if ("ADMIN".equals(account.getRole())) {

            return venueRepository
                    .findAllByOrderByNameAsc();
        }

        VenueOwner owner = resolveVenueOwner(account);

        return venueRepository
                .findByVenueOwner_OwnerIdOrderByNameAsc(
                        owner.getOwnerId());
    }

    // ==========================================
    // VERIFY VENUE ACCESS
    // ==========================================

    public Venue verifyVenueAccess(Long venueId) {

        Customer account = getManagementAccount();

        if (venueId == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Venue is required.");
        }

        if ("ADMIN".equals(account.getRole())) {

            return venueRepository
                    .findById(venueId)
                    .orElseThrow(() ->
                            new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Venue was not found."));
        }

        VenueOwner owner = resolveVenueOwner(account);

        return venueRepository
                .findByVenueIdAndVenueOwner_OwnerId(
                        venueId,
                        owner.getOwnerId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "You cannot manage this venue."));
    }
}
