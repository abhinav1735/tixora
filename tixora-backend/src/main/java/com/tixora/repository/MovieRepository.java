package com.tixora.repository;

import com.tixora.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MovieRepository extends JpaRepository<Movie, Long> {

    List<Movie> findByActiveTrue();

    Optional<Movie> findByIdAndActiveTrue(Long id);

    Optional<Movie> findByTitleIgnoreCaseAndGenreIgnoreCaseAndLanguageIgnoreCaseAndDurationMinutes(
            String title,
            String genre,
            String language,
            Integer durationMinutes
    );

    boolean existsByTitleIgnoreCaseAndGenreIgnoreCaseAndLanguageIgnoreCaseAndDurationMinutes(
            String title,
            String genre,
            String language,
            Integer durationMinutes
    );

    boolean existsByTitleIgnoreCaseAndGenreIgnoreCaseAndLanguageIgnoreCaseAndDurationMinutesAndIdNot(
            String title,
            String genre,
            String language,
            Integer durationMinutes,
            Long id
    );
}
