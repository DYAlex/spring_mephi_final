package com.hotelbooking.bookingservice.client.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HotelRoomResponse {
    private Long id;
    private Long hotelId;
    private String hotelName;
    private String number;
    private String type;
    private Double price;
    private Integer capacity;
    private Boolean available;
    private Integer timesBooked;
    private String description;
    private LocalDateTime createdAt;
}
