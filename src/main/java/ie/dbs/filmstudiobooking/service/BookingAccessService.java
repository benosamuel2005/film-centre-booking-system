
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.Booking;
import ie.dbs.filmstudiobooking.model.Customer;

import ie.dbs.filmstudiobooking.repository.CustomerRepository;

import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.Optional;

@Service
public class BookingAccessService {

    private final CustomerRepository customerRepository;

    public BookingAccessService(
            CustomerRepository customerRepository) {

        this.customerRepository = customerRepository;
    }

    // ==========================================
    // STEP 1: CHECK AUTHENTICATION
    // ==========================================

    public boolean isAuthenticated() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof
                AnonymousAuthenticationToken);
    }

    // ==========================================
    // STEP 2: FIND AUTHENTICATED CUSTOMER
    // ==========================================

    @Transactional(readOnly = true)
    public Optional<Customer> getAuthenticatedCustomer() {

        if (!isAuthenticated()) {

            return Optional.empty();
        }

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        boolean hasCustomerRole =
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                "ROLE_CUSTOMER".equals(
                                        authority.getAuthority()
                                )
                        );

        if (!hasCustomerRole) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "A customer account is required"
            );
        }

        Customer customer = customerRepository
                .findByEmailIgnoreCaseAndActiveTrue(
                        authentication.getName()
                )
                .filter(Customer::isRegistered)
                .filter(account ->
                        "CUSTOMER".equals(account.getRole())
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Customer account is unavailable"
                        )
                );

        return Optional.of(customer);
    }

    // ==========================================
    // STEP 3: GRANT GUEST BOOKING ACCESS
    // ==========================================

    public void grantGuestBookingAccess(
            Booking booking,
            HttpSession httpSession) {

        if (isAuthenticated()
                || booking.getCustomer() == null
                || booking.getCustomer().isRegistered()
                || booking.getBookingId() == null) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Guest booking access cannot be granted"
            );
        }

        httpSession.setAttribute(
                "cancelCode_" + booking.getBookingId(),
                "AUTHORIZED"
        );
    }

    // ==========================================
    // STEP 4: CHECK BOOKING OWNERSHIP
    // ==========================================

    @Transactional(readOnly = true)
    public boolean canAccessBooking(
            Booking booking,
            HttpSession httpSession) {

        if (booking == null
                || booking.getCustomer() == null
                || booking.getBookingId() == null) {

            return false;
        }

        Customer bookingCustomer =
                booking.getCustomer();

        // Registered customer access

        if (isAuthenticated()) {

            Optional<Customer> authenticatedCustomer =
                    getAuthenticatedCustomer();

            return authenticatedCustomer
                    .map(customer ->
                            Objects.equals(
                                    customer.getCustomerId(),
                                    bookingCustomer.getCustomerId()
                            )
                    )
                    .orElse(false);
        }

        // Guests cannot access registered accounts

        if (bookingCustomer.isRegistered()) {

            return false;
        }

        // Guest session-based access

        if (httpSession == null) {

            return false;
        }

        Object accessMarker =
                httpSession.getAttribute(
                        "cancelCode_" + booking.getBookingId()
                );

        return "AUTHORIZED".equals(accessMarker);
    }

    // ==========================================
    // STEP 5: ENFORCE BOOKING OWNERSHIP
    // ==========================================

    @Transactional(readOnly = true)
    public void verifyBookingAccess(
            Booking booking,
            HttpSession httpSession) {

        if (!canAccessBooking(booking, httpSession)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have access to this booking"
            );
        }
    }
}
