
package ie.dbs.filmstudiobooking.controller;

import ie.dbs.filmstudiobooking.model.Movie;
import ie.dbs.filmstudiobooking.repository.MovieRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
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

    public AdminMovieController(
            MovieRepository movieRepository) {

        this.movieRepository = movieRepository;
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
                        movie.getTitle()
                                .toLowerCase(Locale.ROOT)
                                .contains(keyword)
                                ||
                                movie.getGenre()
                                        .toLowerCase(Locale.ROOT)
                                        .contains(keyword))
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

    @PostMapping("/add")
    public String addMovie(
            @RequestParam String title,
            @RequestParam String genre,
            @RequestParam Integer durationMinutes,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(defaultValue = "") String posterUrl,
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

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Movie added successfully."
            );

        } catch (IllegalArgumentException ex) {

            redirectAttributes.addFlashAttribute(
                    "error", ex.getMessage());

        } catch (DataIntegrityViolationException ex) {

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

    @PostMapping("/{id}/edit")
    public String editMovie(
            @PathVariable Long id,
            @RequestParam String title,
            @RequestParam String genre,
            @RequestParam Integer durationMinutes,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(defaultValue = "") String posterUrl,
            RedirectAttributes redirectAttributes) {

        Movie movie = findMovie(id);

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

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Movie updated successfully."
            );

        } catch (IllegalArgumentException ex) {

            redirectAttributes.addFlashAttribute(
                    "error", ex.getMessage());

        } catch (DataIntegrityViolationException ex) {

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

    @PostMapping("/{id}/status")
    public String changeMovieStatus(
            @PathVariable Long id,
            @RequestParam boolean active,
            RedirectAttributes redirectAttributes) {

        Movie movie = findMovie(id);

        movie.setActive(active);

        movieRepository.saveAndFlush(movie);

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
}
