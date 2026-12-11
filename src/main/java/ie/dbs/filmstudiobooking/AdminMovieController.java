package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Movie;
import ie.dbs.filmstudiobooking.repository.MovieRepository;
import ie.dbs.filmstudiobooking.service.AuditLogService;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;
import java.util.Locale;

@Controller
@RequestMapping("/admin/movies")
public class AdminMovieController {

    private final MovieRepository movieRepository;
    private final AuditLogService auditLogService;

    public AdminMovieController(
            MovieRepository movieRepository,
            AuditLogService auditLogService) {

        this.movieRepository = movieRepository;
        this.auditLogService = auditLogService;
    }

    // ==========================================
    // DISPLAY ALL MOVIES
    // ==========================================

    @GetMapping({"", "/"})
    public String manageMovies(
            @RequestParam(defaultValue = "") String search,
            Model model,
            Principal principal) {

        List<Movie> allMovies = movieRepository.findAll(
                Sort.by("title").ascending()
        );

        String keyword = search.trim()
                .toLowerCase(Locale.ROOT);

        List<Movie> movies = allMovies.stream()
                .filter(movie ->
                        matches(movie.getTitle(), keyword)
                                ||
                                matches(movie.getGenre(), keyword))
                .toList();

        long activeMovies = allMovies.stream()
                .filter(Movie::isActive)
                .count();

        model.addAttribute(
                "adminEmail", principal.getName());

        model.addAttribute("movies", movies);

        model.addAttribute("search", search);

        model.addAttribute(
                "totalMovies", allMovies.size());

        model.addAttribute(
                "activeMovies", activeMovies);

        model.addAttribute(
                "inactiveMovies",
                allMovies.size() - activeMovies);

        return "admin/movies";
    }

    // ==========================================
    // ADD MOVIE
    // ==========================================

    @Transactional
    @PostMapping("/add")
    public String addMovie(
            @RequestParam String title,
            @RequestParam String genre,
            @RequestParam Integer durationMinutes,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(defaultValue = "") String posterUrl,
            Principal principal,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {

        Movie movie = new Movie();

        try {

            updateMovieDetails(
                    movie,
                    title,
                    genre,
                    durationMinutes,
                    description,
                    posterUrl
            );

            movie.setActive(true);

            movieRepository.saveAndFlush(movie);

            // RECORD AUDIT LOG

            auditLogService.log(
                    principal,
                    "CREATE",
                    "Movie",
                    movie.getMovieId(),
                    null,
                    movieSnapshot(movie),
                    "Movie created: " + movie.getTitle(),
                    request
            );

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Movie added successfully."
            );

        } catch (IllegalArgumentException ex) {

            TransactionAspectSupport
                    .currentTransactionStatus()
                    .setRollbackOnly();

            redirectAttributes.addFlashAttribute(
                    "error", ex.getMessage());

        } catch (DataIntegrityViolationException ex) {

            TransactionAspectSupport
                    .currentTransactionStatus()
                    .setRollbackOnly();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Unable to save movie due to a database constraint."
            );
        }

