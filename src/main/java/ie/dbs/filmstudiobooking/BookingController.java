package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Booking;
import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.model.EventSession;
import ie.dbs.filmstudiobooking.model.Seat;
import ie.dbs.filmstudiobooking.model.SeatReservation;
import ie.dbs.filmstudiobooking.model.Subscription;

import ie.dbs.filmstudiobooking.repository.BookingRepository;
import ie.dbs.filmstudiobooking.repository.CustomerRepository;
import ie.dbs.filmstudiobooking.repository.EventSessionRepository;
import ie.dbs.filmstudiobooking.repository.SeatRepository;
import ie.dbs.filmstudiobooking.repository.SeatReservationRepository;
import ie.dbs.filmstudiobooking.repository.InvoiceRepository;

import ie.dbs.filmstudiobooking.service.BookingAccessService;
import ie.dbs.filmstudiobooking.service.MembershipDiscountService;
import ie.dbs.filmstudiobooking.service.MembershipDiscountService.DiscountResult;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Controller
public class BookingController {

    private final EventSessionRepository eventSessionRepository;
    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;
    private final SeatRepository seatRepository;
    private final SeatReservationRepository seatReservationRepository;
    private final InvoiceRepository invoiceRepository;
    private final EntityManager entityManager;
    private final BookingAccessService bookingAccessService;
    private final MembershipDiscountService membershipDiscountService;

    private static final BigDecimal TICKET_PRICE =
            new BigDecimal("10.00");

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public BookingController(
            EventSessionRepository eventSessionRepository,
            CustomerRepository customerRepository,
            BookingRepository bookingRepository,
            SeatRepository seatRepository,
            SeatReservationRepository seatReservationRepository,
            InvoiceRepository invoiceRepository,
            EntityManager entityManager,
            BookingAccessService bookingAccessService,
            MembershipDiscountService membershipDiscountService) {

        this.eventSessionRepository = eventSessionRepository;
        this.customerRepository = customerRepository;
        this.bookingRepository = bookingRepository;
        this.seatRepository = seatRepository;
        this.seatReservationRepository = seatReservationRepository;
        this.invoiceRepository = invoiceRepository;
        this.entityManager = entityManager;
        this.bookingAccessService = bookingAccessService;
        this.membershipDiscountService = membershipDiscountService;
    }

    // ==========================================
    // STEP 1: SHOW CUSTOMER BOOKING FORM
    // ==========================================

    @GetMapping("/bookings/new/{sessionId}")
    @Transactional(readOnly = true)
    public String showBookingPage(
            @PathVariable Long sessionId,
            @RequestParam(name = "seatIds") List<Long> seatIds,
            Model model) {

        EventSession eventSession =
                findSession(sessionId);

        List<Seat> selectedSeats =
                validateSelectedSeats(eventSession, seatIds);

        Optional<Customer> authenticatedCustomer =
                bookingAccessService.getAuthenticatedCustomer();

        int quantity = selectedSeats.size();

        // ======================================
        // CALCULATE ORIGINAL BOOKING PRICE
        // ======================================

        BigDecimal originalAmount =
                TICKET_PRICE.multiply(
                        BigDecimal.valueOf(quantity)
                );

        // ======================================
        // IDENTIFY SCREENING VENUE
        // ======================================

        Long venueId = eventSession
                .getRoom()
                .getVenue()
                .getVenueId();

        // Only authenticated customers are
        // eligible for membership discounts.

        Long discountCustomerId =
                authenticatedCustomer
                        .map(Customer::getCustomerId)
                        .orElse(null);

        // ======================================
        // CALCULATE MEMBERSHIP DISCOUNT PREVIEW
        // ======================================

        DiscountResult discount =
                membershipDiscountService
                        .calculateCinemaDiscount(
                                discountCustomerId,
                                venueId,
                                originalAmount
                        );

        // ======================================
        // SCREENING AND SEAT INFORMATION
        // ======================================

        model.addAttribute(
                "eventSession",
                eventSession
        );

        model.addAttribute(
                "ticketPrice",
                TICKET_PRICE
        );

        model.addAttribute(
                "selectedSeats",
                selectedSeats
        );

        model.addAttribute(
                "selectedSeatIds",
                seatIds
        );

        model.addAttribute(
                "quantity",
                quantity
        );

        // ======================================
        // MEMBERSHIP PRICING INFORMATION
        // ======================================

        model.addAttribute(
                "originalAmount",
                discount.originalAmount()
        );

        model.addAttribute(
                "discountPercentage",
                discount.discountPercentage()
        );

        model.addAttribute(
                "discountAmount",
                discount.discountAmount()
        );

        model.addAttribute(
                "totalAmount",
                discount.finalAmount()
        );

        model.addAttribute(
                "finalAmount",
                discount.finalAmount()
        );

        model.addAttribute(
                "hasMembershipDiscount",
                discount.hasDiscount()
        );

        model.addAttribute(
                "membershipName",
                discount.membershipName()
        );

        model.addAttribute(
                "membershipType",
                discount.membershipType()
        );

        model.addAttribute(
                "membershipSubscriptionId",
                discount.subscriptionId()
        );

        // ======================================
        // CUSTOMER AUTHENTICATION INFORMATION
        // ======================================

        model.addAttribute(
                "authenticatedBooking",
                authenticatedCustomer.isPresent()
        );

        // Automatically populate customer details.

        if (authenticatedCustomer.isPresent()) {

            Customer customer =
                    authenticatedCustomer.get();

            model.addAttribute(
                    "firstName",
                    customer.getFirstName()
            );

            model.addAttribute(
                    "lastName",
                    customer.getLastName()
            );

            model.addAttribute(
                    "email",
                    customer.getEmail()
            );

            model.addAttribute(
                    "phoneNumber",
                    customer.getPhoneNumber()
            );

        } else {

            model.addAttribute("firstName", "");
            model.addAttribute("lastName", "");
            model.addAttribute("email", "");
            model.addAttribute("phoneNumber", "");
        }

        return "booking-form";
    }

