package com.hotelbooking.hotelservice.exception;

import com.hotelbooking.bookingservice.controller.BookingController;
import com.hotelbooking.bookingservice.dto.BookingRequest;
import com.hotelbooking.bookingservice.service.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты обработки исключений")
class ExceptionHandlerTests {

    private MockMvc mockMvc;

    @Mock
    private BookingService bookingService;

    @InjectMocks
    private BookingController bookingController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(bookingController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("ResourceNotFoundException - должен вернуть 404")
    void handleResourceNotFound_shouldReturn404() throws Exception {
        when(bookingService.getBookingById(any(Long.class), any(String.class)))
                .thenThrow(new ResourceNotFoundException("Booking not found"));

        mockMvc.perform(post("/api/bookings/booking/999")
                        .header("X-User-Id", "1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Booking not found"));
    }

    @Test
    @DisplayName("BadRequestException - должен вернуть 400")
    void handleBadRequest_shouldReturn400() throws Exception {
        BookingRequest invalidRequest = BookingRequest.builder()
                .startDate(LocalDate.now().minusDays(1))
                .endDate(LocalDate.now().plusDays(1))
                .build();

        mockMvc.perform(post("/api/bookings/booking")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"startDate\":\"2023-01-01\",\"endDate\":\"2023-01-01\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("ConflictException - должен вернуть 409")
    void handleConflict_shouldReturn409() throws Exception {
        when(bookingService.createBooking(any(String.class), any(BookingRequest.class)))
                .thenThrow(new IllegalStateException("Room already booked"));

        mockMvc.perform(post("/api/bookings/booking")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roomId\":101,\"startDate\":\"2024-01-01\",\"endDate\":\"2024-01-03\"}"))
                .andExpect(status().isConflict());
    }
}
