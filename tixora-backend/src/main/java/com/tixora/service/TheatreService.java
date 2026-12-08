package com.tixora.service;

import com.tixora.dto.TheatreRequest;
import com.tixora.entity.Theatre;
import com.tixora.exception.DuplicateTheatreException;
import com.tixora.repository.TheatreRepository;
import com.tixora.repository.ScreenRepository;
import com.tixora.repository.ShowRepository;
import com.tixora.entity.Screen;
import com.tixora.entity.Show;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TheatreService {
    private final TheatreRepository theatreRepository;
    private final ScreenRepository screenRepository;
    private final ShowRepository showRepository;

    public TheatreService(TheatreRepository theatreRepository,
            ScreenRepository screenRepository, ShowRepository showRepository) {
        this.theatreRepository = theatreRepository;
        this.screenRepository = screenRepository;
        this.showRepository = showRepository;
    }

    // Customer-facing reads expose active theatres only.
    public List<Theatre> getAllTheatres() {
        return theatreRepository.findByActiveTrue();
    }

    public List<Theatre> getTheatresByCity(String city) {
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("City is required.");
        }
        return theatreRepository.findByCityIgnoreCaseAndActiveTrue(city.trim());
    }

    public Theatre getTheatreById(Long id) {
        return theatreRepository.findByIdAndActiveTrue(id).orElse(null);
    }

    @Transactional
    public Theatre createTheatre(TheatreRequest request) {
        String name = request.getName().trim();
        String city = request.getCity().trim();
        String address = request.getAddress().trim();

        Theatre existing = theatreRepository.findByNameIgnoreCaseAndCityIgnoreCase(name, city)
                .orElse(null);
        if (existing != null) {
            if (existing.isActive()) {
                throw new DuplicateTheatreException(
                        "A theatre with the same name in this city already exists.");
            }
            existing.setAddress(address);
            existing.setActive(true);
            return theatreRepository.save(existing);
        }

        Theatre theatre = new Theatre();
        theatre.setName(name);
        theatre.setCity(city);
        theatre.setAddress(address);
        theatre.setActive(true);
        return theatreRepository.save(theatre);
    }

    @Transactional
    public Theatre updateTheatre(Long id, TheatreRequest request) {
        Theatre existingTheatre = theatreRepository.findById(id).orElse(null);
        if (existingTheatre == null) return null;

        String name = request.getName().trim();
        String city = request.getCity().trim();
        String address = request.getAddress().trim();

        boolean duplicateExists =
                theatreRepository.existsByNameIgnoreCaseAndCityIgnoreCase(name, city)
                && (!existingTheatre.getName().equalsIgnoreCase(name)
                || !existingTheatre.getCity().equalsIgnoreCase(city));

        if (duplicateExists) {
            throw new DuplicateTheatreException(
                    "Another theatre with the same name in this city already exists.");
        }

        existingTheatre.setName(name);
        existingTheatre.setCity(city);
        existingTheatre.setAddress(address);
        return theatreRepository.save(existingTheatre);
    }

    @Transactional
    public boolean deleteTheatre(Long id) {
        Theatre theatre = theatreRepository.findById(id).orElse(null);
        if (theatre == null) return false;
        theatre.setActive(false);
        theatreRepository.save(theatre);

        // Archive dependent screens and shows so no future booking can use this venue.
        List<Screen> screens = screenRepository.findByTheatreId(theatre.getId());
        for (Screen screen : screens) {
            List<Show> shows = showRepository.findByScreenIdOrderByStartAtAsc(screen.getId());
            shows.forEach(show -> show.setActive(false));
            showRepository.saveAll(shows);
        }
        return true;
    }
}
