package com.tixora.repository;

import com.tixora.entity.Theatre;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TheatreRepository extends JpaRepository<Theatre, Long> {
    List<Theatre> findByCityIgnoreCase(String city);
    List<Theatre> findByActiveTrue();
    List<Theatre> findByCityIgnoreCaseAndActiveTrue(String city);
    Optional<Theatre> findByIdAndActiveTrue(Long id);

    boolean existsByNameIgnoreCaseAndCityIgnoreCase(String name, String city);
    Optional<Theatre> findByNameIgnoreCaseAndCityIgnoreCase(String name, String city);
}
