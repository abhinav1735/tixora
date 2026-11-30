package com.tixora.service;

import com.tixora.dto.ShowMapper;
import com.tixora.dto.ShowRequest;
import com.tixora.dto.ShowResponse;
import com.tixora.entity.Movie;
import com.tixora.entity.Screen;
import com.tixora.entity.Show;
import com.tixora.exception.ResourceNotFoundException;
import com.tixora.repository.BookingRepository;
import com.tixora.repository.MovieRepository;
import com.tixora.repository.ScreenRepository;
import com.tixora.repository.ShowRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ShowService {
    private static final long SHOW_BUFFER_MINUTES = 15;

    private final ShowRepository showRepository;
    private final MovieRepository movieRepository;
    private final ScreenRepository screenRepository;
    private final BookingRepository bookingRepository;

    public ShowService(ShowRepository showRepository, MovieRepository movieRepository,
            ScreenRepository screenRepository, BookingRepository bookingRepository) {
        this.showRepository = showRepository;
        this.movieRepository = movieRepository;
        this.screenRepository = screenRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional
    public ShowResponse createShow(ShowRequest request) {
        Movie movie = movieRepository.findById(request.getMovieId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Movie with ID " + request.getMovieId() + " does not exist."));
        Screen screen = screenRepository.findById(request.getScreenId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Screen with ID " + request.getScreenId() + " does not exist."));

        validateSchedulable(movie, screen);
        LocalDateTime startAt = request.getStartAt();
        LocalDateTime endAt = startAt.plusMinutes(movie.getDurationMinutes());
        ensureNoScheduleConflict(screen.getId(), startAt, endAt, null);

        Show show = new Show();
        show.setMovie(movie);
        show.setScreen(screen);
        show.setStartAt(startAt);
        show.setEndAt(endAt);
        show.setTicketPrice(request.getTicketPrice());
        show.setActive(true);
        return ShowMapper.toResponse(showRepository.save(show));
    }

    @Transactional
    public ShowResponse updateShow(Long showId, ShowRequest request) {
        Show show = showRepository.findWithDetailsById(showId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Show with ID " + showId + " does not exist."));

        // Existing bookings retain their historical show schedule and ticket context.
        // Do not mutate the show once a booking row references it.
        if (bookingRepository.countByShow_Id(showId) > 0) {
            throw new IllegalStateException(
                    "This show cannot be edited because bookings already exist. "
                    + "Deactivate it and create a replacement show instead.");
        }
        if (!show.isActive()) {
            throw new IllegalStateException("An inactive show cannot be edited.");
        }

        Movie movie = movieRepository.findById(request.getMovieId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Movie with ID " + request.getMovieId() + " does not exist."));
        Screen screen = screenRepository.findById(request.getScreenId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Screen with ID " + request.getScreenId() + " does not exist."));

        validateSchedulable(movie, screen);
        LocalDateTime startAt = request.getStartAt();
        LocalDateTime endAt = startAt.plusMinutes(movie.getDurationMinutes());
        ensureNoScheduleConflict(screen.getId(), startAt, endAt, showId);

        show.setMovie(movie);
        show.setScreen(screen);
        show.setStartAt(startAt);
        show.setEndAt(endAt);
        show.setTicketPrice(request.getTicketPrice());

        return ShowMapper.toResponse(showRepository.save(show));
    }

    public List<ShowResponse> getShowsByScreen(Long screenId) {
        if (!screenRepository.existsById(screenId)) {
            throw new ResourceNotFoundException(
                    "Screen with ID " + screenId + " does not exist.");
        }
        return showRepository
                .findByScreenIdAndActiveTrueAndEndAtAfterOrderByStartAtAsc(
                        screenId, LocalDateTime.now())
                .stream().map(ShowMapper::toResponse).toList();
    }

    public List<ShowResponse> getShowsByMovie(Long movieId) {
        if (!movieRepository.existsById(movieId)) {
            throw new ResourceNotFoundException(
                    "Movie with ID " + movieId + " does not exist.");
        }
        return showRepository
                .findByMovieIdAndActiveTrueAndEndAtAfterOrderByStartAtAsc(
                        movieId, LocalDateTime.now())
                .stream().map(ShowMapper::toResponse).toList();
    }

    public List<ShowResponse> getAllShowsForAdmin() {
        return showRepository.findAll().stream()
                .sorted(java.util.Comparator.comparing(Show::getStartAt))
                .map(ShowMapper::toResponse).toList();
    }

    @Transactional
    public void deleteShow(Long showId) {
        Show show = showRepository.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Show with ID " + showId + " does not exist."));
        show.setActive(false);
        showRepository.save(show);
    }

    @Transactional
    public int deactivateEndedShows() {
        List<Show> endedShows = showRepository
                .findByActiveTrueAndEndAtLessThanEqual(LocalDateTime.now());
        endedShows.forEach(show -> show.setActive(false));
        showRepository.saveAll(endedShows);
        return endedShows.size();
    }

    private void validateSchedulable(Movie movie, Screen screen) {
        if (movie.getDurationMinutes() == null || movie.getDurationMinutes() <= 0) {
            throw new IllegalStateException(
                    "Movie duration must be configured before scheduling a show.");
        }
        if (!screen.isActive() || !screen.getTheatre().isActive()) {
            throw new IllegalStateException(
                    "A show can only be scheduled in an active screen and theatre.");
        }
    }

    private void ensureNoScheduleConflict(Long screenId, LocalDateTime startAt,
            LocalDateTime endAt, Long excludeShowId) {
        LocalDateTime conflictStart = startAt.minusMinutes(SHOW_BUFFER_MINUTES);
        LocalDateTime conflictEnd = endAt.plusMinutes(SHOW_BUFFER_MINUTES);
        if (showRepository.existsOverlappingShow(
                screenId, conflictStart, conflictEnd, excludeShowId)) {
            throw new IllegalStateException(
                    "This screen already has a show scheduled during this time "
                    + "or does not have the required 15-minute buffer.");
        }
    }
}
