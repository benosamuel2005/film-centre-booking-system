package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.EventSession;
import ie.dbs.filmstudiobooking.model.Movie;
import ie.dbs.filmstudiobooking.model.Room;

import ie.dbs.filmstudiobooking.repository.BookingRepository;
import ie.dbs.filmstudiobooking.repository.EventSessionRepository;
import ie.dbs.filmstudiobooking.repository.MovieRepository;
import ie.dbs.filmstudiobooking.repository.RoomRepository;
import ie.dbs.filmstudiobooking.repository.RoomRentalRepository;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.format.annotation.DateTimeFormat;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Objects;
import java.util.Locale;

@Controller
@RequestMapping("/admin/screenings")
public class AdminScreeningController {

    private final EventSessionRepository eventSessionRepository;
    private final MovieRepository movieRepository;
    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;
    private final RoomRentalRepository roomRentalRepository;

    public AdminScreeningController(
            EventSessionRepository eventSessionRepository,
            MovieRepository movieRepository,
            RoomRepository roomRepository,
            BookingRepository bookingRepository,
            RoomRentalRepository roomRentalRepository
    ) {
        this.eventSessionRepository = eventSessionRepository;
        this.movieRepository = movieRepository;
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
        this.roomRentalRepository = roomRentalRepository;
    }

    // ==========================================
    // SCREENING MANAGEMENT PAGE
    // ==========================================

