package ie.dbs.filmstudiobooking.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // ==========================================
    // PASSWORD HASHING
    // ==========================================

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // ==========================================
    // SECURITY CONFIGURATION
    // ==========================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http

                // CSRF protection

                .csrf(Customizer.withDefaults())

                .authorizeHttpRequests(auth -> auth

                        // ==================================
                        // PUBLIC WEBSITE PAGES
                        // ==================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/",
                                "/movies",
                                "/movies/**",
                                "/venues",
                                "/venues/**",
                                "/studios",
                                "/studios/**",
                                "/css/**",
                                "/images/**",
                                "/js/**",
                                "/favicon.ico"
                        ).permitAll()

                        // ==================================
                        // PUBLIC VENUE REST API
                        // ==================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/venues",
                                "/api/venues/**"
                        ).permitAll()

                        // ==================================
                        // ADMIN VENUE REST API
                        // ==================================

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/venues"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/venues/{id}"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/venues/{id}"
                        ).hasRole("ADMIN")

                        // Authentication pages

                        .requestMatchers(
                                "/register",
                                "/login",
                                "/error"
                        ).permitAll()

                        // ==================================
                        // PUBLIC CINEMA BOOKING PAGES
                        // ==================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/bookings/seats/**",
                                "/bookings/new/**",
                                "/bookings/confirmation/**",
                                "/payments/**",
                                "/invoices/**",
                                "/cancellations/**"
                        ).permitAll()

                        // Guest and registered booking actions
                        // Ownership checked inside controllers

                        .requestMatchers(
                                HttpMethod.POST,
                                "/bookings/create",
                                "/payments/process",
                                "/cancellations/process"
                        ).permitAll()

                        // ==================================
                        // STUDIO RENTALS - CUSTOMER ACCESS
                        // ==================================

                        .requestMatchers(
                                "/studio-rentals/my-rentals",
                                "/studio-rentals/reservation/**",
                                "/studio-rentals/payment/**",
                                "/studio-rentals/invoice/**",
                                "/studio-rentals/cancellation/**"
                        ).hasRole("CUSTOMER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/studio-rentals/{studioId}/book"
                        ).hasRole("CUSTOMER")

                        // ==================================
                        // STUDIO RENTALS - PUBLIC ACCESS
                        // ==================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/studio-rentals",
                                "/studio-rentals/{studioId}"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/studio-rentals/{studioId}/availability"
                        ).permitAll()

                        // ==================================
                        // EQUIPMENT RENTALS - CUSTOMER ACCESS
                        // ==================================

                        .requestMatchers(
                                "/equipment-rentals/my-rentals",
                                "/equipment-rentals/reservation/**",
                                "/equipment-rentals/payment/**",
                                "/equipment-rentals/invoice/**",
                                "/equipment-rentals/cancellation/**"
                        ).hasRole("CUSTOMER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/equipment-rentals/{equipmentId}/book"
                        ).hasRole("CUSTOMER")

                        // ==================================
                        // EQUIPMENT RENTALS - PUBLIC ACCESS
                        // ==================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/equipment-rentals",
                                "/equipment-rentals/{equipmentId}"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/equipment-rentals/{equipmentId}/availability"
                        ).permitAll()

                        // ==================================
                        // MEMBERSHIPS - CUSTOMER ACCESS
                        // ==================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/memberships/checkout",
                                "/memberships/my-memberships",
                                "/memberships/subscription/**",
                                "/memberships/payment/**",
                                "/memberships/invoice/**",
                                "/memberships/cancellation/**"
                        ).hasRole("CUSTOMER")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/memberships/subscribe",
                                "/memberships/payment/process",
                                "/memberships/cancellation/process"
                        ).hasRole("CUSTOMER")

                        // ==================================
                        // MEMBERSHIPS - PUBLIC ACCESS
                        // ==================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/memberships",
                                "/memberships/platform",
                                "/memberships/platform/{planId}",
                                "/memberships/venue",
                                "/memberships/venue/{planId}"
                        ).permitAll()

                        // Deny unspecified membership routes

                        .requestMatchers(
                                "/memberships/**"
                        ).denyAll()

                        // ==================================
                        // ADMINISTRATOR ACCESS
                        // ==================================

                        .requestMatchers(
                                "/admin",
                                "/admin/**"
                        ).hasRole("ADMIN")

                        // ==================================
                        // VENUE OWNER ACCESS
                        // ==================================

                        .requestMatchers(
                                "/owner",
                                "/owner/**"
                        ).hasRole("VENUE_OWNER")

                        // ==================================
                        // CUSTOMER ACCOUNT ACCESS
                        // ==================================

                        .requestMatchers(
                                "/account",
                                "/account/**"
                        ).hasRole("CUSTOMER")

                        // Deny unspecified routes

                        .anyRequest().denyAll()
                )

                // ==================================
                // LOGIN CONFIGURATION
                // ==================================

                .formLogin(login -> login

                        .loginPage("/login")

                        .loginProcessingUrl("/login")

                        .usernameParameter("email")

                        .passwordParameter("password")

                        .successHandler((request, response, authentication) -> {

                            boolean isAdmin = authentication.getAuthorities()
                                    .stream()
                                    .anyMatch(authority ->
                                            authority.getAuthority().equals("ROLE_ADMIN"));

                            boolean isOwner = authentication.getAuthorities()
                                    .stream()
                                    .anyMatch(authority ->
                                            authority.getAuthority().equals("ROLE_VENUE_OWNER"));

                            String contextPath = request.getContextPath();

                            if (isAdmin) {
                                response.sendRedirect(contextPath + "/admin");
                            } else if (isOwner) {
                                response.sendRedirect(contextPath + "/owner");
                            } else {
                                response.sendRedirect(contextPath + "/account/dashboard");
                            }
                        })

                        .failureUrl("/login?error")

                        .permitAll()
                )

                // ==================================
                // LOGOUT CONFIGURATION
                // ==================================

                .logout(logout -> logout

                        .logoutUrl("/logout")

                        .logoutSuccessUrl("/login?logout")

                        .invalidateHttpSession(true)

                        .clearAuthentication(true)

                        .deleteCookies("JSESSIONID")

                        .permitAll()
                )

                // ==================================
                // SESSION SECURITY
                // ==================================

                .sessionManagement(session -> session

                        .sessionFixation(fixation ->
                                fixation.changeSessionId()
                        )
                );

        return http.build();
    }
}