        return "redirect:/admin/movies";
    }

    // ==========================================
    // EDIT MOVIE
    // ==========================================

    @Transactional
    @PostMapping("/{id}/edit")
    public String editMovie(
            @PathVariable Long id,
            @RequestParam String title,
            @RequestParam String genre,
            @RequestParam Integer durationMinutes,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(defaultValue = "") String posterUrl,
            Principal principal,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {

        Movie movie = findMovie(id);

        String oldValue = movieSnapshot(movie);

        try {

            updateMovieDetails(
                    movie,
                    title,
                    genre,
                    durationMinutes,
                    description,
                    posterUrl
            );

            movieRepository.saveAndFlush(movie);

            // RECORD AUDIT LOG

            auditLogService.log(
                    principal,
                    "UPDATE",
                    "Movie",
                    movie.getMovieId(),
                    oldValue,
                    movieSnapshot(movie),
                    "Movie updated: " + movie.getTitle(),
                    request
            );

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Movie updated successfully."
            );

        } catch (IllegalArgumentException ex) {

            TransactionAspectSupport
                    .currentTransactionStatus()
                    .setRollbackOnly();

            redirectAttributes.addFlashAttribute(
                    "error", ex.getMessage());

        } catch (DataIntegrityViolationException ex) {

            TransactionAspectSupport
                    .currentTransactionStatus()
                    .setRollbackOnly();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Unable to update movie due to a database constraint."
            );
        }

        return "redirect:/admin/movies";
    }

    // ==========================================
    // ACTIVATE OR DEACTIVATE MOVIE
    // ==========================================

    @Transactional
    @PostMapping("/{id}/status")
    public String changeMovieStatus(
            @PathVariable Long id,
            @RequestParam boolean active,
            Principal principal,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {

        Movie movie = findMovie(id);

        boolean oldStatus = movie.isActive();

        if (oldStatus == active) {

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Movie status is already up to date."
            );

            return "redirect:/admin/movies";
        }

        movie.setActive(active);

        movieRepository.saveAndFlush(movie);

        // RECORD AUDIT LOG

        auditLogService.log(
                principal,
                active ? "ACTIVATE" : "DEACTIVATE",
                "Movie",
                movie.getMovieId(),
                String.valueOf(oldStatus),
                String.valueOf(active),
                "Movie status changed: " + movie.getTitle(),
                request
        );

        redirectAttributes.addFlashAttribute(
                "success",
                active
                        ? "Movie activated successfully."
                        : "Movie deactivated successfully."
        );

        return "redirect:/admin/movies";
    }

    // ==========================================
    // FIND MOVIE
    // ==========================================

    private Movie findMovie(Long id) {

        return movieRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Movie not found"
                        ));
    }

    // ==========================================
    // VALIDATE AND UPDATE MOVIE DETAILS
    // ==========================================

    private void updateMovieDetails(
            Movie movie,
            String title,
            String genre,
            Integer durationMinutes,
            String description,
            String posterUrl) {

        if (title == null || title.isBlank()) {

            throw new IllegalArgumentException(
                    "Movie title is required."
            );
        }

        if (title.trim().length() > 255) {

            throw new IllegalArgumentException(
                    "Movie title is too long."
            );
        }

        if (genre == null || genre.isBlank()) {

            throw new IllegalArgumentException(
                    "Movie genre is required."
            );
        }

        if (genre.trim().length() > 255) {

            throw new IllegalArgumentException(
                    "Movie genre is too long."
            );
        }

        if (durationMinutes == null
                || durationMinutes <= 0) {

            throw new IllegalArgumentException(
                    "Enter a valid movie duration."
            );
        }

        if (description.length() > 2000) {

            throw new IllegalArgumentException(
                    "Description cannot exceed 2000 characters."
            );
        }

        if (posterUrl.length() > 1000) {

            throw new IllegalArgumentException(
                    "Poster URL is too long."
            );
        }

        String image = posterUrl.trim();

        if (!image.isEmpty()
                && !image.startsWith("/images/")
                && !image.startsWith("https://")) {

            throw new IllegalArgumentException(
                    "Use a local image path or HTTPS URL."
            );
        }

        movie.setTitle(title.trim());

        movie.setGenre(genre.trim());

        movie.setDurationMinutes(durationMinutes);

        movie.setDescription(description.trim());

        movie.setPosterUrl(
                image.isEmpty() ? null : image
        );
    }

    // ==========================================
    // AUDIT SNAPSHOT
    // ==========================================

    private String movieSnapshot(Movie movie) {

        String snapshot =
                "Title: " + movie.getTitle()
                        + " | Genre: " + movie.getGenre()
                        + " | Duration: "
                        + movie.getDurationMinutes()
                        + " minutes"
                        + " | Active: " + movie.isActive()
                        + " | Description: "
                        + movie.getDescription()
                        + " | Poster: "
                        + movie.getPosterUrl();

        return snapshot.length() > 4000
                ? snapshot.substring(0, 4000)
                : snapshot;
    }

    // ==========================================
    // SEARCH HELPER
    // ==========================================

    private boolean matches(
            String value,
            String keyword) {

        return value != null
                && value.toLowerCase(Locale.ROOT)
                .contains(keyword);
    }
}