    // ==========================================
    // STEP 2: CREATE PENDING BOOKING
    // ==========================================

    @PostMapping("/bookings/create")
    @Transactional
    public String createBooking(
            @RequestParam Long sessionId,
            @RequestParam(required = false) String firstName,
            @RequestParam(required = false) String lastName,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String phoneNumber,
            @RequestParam List<Long> seatIds,
            HttpSession httpSession) {

        // ======================================
        // CHECK CUSTOMER AUTHENTICATION
        // ======================================

        Optional<Customer> authenticatedCustomer =
                bookingAccessService.getAuthenticatedCustomer();

        boolean registeredBooking =
                authenticatedCustomer.isPresent();

        // ======================================
        // LOCK SCREENING DURING BOOKING CREATION
        // ======================================

        EventSession eventSession = entityManager.find(
                EventSession.class,
                sessionId,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (eventSession == null) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Screening not found"
            );
        }

        List<Seat> selectedSeats =
                validateSelectedSeats(
                        eventSession,
                        seatIds
                );

        int quantity = selectedSeats.size();

        Customer customer;

        // ======================================
        // REGISTERED CUSTOMER BOOKING
        // ======================================

        if (registeredBooking) {

            // Use the authenticated account.
            // Never trust customer details submitted
            // through the booking form.

            customer = authenticatedCustomer.get();

        } else {

            // ==================================
            // GUEST CUSTOMER BOOKING
            // ==================================

            customer = resolveGuestCustomer(
                    firstName,
                    lastName,
                    email,
                    phoneNumber
            );
        }

        // ======================================
        // CALCULATE ORIGINAL BOOKING AMOUNT
        // ======================================

        BigDecimal originalAmount =
                TICKET_PRICE.multiply(
                        BigDecimal.valueOf(quantity)
                );

        // ======================================
        // IDENTIFY SCREENING VENUE
        // ======================================

        Long venueId = eventSession
                .getRoom()
                .getVenue()
                .getVenueId();

        // ======================================
        // CHECK MEMBERSHIP DISCOUNT ELIGIBILITY
        // ======================================

        Long discountCustomerId =
                registeredBooking
                        ? customer.getCustomerId()
                        : null;

        // Calculate the actual discount on the server.
        // Never trust a discount or price submitted
        // by the browser.

        DiscountResult discount =
                membershipDiscountService
                        .calculateCinemaDiscount(
                                discountCustomerId,
                                venueId,
                                originalAmount
                        );

        // ======================================
        // CREATE BOOKING WITH FINAL PRICE
        // ======================================

        Booking booking = new Booking(
                customer,
                eventSession,
                quantity,
                discount.finalAmount()
        );

        // ======================================
        // SAVE ORIGINAL PRICE AND DISCOUNT
        // ======================================

        booking.setOriginalAmount(
                discount.originalAmount()
        );

        booking.setDiscountPercentage(
                discount.discountPercentage()
        );

        booking.setDiscountAmount(
                discount.discountAmount()
        );

        booking.setTotalAmount(
                discount.finalAmount()
        );

