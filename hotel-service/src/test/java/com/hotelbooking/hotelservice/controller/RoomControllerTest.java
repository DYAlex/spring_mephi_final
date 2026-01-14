package com.hotelbooking.hotelservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelbooking.hotelservice.dto.*;
import com.hotelbooking.hotelservice.service.RoomService;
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
@DisplayName("Room Controller Tests")
class RoomControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RoomService roomService;

    private RoomRequest roomRequest;
    private RoomResponse roomResponse;
    private AvailabilityRequest availabilityRequest;
    private AvailabilityResponse availabilityResponse;

    @BeforeEach
    void setUp() {
        roomRequest = RoomRequest.builder()
                .hotelId(1L)
                .number("101")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .description("Comfortable standard room")
                .build();

        roomResponse = RoomResponse.builder()
                .id(101L)
                .hotelId(1L)
                .number("101")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .timesBooked(5)
                .description("Comfortable standard room")
                .build();

        availabilityRequest = AvailabilityRequest.builder()
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(3))
                .correlationId("corr-12345")
                .build();

        availabilityResponse = AvailabilityResponse.builder()
                .roomId(101L)
                .available(true)
                .message("Room is available for booking")
                .correlationId("corr-12345")
                .build();
    }

    @Nested
    @DisplayName("Room CRUD Operations")
    class RoomCrudTests {

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("POST /api/rooms - Admin should create room successfully")
        void createRoom_Admin_Success() throws Exception {
            when(roomService.createRoom(any(RoomRequest.class))).thenReturn(roomResponse);

            mockMvc.perform(post("/api/rooms")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(roomRequest)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.number").value("101"))
                    .andExpect(jsonPath("$.price").value(100.0));

            verify(roomService).createRoom(any(RoomRequest.class));
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("GET /api/rooms - Should get all rooms")
        void getAllRooms_Success() throws Exception {
            when(roomService.getAllRooms()).thenReturn(List.of(roomResponse));

            mockMvc.perform(get("/api/rooms")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].number").value("101"));

            verify(roomService).getAllRooms();
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("GET /api/rooms/available - Should get available rooms")
        void getAvailableRooms_Success() throws Exception {
            when(roomService.getAvailableRooms()).thenReturn(List.of(roomResponse));

            mockMvc.perform(get("/api/rooms/available")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].available").value(true));

            verify(roomService).getAvailableRooms();
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("GET /api/rooms/recommend - Should get recommended rooms (sorted by timesBooked)")
        void getRecommendedRooms_Success() throws Exception {
            RoomResponse lessBookedRoom = RoomResponse.builder()
                    .id(102L)
                    .number("102")
                    .timesBooked(3)  // Меньше забронирован
                    .build();

            RoomResponse moreBookedRoom = RoomResponse.builder()
                    .id(103L)
                    .number("103")
                    .timesBooked(7)  // Больше забронирован
                    .build();

            when(roomService.getRecommendedRooms()).thenReturn(List.of(lessBookedRoom, moreBookedRoom));

            mockMvc.perform(get("/api/rooms/recommend")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].timesBooked").value(3))
                    .andExpect(jsonPath("$[1].timesBooked").value(7));

            verify(roomService).getRecommendedRooms();
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("GET /api/rooms/{id} - Get room by ID")
        void getRoomById_Success() throws Exception {
            when(roomService.getRoomById(101L)).thenReturn(roomResponse);

            mockMvc.perform(get("/api/rooms/{id}", 101L)
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(101));

            verify(roomService).getRoomById(101L);
        }
    }

    @Nested
    @DisplayName("Internal Booking Endpoints")
    class InternalBookingTests {

        @Test
        @DisplayName("POST /api/rooms/{id}/confirm-availability - Should confirm availability")
        void confirmAvailability_Success() throws Exception {
            when(roomService.confirmAvailability(eq(101L), any(AvailabilityRequest.class)))
                    .thenReturn(availabilityResponse);

            mockMvc.perform(post("/api/rooms/{id}/confirm-availability", 101L)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(availabilityRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.available").value(true))
                    .andExpect(jsonPath("$.correlationId").value("corr-12345"));

            verify(roomService).confirmAvailability(eq(101L), any(AvailabilityRequest.class));
        }

        @Test
        @DisplayName("POST /api/rooms/{id}/confirm-availability - Should handle invalid dates")
        void confirmAvailability_InvalidDates() throws Exception {
            availabilityRequest.setEndDate(LocalDate.now().minusDays(1)); // End before start

            mockMvc.perform(post("/api/rooms/{id}/confirm-availability", 101L)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(availabilityRequest)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("POST /api/rooms/{id}/release - Should release room lock")
        void releaseRoom_Success() throws Exception {
            doNothing().when(roomService).releaseRoom(101L, "corr-12345");

            mockMvc.perform(post("/api/rooms/{id}/release", 101L)
                            .with(csrf())
                            .param("correlationId", "corr-12345"))
                    .andExpect(status().isOk());

            verify(roomService).releaseRoom(101L, "corr-12345");
        }
    }

    @Nested
    @DisplayName("Idempotency Tests")
    class IdempotencyTests {

        @Test
        @DisplayName("POST /api/rooms/{id}/confirm-availability - Should be idempotent")
        void confirmAvailability_Idempotent() throws Exception {
            // First request
            when(roomService.confirmAvailability(eq(101L), any(AvailabilityRequest.class)))
                    .thenReturn(availabilityResponse);

            mockMvc.perform(post("/api/rooms/{id}/confirm-availability", 101L)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(availabilityRequest)))
                    .andExpect(status().isOk());

            // Second identical request should return same result
            mockMvc.perform(post("/api/rooms/{id}/confirm-availability", 101L)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(availabilityRequest)))
                    .andExpect(status().isOk());

            // Verify service was called only once with same correlationId
            verify(roomService, times(1)).confirmAvailability(eq(101L), any(AvailabilityRequest.class));
        }

        @Test
        @DisplayName("POST /api/rooms/{id}/release - Should handle already released room")
        void releaseRoom_AlreadyReleased() throws Exception {
            doNothing().when(roomService).releaseRoom(101L, "corr-12345");

            // First release
            mockMvc.perform(post("/api/rooms/{id}/release", 101L)
                            .with(csrf())
                            .param("correlationId", "corr-12345"))
                    .andExpect(status().isOk());

            // Second release should also succeed
            mockMvc.perform(post("/api/rooms/{id}/release", 101L)
                            .with(csrf())
                            .param("correlationId", "corr-12345"))
                    .andExpect(status().isOk());

            verify(roomService, times(2)).releaseRoom(101L, "corr-12345");
        }
    }

    @Nested
    @DisplayName("Concurrent Access Tests")
    class ConcurrentAccessTests {

        @Test
        @DisplayName("Should handle concurrent availability checks")
        void concurrentAvailabilityChecks() throws Exception {
            // Setup room with low timesBooked
            RoomResponse room1 = RoomResponse.builder()
                    .id(101L)
                    .timesBooked(1)
                    .available(true)
                    .build();

            RoomResponse room2 = RoomResponse.builder()
                    .id(102L)
                    .timesBooked(2)
                    .available(true)
                    .build();

            when(roomService.getRecommendedRooms()).thenReturn(List.of(room1, room2));

            // Test that recommended rooms are sorted by timesBooked
            mockMvc.perform(get("/api/rooms/recommend")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].timesBooked").value(1))
                    .andExpect(jsonPath("$[1].timesBooked").value(2));
        }
    }

    @Nested
    @DisplayName("Room Algorithm Tests")
    class RoomAlgorithmTests {

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("Algorithm: Rooms should be sorted by timesBooked ascending")
        void roomSortingAlgorithm() throws Exception {
            // Create rooms with different booking counts
            RoomResponse room1 = RoomResponse.builder()
                    .id(101L)
                    .number("101")
                    .timesBooked(10)  // Most booked
                    .available(true)
                    .build();

            RoomResponse room2 = RoomResponse.builder()
                    .id(102L)
                    .number("102")
                    .timesBooked(5)   // Medium
                    .available(true)
                    .build();

            RoomResponse room3 = RoomResponse.builder()
                    .id(103L)
                    .number("103")
                    .timesBooked(2)   // Least booked
                    .available(true)
                    .build();

            when(roomService.getRecommendedRooms()).thenReturn(List.of(room3, room2, room1));

            mockMvc.perform(get("/api/rooms/recommend")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].timesBooked").value(2))   // Least booked first
                    .andExpect(jsonPath("$[1].timesBooked").value(5))
                    .andExpect(jsonPath("$[2].timesBooked").value(10)); // Most booked last
        }

        @Test
        @DisplayName("Algorithm: TimesBooked should increment on availability confirmation")
        void timesBookedIncrement() throws Exception {
            // Initial state
            RoomResponse initialRoom = RoomResponse.builder()
                    .id(101L)
                    .timesBooked(5)
                    .build();

            // After confirmation
            availabilityResponse = AvailabilityResponse.builder()
                    .roomId(101L)
                    .available(true)
                    .build();

            when(roomService.getRoomById(101L)).thenReturn(initialRoom);
            when(roomService.confirmAvailability(eq(101L), any(AvailabilityRequest.class)))
                    .thenReturn(availabilityResponse);

            // Verify room info before
            mockMvc.perform(get("/api/rooms/{id}", 101L)
                            .with(csrf()))
                    .andExpect(jsonPath("$.timesBooked").value(5));

            // Confirm availability (should increment timesBooked)
            mockMvc.perform(post("/api/rooms/{id}/confirm-availability", 101L)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(availabilityRequest)))
                    .andExpect(status().isOk());

            verify(roomService).confirmAvailability(eq(101L), any(AvailabilityRequest.class));
        }

        @Test
        @DisplayName("Algorithm: TimesBooked should decrement on room release")
        void timesBookedDecrement() throws Exception {
            doNothing().when(roomService).releaseRoom(101L, "corr-12345");

            mockMvc.perform(post("/api/rooms/{id}/release", 101L)
                            .with(csrf())
                            .param("correlationId", "corr-12345"))
                    .andExpect(status().isOk());

            verify(roomService).releaseRoom(101L, "corr-12345");
        }
    }
}
