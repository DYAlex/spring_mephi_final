package com.hotelbooking.bookingservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelbooking.bookingservice.client.HotelServiceClient;
import com.hotelbooking.bookingservice.client.dto.HotelRoomResponse;
import com.hotelbooking.bookingservice.dto.BookingRequest;
import com.hotelbooking.bookingservice.dto.BookingResponse;
import com.hotelbooking.bookingservice.model.Booking;
import com.hotelbooking.bookingservice.model.User;
import com.hotelbooking.bookingservice.service.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
@Transactional
@DisplayName("Booking Controller Tests")
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BookingService bookingService;

    @MockBean
    private HotelServiceClient hotelServiceClient;

    private BookingRequest bookingRequest;
    private BookingResponse bookingResponse;

    @BeforeEach
    void setUp() {
        bookingRequest = BookingRequest.builder()
                .roomId(101L)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(3))
                .autoSelect(false)
                .build();

        bookingResponse = BookingResponse.builder()
                .id(1L)
                .roomId(101L)
                .hotelId(1L)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(3))
                .status(Booking.Status.CONFIRMED)
                .totalPrice(200.0)
                .userId(1L)
                .username("testuser")
                .build();
    }

    @Nested
    @DisplayName("Booking Creation Tests")
    class BookingCreationTests {

        @Test
        @WithMockUser(username = "testuser", roles = "USER")
        @DisplayName("POST /api/bookings/booking - Should create booking successfully")
        void createBooking_Success() throws Exception {
            when(bookingService.createBooking(eq("testuser"), any(BookingRequest.class)))
                    .thenReturn(bookingResponse);

            mockMvc.perform(post("/api/bookings/booking")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(bookingRequest)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.status").value("CONFIRMED"))
                    .andExpect(jsonPath("$.totalPrice").value(200.0));

            verify(bookingService).createBooking(eq("testuser"), any(BookingRequest.class));
        }

        @Test
        @WithMockUser(username = "testuser", roles = "USER")
        @DisplayName("POST /api/bookings/booking - Should return 400 for invalid dates")
        void createBooking_InvalidDates() throws Exception {
            BookingRequest invalidRequest = BookingRequest.builder()
                    .roomId(101L)
                    .startDate(LocalDate.now().plusDays(3))
                    .endDate(LocalDate.now().plusDays(1)) // End before start
                    .build();

            mockMvc.perform(post("/api/bookings/booking")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @WithMockUser(username = "testuser", roles = "USER")
        @DisplayName("POST /api/bookings/booking - Should create booking with auto-select")
        void createBooking_AutoSelect_Success() throws Exception {
            BookingRequest autoSelectRequest = BookingRequest.builder()
                    .startDate(LocalDate.now().plusDays(1))
                    .endDate(LocalDate.now().plusDays(3))
                    .autoSelect(true)
                    .build();

            when(bookingService.createBooking(eq("testuser"), any(BookingRequest.class)))
                    .thenReturn(bookingResponse);

            mockMvc.perform(post("/api/bookings/booking")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(autoSelectRequest)))
                    .andExpect(status().isCreated());

            verify(bookingService).createBooking(eq("testuser"), any(BookingRequest.class));
        }

        @Test
        @DisplayName("POST /api/bookings/booking - Should return 401 for unauthenticated user")
        void createBooking_Unauthenticated() throws Exception {
            mockMvc.perform(post("/api/bookings/booking")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(bookingRequest)))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("Booking Retrieval Tests")
    class BookingRetrievalTests {

        @Test
        @WithMockUser(username = "testuser", roles = "USER")
        @DisplayName("GET /api/bookings/bookings - Should get user bookings")
        void getUserBookings_Success() throws Exception {
            when(bookingService.getUserBookings("testuser"))
                    .thenReturn(List.of(bookingResponse));

            mockMvc.perform(get("/api/bookings/bookings")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value(1))
                    .andExpect(jsonPath("$[0].username").value("testuser"));

            verify(bookingService).getUserBookings("testuser");
        }

        @Test
        @WithMockUser(username = "testuser", roles = "USER")
        @DisplayName("GET /api/bookings/booking/{id} - Should get specific booking")
        void getBookingById_Success() throws Exception {
            when(bookingService.getBookingById(1L, "testuser"))
                    .thenReturn(bookingResponse);

            mockMvc.perform(get("/api/bookings/booking/{id}", 1L)
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1L));

            verify(bookingService).getBookingById(1L, "testuser");
        }

        @Test
        @WithMockUser(username = "otheruser", roles = "USER")
        @DisplayName("GET /api/bookings/booking/{id} - Should return 403 for other user's booking")
        void getBookingById_AccessDenied() throws Exception {
            when(bookingService.getBookingById(1L, "otheruser"))
                    .thenThrow(new RuntimeException("Access denied"));

            mockMvc.perform(get("/api/bookings/booking/{id}", 1L)
                            .with(csrf()))
                    .andExpect(status().isForbidden());
        }

        @Test
        @WithMockUser(username = "admin", roles = "ADMIN")
        @DisplayName("GET /api/bookings/all - Admin should get all bookings")
        void getAllBookings_Admin_Success() throws Exception {
            when(bookingService.getAllBookings("admin"))
                    .thenReturn(List.of(bookingResponse));

            mockMvc.perform(get("/api/bookings/all")
                            .with(csrf()))
                    .andExpect(status().isOk());

            verify(bookingService).getAllBookings("admin");
        }
    }

    @Nested
    @DisplayName("Booking Cancellation Tests")
    class BookingCancellationTests {

        @Test
        @WithMockUser(username = "testuser", roles = "USER")
        @DisplayName("DELETE /api/bookings/booking/{id} - Should cancel booking")
        void cancelBooking_Success() throws Exception {
            bookingResponse.setStatus(Booking.Status.CANCELLED);
            when(bookingService.cancelBooking(1L, "testuser"))
                    .thenReturn(bookingResponse);

            mockMvc.perform(delete("/api/bookings/booking/{id}", 1L)
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CANCELLED"));

            verify(bookingService).cancelBooking(1L, "testuser");
        }

        @Test
        @WithMockUser(username = "otheruser", roles = "USER")
        @DisplayName("DELETE /api/bookings/booking/{id} - Should return 403 for other user's booking")
        void cancelBooking_AccessDenied() throws Exception {
            when(bookingService.cancelBooking(1L, "otheruser"))
                    .thenThrow(new RuntimeException("Access denied"));

            mockMvc.perform(delete("/api/bookings/booking/{id}", 1L)
                            .with(csrf()))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("Concurrent Booking Tests")
    class ConcurrentBookingTests {

        @Test
        @WithMockUser(username = "user1", roles = "USER")
        @DisplayName("Should handle concurrent booking attempts")
        void concurrentBookings() throws Exception {
            // Mock Hotel Service to simulate availability check
            HotelRoomResponse roomResponse = HotelRoomResponse.builder()
                    .id(101L)
                    .hotelId(1L)
                    .price(100.0)
                    .available(true)
                    .timesBooked(5)
                    .build();

            when(hotelServiceClient.getRoomById(anyLong())).thenReturn(roomResponse);

            // Multiple concurrent requests
            Runnable bookingTask = () -> {
                try {
                    mockMvc.perform(post("/api/bookings/booking")
                                    .with(csrf())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(bookingRequest)))
                            .andExpect(status().isCreated());
                } catch (Exception e) {
                    e.printStackTrace();
                }
            };

            // Execute concurrent requests
            Thread thread1 = new Thread(bookingTask);
            Thread thread2 = new Thread(bookingTask);

            thread1.start();
            thread2.start();

            thread1.join();
            thread2.join();

            // Verify proper handling
            verify(bookingService, atLeast(1)).createBooking(anyString(), any(BookingRequest.class));
        }
    }

    @Nested
    @DisplayName("Saga Pattern Tests")
    class SagaPatternTests {

        @Test
        @WithMockUser(username = "testuser", roles = "USER")
        @DisplayName("Should handle Hotel Service failure with compensation")
        void createBooking_HotelServiceFailure() throws Exception {
            when(bookingService.createBooking(eq("testuser"), any(BookingRequest.class)))
                    .thenThrow(new RuntimeException("Hotel service unavailable"));

            mockMvc.perform(post("/api/bookings/booking")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(bookingRequest)))
                    .andExpect(status().isBadRequest());

            verify(bookingService).createBooking(eq("testuser"), any(BookingRequest.class));
        }
    }
}