        // ======================================
        // SAVE MEMBERSHIP USED FOR BOOKING
        // ======================================

        if (discount.hasDiscount()) {

            Subscription subscription =
                    entityManager.getReference(
                            Subscription.class,
                            discount.subscriptionId()
                    );

            booking.setMembershipSubscription(
                    subscription
            );

        } else {

            booking.setMembershipSubscription(null);
        }

        // ======================================
        // BOOKING REMAINS PENDING UNTIL CHECKOUT
        // ======================================

        booking.setBookingStatus("PENDING");

        Booking savedBooking =
                bookingRepository.save(booking);

        // ======================================
        // CREATE SEAT RESERVATIONS
        // ======================================

        List<SeatReservation> reservations =
                new ArrayList<>();

        for (Seat seat : selectedSeats) {

            SeatReservation reservation =
                    new SeatReservation(
                            seat,
                            savedBooking,
                            eventSession
                    );

            reservation.setReservationStatus("PENDING");

            reservations.add(reservation);
        }

        seatReservationRepository.saveAllAndFlush(
                reservations
        );

        // ======================================
        // GRANT BOOKING ACCESS
        // ======================================

        if (!registeredBooking) {

            bookingAccessService.grantGuestBookingAccess(
                    savedBooking,
                    httpSession
            );
        }

        // Registered customers use account-based
        // booking ownership.

        // ======================================
        // REDIRECT TO PAYMENT PAGE
        // ======================================

