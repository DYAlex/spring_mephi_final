package com.hotelbooking.bookingservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelbooking.bookingservice.dto.AuthRequest;
import com.hotelbooking.bookingservice.dto.AuthResponse;
import com.hotelbooking.bookingservice.dto.BookingRequest;
import com.hotelbooking.bookingservice.dto.UserRequest;
import com.hotelbooking.bookingservice.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Integration Tests - Complete Booking Flow")
class IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String userToken;
    private String adminToken;
    private Long createdUserId;
    private Long createdBookingId;

    @BeforeEach
    void setUp() throws Exception {
        // Register and login as user
        UserRequest userRequest = UserRequest.builder()
                .username("testuser")
                .password("password123")
                .role(User.Role.USER)
                .build();

        mockMvc.perform(post("/api/bookings/user/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(userRequest)));

        AuthRequest userAuth = AuthRequest.builder()
                .username("testuser")
                .password("password123")
                .build();

        MvcResult userAuthResult = mockMvc.perform(post("/api/bookings/user/auth")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userAuth)))
                .andReturn();

        AuthResponse userAuthResponse = objectMapper.readValue(
                userAuthResult.getResponse().getContentAsString(),
                AuthResponse.class
        );
        userToken = userAuthResponse.getToken();

        // Register and login as admin
        UserRequest adminRequest = UserRequest.builder()
                .username("admin")
                .password("admin123")
                .role(User.Role.ADMIN)
                .build();

        mockMvc.perform(post("/api/bookings/user/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(adminRequest)));

        AuthRequest adminAuth = AuthRequest.builder()
                .username("admin")
                .password("admin123")
                .build();

        MvcResult adminAuthResult = mockMvc.perform(post("/api/bookings/user/auth")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminAuth)))
                .andReturn();

        AuthResponse adminAuthResponse = objectMapper.readValue(
                adminAuthResult.getResponse().getContentAsString(),
                AuthResponse.class
        );
        adminToken = adminAuthResponse.getToken();
    }

    @Test
    @DisplayName("Complete flow: Register → Login → Create Booking → Get Bookings → Cancel")
    void completeBookingFlow() throws Exception {
        // Step 1: Create booking
        BookingRequest bookingRequest = BookingRequest.builder()
                .roomId(101L)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(3))
                .autoSelect(false)
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/bookings/booking")
                        .header("Authorization", "Bearer " + userToken)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bookingRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn();

        createdBookingId = Long.valueOf(
                objectMapper.readTree(createResult.getResponse().getContentAsString())
                        .get("id").asText()
        );

        // Step 2: Get user bookings
        mockMvc.perform(get("/api/bookings/bookings")
                        .header("Authorization", "Bearer " + userToken)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(createdBookingId));

        // Step 3: Get specific booking
        mockMvc.perform(get("/api/bookings/booking/{id}", createdBookingId)
                        .header("Authorization", "Bearer " + userToken)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdBookingId));

        // Step 4: Cancel booking
        mockMvc.perform(delete("/api/bookings/booking/{id}", createdBookingId)
                        .header("Authorization", "Bearer " + userToken)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("Admin flow: Create user → Update user → Delete user")
    void adminUserManagementFlow() throws Exception {
        // Step 1: Create user as admin
        UserRequest newUser = UserRequest.builder()
                .username("newuser")
                .password("password123")
                .role(User.Role.USER)
                .build();

        MvcResult createResult = mockMvc.perform(post("/api/bookings/user")
                        .header("Authorization", "Bearer " + adminToken)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newUser)))
                .andExpect(status().isCreated())
                .andReturn();

        createdUserId = Long.valueOf(
                objectMapper.readTree(createResult.getResponse().getContentAsString())
                        .get("id").asText()
        );

        // Step 2: Get all users
        mockMvc.perform(get("/api/bookings/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3)); // testuser, admin, newuser

        // Step 3: Update user
        UserRequest updateRequest = UserRequest.builder()
                .username("updateduser")
                .password("newpassword")
                .role(User.Role.USER)
                .build();

        mockMvc.perform(patch("/api/bookings/user")
                        .header("Authorization", "Bearer " + adminToken)
                        .with(csrf())
                        .param("id", createdUserId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk());

        // Step 4: Delete user
        mockMvc.perform(delete("/api/bookings/user/{id}", createdUserId)
                        .header("Authorization", "Bearer " + adminToken)
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Should return 401 for expired/invalid token")
    void invalidTokenAccess() throws Exception {
        String invalidToken = "invalid.token.here";

        mockMvc.perform(get("/api/bookings/bookings")
                        .header("Authorization", "Bearer " + invalidToken)
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should return 403 for unauthorized role access")
    void unauthorizedRoleAccess() throws Exception {
        BookingRequest bookingRequest = BookingRequest.builder()
                .roomId(101L)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(3))
                .build();

        // User trying to access admin endpoint
        mockMvc.perform(get("/api/bookings/users")
                        .header("Authorization", "Bearer " + userToken)
                        .with(csrf()))
                .andExpect(status().isForbidden());

        // User trying to create user (admin endpoint)
        mockMvc.perform(post("/api/bookings/user")
                        .header("Authorization", "Bearer " + userToken)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bookingRequest)))
                .andExpect(status().isForbidden());
    }
}
