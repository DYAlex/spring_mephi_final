package com.hotelbooking.hotelservice.controller;

import com.hotelbooking.hotelservice.dto.*;
import com.hotelbooking.hotelservice.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@Tag(name = "Room Management", description = "API for room operations")
@SecurityRequirement(name = "bearerAuth")
public class RoomController {

    private final RoomService roomService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new room", description = "Admin only")
    public RoomResponse createRoom(@Valid @RequestBody RoomRequest request) {
        return roomService.createRoom(request);
    }

    @GetMapping
    @Operation(summary = "Get all rooms", description = "Available for all authenticated users")
    public List<RoomResponse> getAllRooms() {
        return roomService.getAllRooms();
    }

    @GetMapping("/available")
    @Operation(summary = "Get all available rooms", description = "Available for all authenticated users")
    public List<RoomResponse> getAvailableRooms() {
        return roomService.getAvailableRooms();
    }

    @GetMapping("/recommend")
    @Operation(summary = "Get recommended rooms", description = "Available for all authenticated users. Rooms are sorted by timesBooked (ascending)")
    public List<RoomResponse> getRecommendedRooms() {
        return roomService.getRecommendedRooms();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get room by ID", description = "Available for all authenticated users")
    public RoomResponse getRoomById(@PathVariable Long id) {
        return roomService.getRoomById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update room", description = "Admin only")
    public RoomResponse updateRoom(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return roomService.updateRoom(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete room", description = "Admin only")
    public void deleteRoom(@PathVariable Long id) {
        roomService.deleteRoom(id);
    }

    // Внутренний эндпоинт для подтверждения доступности (вызывается Booking Service)
    @PostMapping("/{id}/confirm-availability")
    @Operation(summary = "Confirm room availability", description = "Internal endpoint for booking service")
    public AvailabilityResponse confirmAvailability(@PathVariable Long id,
                                                    @Valid @RequestBody AvailabilityRequest request) {
        return roomService.confirmAvailability(id, request);
    }

    // Внутренний эндпоинт для освобождения номера (компенсирующее действие)
    @PostMapping("/{id}/release")
    @Operation(summary = "Release room lock", description = "Internal endpoint for booking service compensation")
    public void releaseRoom(@PathVariable Long id, @RequestParam String correlationId) {
        roomService.releaseRoom(id, correlationId);
    }
}