        return "redirect:/payments/"
                + savedBooking.getBookingId();
    }

    // ==========================================
    // STEP 3: SHOW BOOKING CONFIRMATION
    // ==========================================

    @GetMapping("/bookings/confirmation/{bookingId}")
    @Transactional(readOnly = true)
    public String showConfirmation(
            @PathVariable Long bookingId,
            Model model,
            HttpSession httpSession) {

        Booking booking = bookingRepository
                .findById(bookingId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Booking not found"
                        )
                );

        // ======================================
        // VERIFY BOOKING OWNERSHIP
        // ======================================

        bookingAccessService.verifyBookingAccess(
                booking,
                httpSession
        );

        // ======================================
        // CHECK WHETHER BOOKING HAS AN INVOICE
        // ======================================

        boolean hasInvoice = invoiceRepository
                .findByBooking_BookingId(bookingId)
                .isPresent();

        // Completed checkout bookings use invoice page.

        if (hasInvoice) {

            return "redirect:/invoices/" + bookingId;
        }

        // ======================================
        // FIND RESERVED SEATS
        // ======================================

        List<SeatReservation> reservations =
                seatReservationRepository
                        .findByBooking_BookingId(bookingId);

        List<String> seatLabels = reservations.stream()
                .map(reservation -> {

                    Seat seat = reservation.getSeat();

                    return seat.getRowLabel()
                            + seat.getSeatNumber();
                })
                .sorted()
                .toList();

        // ======================================
        // BOOKING CONFIRMATION INFORMATION
        // ======================================

        model.addAttribute(
                "booking",
                booking
        );

        model.addAttribute(
                "seatLabels",
                seatLabels
        );

        model.addAttribute(
                "hasInvoice",
                hasInvoice
        );

        // ======================================
        // MEMBERSHIP DISCOUNT INFORMATION
        // ======================================

        model.addAttribute(
                "originalAmount",
                booking.getOriginalAmount()
        );

        model.addAttribute(
                "discountPercentage",
                booking.getDiscountPercentage()
        );

        model.addAttribute(
                "discountAmount",
                booking.getDiscountAmount()
        );

        model.addAttribute(
                "finalAmount",
                booking.getTotalAmount()
        );

        model.addAttribute(
                "hasMembershipDiscount",
                booking.hasMembershipDiscount()
        );

        // Existing cancellation system handles
        // completed bookings.

        model.addAttribute("canCancel", false);

        return "booking-confirmation";
    }

    // ==========================================
    // STEP 4: RESOLVE GUEST CUSTOMER
    // ==========================================

    private Customer resolveGuestCustomer(
            String firstName,
            String lastName,
            String email,
            String phoneNumber) {

        // ======================================
        // VALIDATE REQUIRED CUSTOMER INFORMATION
        // ======================================

        if (firstName == null
                || firstName.isBlank()
                || lastName == null
                || lastName.isBlank()
                || email == null
                || email.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer name and email are required"
            );
        }

        // ======================================
        // CLEAN CUSTOMER INFORMATION
        // ======================================

        firstName = firstName.trim();

        lastName = lastName.trim();

        email = email.trim()
                .toLowerCase(Locale.ROOT);

        phoneNumber =
                phoneNumber == null
                        || phoneNumber.isBlank()
                        ? null
                        : phoneNumber.trim();

        // ======================================
        // VALIDATE NAME LENGTH
        // ======================================

        if (firstName.length() > 100
                || lastName.length() > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Customer name is too long"
            );
        }

        // ======================================
        // VALIDATE EMAIL ADDRESS
        // ======================================

        if (email.length() > 254
                || !email.matches(
                "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
        )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please enter a valid email address"
            );
        }

        // ======================================
        // VALIDATE OPTIONAL PHONE NUMBER
        // ======================================

        if (phoneNumber != null) {

            String digits =
                    phoneNumber.replaceAll(
                            "[^0-9]",
                            ""
                    );

            if (phoneNumber.length() > 30
                    || !phoneNumber.matches(
                    "^\\+?[0-9() .-]+$"
            )
                    || digits.length() < 7
                    || digits.length() > 15) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Please enter a valid phone number"
                );
            }
        }

        // ======================================
        // FIND EXISTING CUSTOMER BY EMAIL
        // ======================================

        Customer existingCustomer =
                customerRepository
                        .findByEmailIgnoreCase(email)
                        .orElse(null);

        if (existingCustomer != null) {

            // Prevent registered account impersonation.

            if (existingCustomer.isRegistered()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Unable to continue guest checkout "
                                + "with this email. Please log in "
                                + "or use another email address."
                );
            }

            // Prevent bookings using inactive records.

            if (!Boolean.TRUE.equals(
                    existingCustomer.getActive())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Unable to use this customer record"
                );
            }

            // Reuse the existing guest customer record.
            // Do not overwrite their personal details.

            return existingCustomer;
        }

        // ======================================
        // CREATE NEW GUEST CUSTOMER
        // ======================================

        Customer guestCustomer = new Customer(
                firstName,
                lastName,
                email,
                phoneNumber
        );

        guestCustomer.setActive(true);
        guestCustomer.setRole("CUSTOMER");
        guestCustomer.setEmailVerified(false);
        guestCustomer.setPasswordHash(null);

        return customerRepository.saveAndFlush(
                guestCustomer
        );
    }

    // ==========================================
    // STEP 5: FIND SCREENING
    // ==========================================

    private EventSession findSession(Long sessionId) {

        return eventSessionRepository
                .findById(sessionId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Screening not found"
                        )
                );
    }

    // ==========================================
    // STEP 6: VALIDATE SELECTED SEATS
    // ==========================================

    private List<Seat> validateSelectedSeats(
            EventSession eventSession,
            List<Long> seatIds) {

        // ======================================
        // PREVENT BOOKINGS AFTER SCREENING STARTS
        // ======================================

        if (!eventSession.getStartTime()
                .isAfter(LocalDateTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This screening has already started"
            );
        }

        // ======================================
        // VALIDATE SEAT QUANTITY
        // ======================================

        if (seatIds == null
                || seatIds.isEmpty()
                || seatIds.size() > 10) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Select between 1 and 10 seats"
            );
        }

        // ======================================
        // PREVENT DUPLICATE SEAT SELECTION
        // ======================================

        Set<Long> uniqueIds =
                new HashSet<>(seatIds);

        if (uniqueIds.size() != seatIds.size()
                || uniqueIds.contains(null)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate or invalid seat IDs"
            );
        }

        // ======================================
        // FIND SELECTED SEATS
        // ======================================

        List<Seat> seats =
                seatRepository.findAllById(seatIds);

        if (seats.size() != seatIds.size()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "One or more seats do not exist"
            );
        }

        // ======================================
        // VERIFY SEATS BELONG TO SCREENING ROOM
        // ======================================

        Long roomId =
                eventSession.getRoom().getRoomId();

        for (Seat seat : seats) {

            if (!seat.getRoom()
                    .getRoomId()
                    .equals(roomId)) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Selected seat belongs to another room"
                );
            }

            if (!seat.isAvailable()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "One or more seats are unavailable"
                );
            }
        }

        // ======================================
        // CHECK EXISTING SEAT RESERVATIONS
        // ======================================

        Set<Long> reservedIds = new HashSet<>(
                seatReservationRepository
                        .findReservedSeatIds(
                                eventSession.getSessionId()
                        )
        );

        // ======================================
        // PREVENT DOUBLE BOOKING
        // ======================================

        for (Long seatId : seatIds) {

            if (reservedIds.contains(seatId)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "One or more seats have already been booked"
                );
            }
        }

        return seats;
    }
}