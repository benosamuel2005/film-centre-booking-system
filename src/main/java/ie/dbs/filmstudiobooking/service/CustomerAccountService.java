
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.repository.CustomerRepository;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class CustomerAccountService
        implements UserDetailsService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;

    public CustomerAccountService(
            CustomerRepository customerRepository,
            PasswordEncoder passwordEncoder) {

        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ==========================================
    // CUSTOMER REGISTRATION
    // ==========================================

    @Transactional
    public Customer registerCustomer(
            String firstName,
            String lastName,
            String email,
            String phoneNumber,
            String password,
            String confirmPassword) {

        validatePersonalDetails(
                firstName,
                lastName,
                phoneNumber
        );

        if (email == null || email.isBlank()) {

            throw new IllegalArgumentException(
                    "Please enter your email address.");
        }

        String normalisedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        if (normalisedEmail.length() > 254
                || !normalisedEmail.matches(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new IllegalArgumentException(
                    "Please enter a valid email address.");
        }

        validatePassword(password, confirmPassword);

        if (customerRepository.existsByEmailIgnoreCase(
                normalisedEmail)) {

            throw new IllegalArgumentException(
                    "This email address cannot be registered. "
                            + "Please contact customer support.");
        }

        Customer customer = new Customer(
                firstName.trim(),
                lastName.trim(),
                normalisedEmail,
                phoneNumber == null
                        ? null : phoneNumber.trim(),
                passwordEncoder.encode(password)
        );

        customer.setRole("CUSTOMER");
        customer.setActive(true);
        customer.setEmailVerified(false);

        return customerRepository.save(customer);
    }

    // ==========================================
    // SPRING SECURITY AUTHENTICATION
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        String normalisedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        Customer customer = customerRepository
                .findByEmailIgnoreCaseAndActiveTrue(
                        normalisedEmail)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Invalid email or password."));

        if (!customer.isRegistered()) {

            throw new UsernameNotFoundException(
                    "Invalid email or password.");
        }

        String role = customer.getRole();

        if (!"CUSTOMER".equals(role)
                && !"ADMIN".equals(role)
                && !"VENUE_OWNER".equals(role)) {

            throw new UsernameNotFoundException(
                    "Invalid account role.");
        }

        return User.builder()
                .username(customer.getEmail())
                .password(customer.getPasswordHash())
                .roles(role)
                .build();
    }

    // ==========================================
    // RETRIEVE CUSTOMER ACCOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public Customer findCustomerByEmail(String email) {

        return customerRepository
                .findByEmailIgnoreCaseAndActiveTrue(
                        email.trim())
                .filter(Customer::isRegistered)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Customer account not found."));
    }

    // ==========================================
    // UPDATE CUSTOMER PROFILE
    // ==========================================

    @Transactional
    public Customer updateProfile(
            String email,
            String firstName,
            String lastName,
            String phoneNumber) {

        Customer customer = findCustomerByEmail(email);

        validatePersonalDetails(
                firstName,
                lastName,
                phoneNumber
        );

        customer.setFirstName(firstName.trim());

        customer.setLastName(lastName.trim());

        customer.setPhoneNumber(
                phoneNumber == null
                        || phoneNumber.isBlank()
                        ? null
                        : phoneNumber.trim()
        );

        return customerRepository.save(customer);
    }

    // ==========================================
    // CHANGE CUSTOMER PASSWORD
    // ==========================================

    @Transactional
    public void changePassword(
            String email,
            String currentPassword,
            String newPassword,
            String confirmPassword) {

        Customer customer = findCustomerByEmail(email);

        // Verify the current password

        if (currentPassword == null
                || currentPassword.isBlank()) {

            throw new IllegalArgumentException(
                    "Please enter your current password.");
        }

        if (currentPassword.getBytes(
                StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(
                currentPassword,
                customer.getPasswordHash())) {

            throw new IllegalArgumentException(
                    "Your current password is incorrect.");
        }

        // Validate the new password

        validatePassword(
                newPassword,
                confirmPassword
        );

        // Prevent reuse of the current password

        if (passwordEncoder.matches(
                newPassword,
                customer.getPasswordHash())) {

            throw new IllegalArgumentException(
                    "Your new password must be different "
                            + "from your current password.");
        }

        // Hash and save the new password

        customer.setPasswordHash(
                passwordEncoder.encode(newPassword)
        );

        customerRepository.save(customer);
    }

    // ==========================================
    // PERSONAL INFORMATION VALIDATION
    // ==========================================

    private void validatePersonalDetails(
            String firstName,
            String lastName,
            String phoneNumber) {

        if (firstName == null || firstName.isBlank()
                || lastName == null || lastName.isBlank()) {

            throw new IllegalArgumentException(
                    "Please enter your full name.");
        }

        if (firstName.trim().length() > 100
                || lastName.trim().length() > 100) {

            throw new IllegalArgumentException(
                    "First and last names must not "
                            + "exceed 100 characters.");
        }

        if (phoneNumber != null
                && !phoneNumber.isBlank()) {

            String cleanedPhone = phoneNumber.trim();

            if (cleanedPhone.length() > 30) {

                throw new IllegalArgumentException(
                        "Phone number is too long.");
            }

            if (!cleanedPhone.matches(
                    "^\\+?[0-9() .-]+$")) {

                throw new IllegalArgumentException(
                        "Please enter a valid phone number.");
            }

            String digits =
                    cleanedPhone.replaceAll("[^0-9]", "");

            if (digits.length() < 7
                    || digits.length() > 15) {

                throw new IllegalArgumentException(
                        "Please enter a valid phone number.");
            }
        }
    }

    // ==========================================
    // PASSWORD VALIDATION
    // ==========================================

    private void validatePassword(
            String password,
            String confirmPassword) {

        if (password == null
                || password.isBlank()
                || password.length() < 8) {

            throw new IllegalArgumentException(
                    "Password must contain at least "
                            + "8 characters.");
        }

        if (password.getBytes(
                StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "Password is too long.");
        }

        if (!password.equals(confirmPassword)) {

            throw new IllegalArgumentException(
                    "Passwords do not match.");
        }
    }
}
