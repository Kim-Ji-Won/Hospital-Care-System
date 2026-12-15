package com.hospital.backend.reservation.controller;

import com.hospital.backend.global.auth.Auth;
import com.hospital.backend.reservation.dto.ReservationDtos.*;
import com.hospital.backend.reservation.service.ReservationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
public class ReservationController {
    private final ReservationService reservations;

    public ReservationController(ReservationService reservations) {
        this.reservations = reservations;
    }

    @GetMapping("/api/booking/dates")
    public List<BookingDate> dates(@RequestParam String departmentCode, @RequestParam YearMonth month,
                                   HttpServletRequest request) {
        Auth.require(request, "환자");
        return reservations.dates(departmentCode, month);
    }

    @GetMapping("/api/booking/slots")
    public List<BookingSlot> slots(@RequestParam String departmentCode,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                   HttpServletRequest request) {
        return reservations.slots(departmentCode, date, Auth.require(request, "환자").patientId());
    }

    @PostMapping("/api/me/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public MyReservation create(@Valid @RequestBody CreateReservationRequest body, HttpServletRequest request) {
        return reservations.create(Auth.require(request, "환자").patientId(), body);
    }

    @GetMapping("/api/me/reservations")
    public List<MyReservation> mine(HttpServletRequest request) {
        return reservations.mine(Auth.require(request, "환자").patientId());
    }

    @GetMapping("/api/reservations")
    public DailyReservations daily(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                   LocalDate date, HttpServletRequest request) {
        return reservations.daily(Auth.require(request, "의사", "간호사"), date);
    }

    @GetMapping("/api/reservations/{reservationId}")
    public ReservationItem item(@PathVariable int reservationId, HttpServletRequest request) {
        Auth.require(request, "의사", "간호사");
        return reservations.item(reservationId);
    }

    @PostMapping("/api/reservations/{reservationId}/no-show")
    public ReservationItem noShow(@PathVariable int reservationId, HttpServletRequest request) {
        return reservations.noShow(Auth.require(request, "의사", "간호사"), reservationId);
    }
}
