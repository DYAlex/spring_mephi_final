package com.hotelbooking.bookingservice.dto;

import com.hotelbooking.bookingservice.model.Booking.Status;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingResponse {
    private Long id;
    private Long userId;
    private String username;
    private Long roomId;
    private Long hotelId;
    private String hotelName;
    private String roomNumber;
    private LocalDate startDate;
    private LocalDate endDate;
    private Status status;
    private Double totalPrice;
    private String correlationId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