    @GetMapping({"", "/"})
    @Transactional(readOnly = true)
    public String screenings(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "ALL") String status,
            Model model,
            Principal principal
    ) {

        LocalDateTime now = LocalDateTime.now();

        List<EventSession> allScreenings =
                eventSessionRepository.findAll()
                        .stream()
                        .filter(s -> s.getMovie() != null)
                        .sorted(
                                Comparator.comparing(
                                        EventSession::getStartTime
                                )
                        )
                        .toList();

        String search = keyword.trim()
                .toLowerCase(Locale.ROOT);

        List<EventSession> filteredScreenings =
                allScreenings.stream()
                        .filter(screening -> {

                            String searchableText =
                                    screening.getTitle() + " " +
                                            screening.getMovie().getTitle() + " " +
                                            screening.getRoom().getName() + " " +
                                            screening.getRoom()
                                                    .getVenue().getName();

                            return searchableText
                                    .toLowerCase(Locale.ROOT)
                                    .contains(search);
                        })
                        .filter(screening -> {

                            if ("UPCOMING".equalsIgnoreCase(status)) {
                                return screening.getStartTime()
                                        .isAfter(now);
                            }

                            if ("COMPLETED".equalsIgnoreCase(status)) {
                                return !screening.getEndTime()
                                        .isAfter(now);
                            }

                            if ("ONGOING".equalsIgnoreCase(status)) {
                                return !screening.getStartTime()
                                        .isAfter(now)
                                        && screening.getEndTime()
                                        .isAfter(now);
                            }

                            return true;
                        })
                        .toList();

        // ==========================================
        // AVAILABLE CINEMA HALLS
        // ==========================================

        List<Room> cinemaRooms =
                roomRepository.findByAvailableTrue()
                        .stream()
                        .filter(this::isCinemaHall)
                        .sorted(
                                Comparator.comparing(
                                        room -> room.getVenue().getName()
                                )
                        )
                        .toList();

        // ==========================================
        // ACTIVE MOVIES
        // ==========================================

        List<Movie> activeMovies =
                movieRepository.findAll()
                        .stream()
                        .filter(Movie::isActive)
                        .sorted(
                                Comparator.comparing(Movie::getTitle)
                        )
                        .toList();

        // ==========================================
        // SCREENING STATISTICS
        // ==========================================

        long totalScreenings = allScreenings.size();

        long upcomingScreenings =
                allScreenings.stream()
                        .filter(s -> s.getStartTime().isAfter(now))
                        .count();

        long completedScreenings =
                allScreenings.stream()
                        .filter(s -> !s.getEndTime().isAfter(now))
                        .count();

        long ongoingScreenings =
                allScreenings.stream()
                        .filter(s ->
                                !s.getStartTime().isAfter(now)
                                        && s.getEndTime().isAfter(now)
                        )
                        .count();

        // ==========================================
        // RESERVED TICKETS AND REMAINING CAPACITY
        // ==========================================

        Map<Long, Long> reservedTickets = new HashMap<>();

        Map<Long, Long> remainingSeats = new HashMap<>();

        Map<Long, Boolean> hasBookings = new HashMap<>();

        for (EventSession screening : filteredScreenings) {

            Long screeningId = screening.getSessionId();

            Long reserved =
                    bookingRepository.countReservedTickets(
                            screeningId
                    );

            if (reserved == null) {
                reserved = 0L;
            }

            long remaining = Math.max(
                    0L,
                    screening.getRoom().getCapacity() - reserved
            );

            reservedTickets.put(screeningId, reserved);

            remainingSeats.put(screeningId, remaining);

            hasBookings.put(
                    screeningId,
                    !bookingRepository
                            .findByEventSession_SessionId(screeningId)
                            .isEmpty()
            );
        }

        // ==========================================
        // MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute("adminEmail", principal.getName());

        model.addAttribute("screenings", filteredScreenings);

        model.addAttribute("movies", activeMovies);

        model.addAttribute("rooms", cinemaRooms);

        model.addAttribute("totalScreenings", totalScreenings);

        model.addAttribute("upcomingScreenings", upcomingScreenings);

        model.addAttribute("completedScreenings", completedScreenings);

        model.addAttribute("ongoingScreenings", ongoingScreenings);

        model.addAttribute("reservedTickets", reservedTickets);

        model.addAttribute("remainingSeats", remainingSeats);

        model.addAttribute("hasBookings", hasBookings);

        model.addAttribute("keyword", keyword);

        model.addAttribute("status", status);

        model.addAttribute("currentTime", now);

        return "admin/screenings";
    }

    // ==========================================
    // CREATE SCREENING
    // ==========================================

    @PostMapping("/add")
    @Transactional
    public String addScreening(
            @RequestParam Long movieId,
            @RequestParam Long roomId,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE_TIME
            )
            LocalDateTime startTime,

            RedirectAttributes redirectAttributes
    ) {

        Movie movie = movieRepository.findById(movieId)
                .orElse(null);

        Room room = roomRepository.findByIdForUpdate(roomId)
                .orElse(null);

        String validationError =
                validateScreening(
                        movie,
                        room,
                        startTime,
                        null
                );

        if (validationError != null) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    validationError
            );

            return "redirect:/admin/screenings";
        }

        EventSession screening = new EventSession();

        screening.setTitle(movie.getTitle());

        screening.setMovie(movie);

        screening.setRoom(room);

        screening.setStartTime(startTime);

        screening.setEndTime(
                startTime.plusMinutes(
                        movie.getDurationMinutes()
                )
        );

        eventSessionRepository.save(screening);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Screening created successfully."
        );

        return "redirect:/admin/screenings";
    }

    // ==========================================
    // UPDATE SCREENING
    // ==========================================

    @PostMapping("/update/{id}")
    @Transactional
    public String updateScreening(
            @PathVariable Long id,
            @RequestParam Long movieId,
            @RequestParam Long roomId,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE_TIME
            )
            LocalDateTime startTime,

            RedirectAttributes redirectAttributes
    ) {

        EventSession screening =
                eventSessionRepository.findById(id)
                        .orElse(null);

        if (screening == null || screening.getMovie() == null) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Screening not found."
            );

            return "redirect:/admin/screenings";
        }

        Long originalRoomId = screening.getRoom().getRoomId();

        // Lock rooms in a consistent order.

        Long firstRoomId = Math.min(originalRoomId, roomId);
        Long secondRoomId = Math.max(originalRoomId, roomId);

        roomRepository.findByIdForUpdate(firstRoomId);

        if (!firstRoomId.equals(secondRoomId)) {
            roomRepository.findByIdForUpdate(secondRoomId);
        }

        // Refresh the screening after acquiring room locks.

        screening = eventSessionRepository.findById(id)
                .orElse(null);

        if (screening == null) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Screening no longer exists."
            );

            return "redirect:/admin/screenings";
        }

        if (!screening.getStartTime()
                .isAfter(LocalDateTime.now())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Started or completed screenings cannot be edited."
            );

            return "redirect:/admin/screenings";
        }

        if (!bookingRepository
                .findByEventSession_SessionId(id)
                .isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This screening has booking records and cannot be edited."
            );

            return "redirect:/admin/screenings";
        }

        Movie movie = movieRepository.findById(movieId)
                .orElse(null);

        Room room = roomRepository.findById(roomId)
                .orElse(null);

        String validationError =
                validateScreening(
                        movie,
                        room,
                        startTime,
                        id
                );

        if (validationError != null) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    validationError
            );

            return "redirect:/admin/screenings";
        }

        screening.setTitle(movie.getTitle());

        screening.setMovie(movie);

        screening.setRoom(room);

        screening.setStartTime(startTime);

        screening.setEndTime(
                startTime.plusMinutes(
                        movie.getDurationMinutes()
                )
        );

        eventSessionRepository.save(screening);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Screening updated successfully."
        );

        return "redirect:/admin/screenings";
    }

    // ==========================================
    // DELETE SCREENING
    // ==========================================

    @PostMapping("/delete/{id}")
    @Transactional
    public String deleteScreening(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes
    ) {

        EventSession screening =
                eventSessionRepository.findById(id)
                        .orElse(null);

        if (screening == null || screening.getMovie() == null) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Screening not found."
            );

            return "redirect:/admin/screenings";
        }

        roomRepository.findByIdForUpdate(
                screening.getRoom().getRoomId()
        );

        if (!screening.getStartTime()
                .isAfter(LocalDateTime.now())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Started or completed screenings cannot be deleted."
            );

            return "redirect:/admin/screenings";
        }

        if (!bookingRepository
                .findByEventSession_SessionId(id)
                .isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This screening has booking records and cannot be deleted."
            );

            return "redirect:/admin/screenings";
        }

        eventSessionRepository.delete(screening);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Screening deleted successfully."
        );

        return "redirect:/admin/screenings";
    }

    // ==========================================
    // SCREENING VALIDATION
    // ==========================================

    private String validateScreening(
            Movie movie,
            Room room,
            LocalDateTime startTime,
            Long excludedScreeningId
    ) {

        LocalDateTime now = LocalDateTime.now();

        if (movie == null) {
            return "Selected movie does not exist.";
        }

        if (!movie.isActive()) {
            return "Only active movies can be scheduled.";
        }

        if (movie.getDurationMinutes() <= 0) {
            return "The selected movie has an invalid duration.";
        }

        if (room == null) {
            return "Selected cinema room does not exist.";
        }

        if (!room.isAvailable()) {
            return "The selected cinema room is unavailable.";
        }

        if (!isCinemaHall(room)) {
            return "Movie screenings must use a Cinema Hall.";
        }

        if (room.getCapacity() <= 0) {
            return "The cinema room has an invalid capacity.";
        }

        if (startTime == null || !startTime.isAfter(now)) {
            return "Screening start time must be in the future.";
        }

        LocalDateTime endTime =
                startTime.plusMinutes(
                        movie.getDurationMinutes()
                );

        // Check overlapping screenings.

        boolean screeningConflict =
                eventSessionRepository
                        .findOverlappingScreenings(
                                room.getRoomId(),
                                startTime,
                                endTime
                        )
                        .stream()
                        .anyMatch(existing ->
                                !Objects.equals(
                                        existing.getSessionId(),
                                        excludedScreeningId
                                )
                        );

        if (screeningConflict) {
            return "Another screening or event is already scheduled "
                    + "in this cinema hall during the selected time.";
        }

        // Check overlapping room rentals.

        boolean rentalConflict =
                !roomRentalRepository
                        .findOverlappingRentals(
                                room.getRoomId(),
                                startTime,
                                endTime,
                                now
                        )
                        .isEmpty();

        if (rentalConflict) {
            return "The cinema hall has an existing rental "
                    + "during the selected time.";
        }

        return null;
    }

    // ==========================================
    // CINEMA ROOM TYPE VALIDATION
    // ==========================================

    private boolean isCinemaHall(Room room) {

        return room.getRoomType() != null
                && "Cinema Hall".equalsIgnoreCase(
                room.getRoomType().getName()
        );
    }
}