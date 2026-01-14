package com.hotelbooking.bookingservice.controller;

import com.hotelbooking.bookingservice.dto.BookingRequest;
import com.hotelbooking.bookingservice.dto.BookingResponse;
import com.hotelbooking.bookingservice.service.BookingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Tag(name = "Booking Management", description = "API for booking operations")
@SecurityRequirement(name = "bearerAuth")
public class BookingController {

    private final BookingService bookingService;

    @PostMapping("/booking")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Create a new booking",
            description = "User can create booking with autoSelect option")
    public BookingResponse createBooking(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody BookingRequest request) {
        return bookingService.createBooking(userDetails.getUsername(), request);
    }

    @GetMapping("/bookings")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Get user's bookings", description = "User can see only their own bookings")
    public List<BookingResponse> getUserBookings(
            @AuthenticationPrincipal UserDetails userDetails) {
        return bookingService.getUserBookings(userDetails.getUsername());
    }

    @GetMapping("/booking/{id}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Get booking by ID", description = "User can see only their own booking")
    public BookingResponse getBookingById(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        return bookingService.getBookingById(id, userDetails.getUsername());
    }

    @DeleteMapping("/booking/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "Cancel booking", description = "User can cancel their own booking")
    public void cancelBooking(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long id) {
        bookingService.cancelBooking(id, userDetails.getUsername());
    }

    @GetMapping("/admin/bookings")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all bookings", description = "Admin can see all bookings")
    public List<BookingResponse> getAllBookings(
            @AuthenticationPrincipal UserDetails userDetails) {
        return bookingService.getAllBookings(userDetails.getUsername());
    }
}
