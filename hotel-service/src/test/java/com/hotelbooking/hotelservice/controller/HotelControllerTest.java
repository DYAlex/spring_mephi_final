package com.hotelbooking.hotelservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelbooking.hotelservice.dto.HotelRequest;
import com.hotelbooking.hotelservice.dto.HotelResponse;
import com.hotelbooking.hotelservice.dto.RoomResponse;
import com.hotelbooking.hotelservice.service.HotelService;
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
@DisplayName("Hotel Controller Tests")
class HotelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private HotelService hotelService;

    @MockBean
    private RoomService roomService;

    private HotelRequest hotelRequest;
    private HotelResponse hotelResponse;
    private RoomService.RoomStatistics roomStatistics;

    @BeforeEach
    void setUp() {
        hotelRequest = HotelRequest.builder()
                .name("Grand Hotel")
                .address("123 Main Street, City")
                .build();

        hotelResponse = HotelResponse.builder()
                .id(1L)
                .name("Grand Hotel")
                .address("123 Main Street, City")
                .build();

        roomStatistics = RoomService.RoomStatistics.builder()
                .roomId(101L)
                .roomNumber("101")
                .timesBooked(5)
                .available(true)
                .price(100.0)
                .type("Standard")
                .build();
    }

    @Nested
    @DisplayName("Hotel CRUD Operations")
    class HotelCrudTests {

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("POST /api/hotels - Admin should create hotel successfully")
        void createHotel_Admin_Success() throws Exception {
            when(hotelService.createHotel(any(HotelRequest.class))).thenReturn(hotelResponse);

            mockMvc.perform(post("/api/hotels")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(hotelRequest)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value("Grand Hotel"))
                    .andExpect(jsonPath("$.address").value("123 Main Street, City"));

            verify(hotelService).createHotel(any(HotelRequest.class));
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("POST /api/hotels - User should get 403")
        void createHotel_User_Forbidden() throws Exception {
            mockMvc.perform(post("/api/hotels")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(hotelRequest)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("GET /api/hotels - Admin should get all hotels")
        void getAllHotels_Admin_Success() throws Exception {
            when(hotelService.getAllHotels()).thenReturn(List.of(hotelResponse));

            mockMvc.perform(get("/api/hotels")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].name").value("Grand Hotel"));

            verify(hotelService).getAllHotels();
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("GET /api/hotels - User should get all hotels")
        void getAllHotels_User_Success() throws Exception {
            when(hotelService.getAllHotels()).thenReturn(List.of(hotelResponse));

            mockMvc.perform(get("/api/hotels")
                            .with(csrf()))
                    .andExpect(status().isOk());

            verify(hotelService).getAllHotels();
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("GET /api/hotels/{id} - Get hotel by ID")
        void getHotelById_Success() throws Exception {
            when(hotelService.getHotelById(1L)).thenReturn(hotelResponse);

            mockMvc.perform(get("/api/hotels/{id}", 1L)
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1));

            verify(hotelService).getHotelById(1L);
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("PUT /api/hotels/{id} - Update hotel")
        void updateHotel_Success() throws Exception {
            when(hotelService.updateHotel(eq(1L), any(HotelRequest.class))).thenReturn(hotelResponse);

            mockMvc.perform(put("/api/hotels/{id}", 1L)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(hotelRequest)))
                    .andExpect(status().isOk());

            verify(hotelService).updateHotel(eq(1L), any(HotelRequest.class));
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("DELETE /api/hotels/{id} - Delete hotel")
        void deleteHotel_Success() throws Exception {
            doNothing().when(hotelService).deleteHotel(1L);

            mockMvc.perform(delete("/api/hotels/{id}", 1L)
                            .with(csrf()))
                    .andExpect(status().isNoContent());

            verify(hotelService).deleteHotel(1L);
        }
    }

    @Nested
    @DisplayName("Hotel Room Operations")
    class HotelRoomTests {

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("GET /api/hotels/{hotelId}/rooms - Get rooms by hotel ID")
        void getRoomsByHotel_Success() throws Exception {
            RoomResponse roomResponse = RoomResponse.builder()
                    .id(101L)
                    .hotelId(1L)
                    .number("101")
                    .price(100.0)
                    .build();

            when(roomService.getRoomsByHotelId(1L)).thenReturn(List.of(roomResponse));

            mockMvc.perform(get("/api/hotels/{hotelId}/rooms", 1L)
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].number").value("101"));

            verify(roomService).getRoomsByHotelId(1L);
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("GET /api/hotels/{hotelId}/statistics - Get room statistics")
        void getRoomStatistics_Success() throws Exception {
            when(roomService.getRoomStatistics(1L)).thenReturn(List.of(roomStatistics));

            mockMvc.perform(get("/api/hotels/{hotelId}/statistics", 1L)
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].timesBooked").value(5));

            verify(roomService).getRoomStatistics(1L);
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("GET /api/hotels/{hotelId}/statistics - User should get 403")
        void getRoomStatistics_User_Forbidden() throws Exception {
            mockMvc.perform(get("/api/hotels/{hotelId}/statistics", 1L)
                            .with(csrf()))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("Validation Tests")
    class ValidationTests {

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should validate hotel creation request")
        void createHotel_Validation() throws Exception {
            HotelRequest invalidRequest = HotelRequest.builder()
                    .name("")  // Empty name
                    .address("")  // Empty address
                    .build();

            mockMvc.perform(post("/api/hotels")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("Should return 404 for non-existent hotel")
        void getHotelById_NotFound() throws Exception {
            when(hotelService.getHotelById(999L))
                    .thenThrow(new RuntimeException("Hotel not found"));

            mockMvc.perform(get("/api/hotels/{id}", 999L)
                            .with(csrf()))
                    .andExpect(status().isNotFound());
        }
    }
}
