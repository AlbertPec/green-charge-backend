package io.github.albertpec.greencharge.charger.api;

import io.github.albertpec.greencharge.charger.ReservationService;
import io.github.albertpec.greencharge.charger.api.dto.CreateReservationRequestDto;
import io.github.albertpec.greencharge.charger.api.dto.ReservationDto;
import io.github.albertpec.greencharge.charger.persistence.Reservation;
import io.github.albertpec.greencharge.common.web.ApiHeaders;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Reservations of the user identified by the {@code X-User-Id} header (a UUID). */
@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationDto create(
            @RequestHeader(ApiHeaders.USER_ID) UUID userId,
            @Valid @RequestBody CreateReservationRequestDto request) {
        Reservation reservation = reservationService.create(
                userId, request.chargerId(), request.startTime(), request.durationHours());
        return ReservationDto.from(reservation);
    }

    @GetMapping
    public List<ReservationDto> list(@RequestHeader(ApiHeaders.USER_ID) UUID userId) {
        return reservationService.findForUser(userId).stream().map(ReservationDto::from).toList();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(
            @RequestHeader(ApiHeaders.USER_ID) UUID userId,
            @PathVariable Long id) {
        reservationService.cancel(userId, id);
    }
}