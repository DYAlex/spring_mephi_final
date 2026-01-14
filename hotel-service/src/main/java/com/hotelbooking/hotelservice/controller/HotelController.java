package com.hotelbooking.hotelservice.controller;

import com.hotelbooking.hotelservice.dto.HotelRequest;
import com.hotelbooking.hotelservice.dto.HotelResponse;
import com.hotelbooking.hotelservice.dto.RoomResponse;
import com.hotelbooking.hotelservice.service.HotelService;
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
@RequestMapping("/api/hotels")
@RequiredArgsConstructor
@Tag(name = "Hotel Management", description = "API for hotel operations")
@SecurityRequirement(name = "bearerAuth")
public class HotelController {

    private final HotelService hotelService;
    private final RoomService roomService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new hotel", description = "Admin only")
    public HotelResponse createHotel(@Valid @RequestBody HotelRequest request) {
        return hotelService.createHotel(request);
    }

    @GetMapping
    @Operation(summary = "Get all hotels", description = "Available for all authenticated users")
    public List<HotelResponse> getAllHotels() {
        return hotelService.getAllHotels();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get hotel by ID", description = "Available for all authenticated users")
    public HotelResponse getHotelById(@PathVariable Long id) {
        return hotelService.getHotelById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update hotel", description = "Admin only")
    public HotelResponse updateHotel(@PathVariable Long id, @Valid @RequestBody HotelRequest request) {
        return hotelService.updateHotel(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete hotel", description = "Admin only")
    public void deleteHotel(@PathVariable Long id) {
        hotelService.deleteHotel(id);
    }

    @GetMapping("/{hotelId}/rooms")
    @Operation(summary = "Get rooms by hotel ID", description = "Available for all authenticated users")
    public List<RoomResponse> getRoomsByHotel(@PathVariable Long hotelId) {
        return roomService.getRoomsByHotelId(hotelId);
    }

    @GetMapping("/{hotelId}/statistics")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get room statistics for hotel", description = "Admin only")
    public List<RoomService.RoomStatistics> getRoomStatistics(@PathVariable Long hotelId) {
        return roomService.getRoomStatistics(hotelId);
    }
}
