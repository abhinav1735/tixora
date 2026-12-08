
package com.tixora.service;

import com.tixora.entity.Movie;
import com.tixora.repository.MovieRepository;
import com.tixora.repository.ShowRepository;
import com.tixora.entity.Show;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.tixora.exception.DuplicateMovieException;

import com.tixora.dto.MovieRequest;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class MovieService {

    private final MovieRepository movieRepository;
    private final ShowRepository showRepository;

    public MovieService(MovieRepository movieRepository, ShowRepository showRepository) {
        this.movieRepository = movieRepository;
        this.showRepository = showRepository;
    }

    public List<Movie> getAllMovies() {
        return movieRepository.findByActiveTrue();
    }

    public Movie getMovieById(Long id) {
        return movieRepository.findByIdAndActiveTrue(id).orElse(null);
    }



    @Transactional
    public Movie createMovie(MovieRequest request) {
        String title = request.getTitle().trim();
        String genre = request.getGenre().trim();
        String language = request.getLanguage().trim();
        Integer duration = request.getDurationMinutes();

        Movie existing = movieRepository
                .findByTitleIgnoreCaseAndGenreIgnoreCaseAndLanguageIgnoreCaseAndDurationMinutes(
                        title, genre, language, duration)
                .orElse(null);
        if (existing != null) {
            if (existing.isActive()) {
                throw new DuplicateMovieException(
                        "A movie with the same title, genre, language, and duration already exists.");
            }
            existing.setActive(true);
            existing.setRating(request.getRating());
            return movieRepository.save(existing);
        }

        Movie movie = new Movie();
        movie.setTitle(title);
        movie.setGenre(genre);
        movie.setLanguage(language);
        movie.setDurationMinutes(duration);
        movie.setRating(request.getRating());
        movie.setActive(true);
        return movieRepository.save(movie);
    }

    @Transactional
    public Movie updateMovie(Long id, MovieRequest request) {

        Movie existingMovie = movieRepository.findById(id)
                .orElse(null);

        if (existingMovie == null) {
            return null;
        }

        String title = request.getTitle().trim();
        String genre = request.getGenre().trim();
        String language = request.getLanguage().trim();
        Integer duration = request.getDurationMinutes();

        boolean duplicateExists =
                movieRepository
                        .existsByTitleIgnoreCaseAndGenreIgnoreCaseAndLanguageIgnoreCaseAndDurationMinutesAndIdNot(
                                title,
                                genre,
                                language,
                                duration,
                                id
                        );

        if (duplicateExists) {
            throw new DuplicateMovieException(
                    "Another movie with the same title, genre, language, and duration already exists."
            );
        }

        existingMovie.setTitle(title);
        existingMovie.setGenre(genre);
        existingMovie.setLanguage(language);
        existingMovie.setDurationMinutes(duration);
        existingMovie.setRating(request.getRating());

        return movieRepository.save(existingMovie);
    }



    @Transactional
    public boolean deleteMovie(Long id) {
        Movie movie = movieRepository.findById(id).orElse(null);
        if (movie == null || !movie.isActive()) return false;

        movie.setActive(false);
        movieRepository.save(movie);

        List<Show> relatedShows = showRepository.findByMovieIdOrderByStartAtAsc(id);
        relatedShows.forEach(show -> show.setActive(false));
        showRepository.saveAll(relatedShows);
        return true;
    }
}
