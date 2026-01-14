package com.hotelbooking.bookingservice.client;

import com.hotelbooking.bookingservice.client.dto.HotelRoomResponse;
import com.hotelbooking.bookingservice.dto.AvailabilityRequest;
import com.hotelbooking.bookingservice.dto.AvailabilityResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "hotel-service", url = "${feign.client.hotel-service.url}")
public interface HotelServiceClient {

    @GetMapping("/api/rooms/recommend")
    List<HotelRoomResponse> getRecommendedRooms();

    @GetMapping("/api/rooms/available")
    List<HotelRoomResponse> getAvailableRooms();

    @GetMapping("/api/rooms/{roomId}")
    HotelRoomResponse getRoomById(@PathVariable("roomId") Long roomId);

    @PostMapping("/api/rooms/{roomId}/confirm-availability")
    AvailabilityResponse confirmAvailability(
            @PathVariable("roomId") Long roomId,
            @RequestBody AvailabilityRequest request);

    @PostMapping("/api/rooms/{roomId}/release")
    void releaseRoom(
            @PathVariable("roomId") Long roomId,
            @RequestParam("correlationId") String correlationId);
}
