package com.example.cinema.hall;

import com.example.cinema.common.BadRequestException;
import com.example.cinema.common.ConflictException;
import com.example.cinema.common.ResourceNotFoundException;
import com.example.cinema.showtime.ShowtimeRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminHallService {

    private final HallRepository hallRepository;
    private final SeatRepository seatRepository;
    private final ShowtimeRepository showtimeRepository;

    public AdminHallService(HallRepository hallRepository, SeatRepository seatRepository,
                            ShowtimeRepository showtimeRepository) {
        this.hallRepository = hallRepository;
        this.seatRepository = seatRepository;
        this.showtimeRepository = showtimeRepository;
    }

    @Transactional(readOnly = true)
    public List<HallResponse> list() {
        List<Hall> halls = hallRepository.findAll(Sort.by("name"));
        if (halls.isEmpty()) {
            return List.of();
        }
        // Two queries total, regardless of how many halls exist (no N+1).
        Set<Long> usedHallIds = new HashSet<>(showtimeRepository.findHallIdsWithShowtimes());
        Map<Long, List<Seat>> seatsByHall = seatRepository
                .findByHallIdIn(halls.stream().map(Hall::getId).toList()).stream()
                .collect(Collectors.groupingBy(s -> s.getHall().getId()));

        return halls.stream()
                .map(h -> toResponse(h, seatsByHall.getOrDefault(h.getId(), List.of()), usedHallIds.contains(h.getId())))
                .toList();
    }

    @Transactional
    public HallResponse create(HallRequest request) {
        String name = request.name().trim();
        if (hallRepository.existsByNameIgnoreCase(name)) {
            throw duplicateName(name);
        }
        List<String> premium = validatedPremiumRows(request);

        Hall hall = hallRepository.save(new Hall(name));
        List<Seat> seats = seatRepository.saveAll(generateSeats(hall, request.rows(), request.seatsPerRow(), premium));
        return toResponse(hall, seats, false);
    }

    @Transactional
    public HallResponse update(Long id, HallRequest request) {
        Hall hall = hallRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Hall", id));
        String name = request.name().trim();
        if (hallRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw duplicateName(name);
        }
        List<String> premium = validatedPremiumRows(request);

        List<Seat> seats = seatRepository.findByHallIdOrderByRowLabelAscSeatNumberAsc(id);
        HallLayout current = HallLayout.of(seats);
        boolean hasShowtimes = showtimeRepository.existsByHallId(id);
        boolean sameSize = current.rows() == request.rows() && current.seatsPerRow() == request.seatsPerRow();

        // Decide BEFORE changing anything, so a rejected request touches nothing.
        if (!sameSize && hasShowtimes) {
            throw new ConflictException("LAYOUT_LOCKED",
                    "This hall already has showtimes, so its size can't change. You can still rename it and change premium rows.");
        }

        hall.rename(name);
        if (sameSize) {
            Set<String> premiumSet = Set.copyOf(premium);
            seats.forEach(s -> s.changeType(premiumSet.contains(s.getRowLabel()) ? SeatType.PREMIUM : SeatType.STANDARD));
        } else {
            seatRepository.deleteAllByHallId(id);   // safe: no showtimes means no booking_seats reference these seats
            seats = seatRepository.saveAll(generateSeats(hall, request.rows(), request.seatsPerRow(), premium));
        }
        return toResponse(hall, seats, hasShowtimes);
    }

    @Transactional
    public void delete(Long id) {
        Hall hall = hallRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Hall", id));
        if (showtimeRepository.existsByHallId(id)) {
            throw new ConflictException("HALL_IN_USE",
                    "\"" + hall.getName() + "\" has showtimes. Remove them first.");
        }
        seatRepository.deleteAllByHallId(id);
        hallRepository.deleteById(id);
    }

    // ---- helpers ----

    static List<String> rowLabels(int rows) {
        List<String> labels = new ArrayList<>(rows);
        for (int i = 0; i < rows; i++) {
            labels.add(String.valueOf((char) ('A' + i)));
        }
        return labels;
    }

    private List<Seat> generateSeats(Hall hall, int rows, int seatsPerRow, List<String> premiumRows) {
        Set<String> premium = Set.copyOf(premiumRows);
        List<Seat> seats = new ArrayList<>(rows * seatsPerRow);
        for (String label : rowLabels(rows)) {
            SeatType type = premium.contains(label) ? SeatType.PREMIUM : SeatType.STANDARD;
            for (int n = 1; n <= seatsPerRow; n++) {
                seats.add(new Seat(hall, label, n, type));
            }
        }
        return seats;
    }

    private List<String> validatedPremiumRows(HallRequest request) {
        List<String> valid = rowLabels(request.rows());
        List<String> premium = request.premiumRows() == null ? List.of()
                : request.premiumRows().stream().map(r -> r.trim().toUpperCase()).distinct().toList();
        List<String> unknown = premium.stream().filter(r -> !valid.contains(r)).toList();
        if (!unknown.isEmpty()) {
            throw new BadRequestException("Premium row(s) " + unknown + " don't exist in a " + request.rows() + "-row hall");
        }
        return premium;
    }

    private static ConflictException duplicateName(String name) {
        return new ConflictException("DUPLICATE_NAME", "A hall named \"" + name + "\" already exists.");
    }

    private static HallResponse toResponse(Hall hall, List<Seat> seats, boolean hasShowtimes) {
        HallLayout layout = HallLayout.of(seats);
        return new HallResponse(hall.getId(), hall.getName(), layout.rows(), layout.seatsPerRow(),
                seats.size(), layout.premiumRows(), hasShowtimes);
    }
}