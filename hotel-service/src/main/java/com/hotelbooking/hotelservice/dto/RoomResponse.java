package com.hotelbooking.hotelservice.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class RoomResponse {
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
