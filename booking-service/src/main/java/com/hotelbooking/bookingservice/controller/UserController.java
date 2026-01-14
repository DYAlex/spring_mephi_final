package com.hotelbooking.bookingservice.controller;

import com.hotelbooking.bookingservice.dto.AuthRequest;
import com.hotelbooking.bookingservice.dto.AuthResponse;
import com.hotelbooking.bookingservice.dto.UserRequest;
import com.hotelbooking.bookingservice.dto.UserResponse;
import com.hotelbooking.bookingservice.service.UserService;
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
@RequestMapping("/api/bookings/user")
@RequiredArgsConstructor
@Tag(name = "User Management", description = "API for user operations and authentication")
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new user", description = "Public endpoint for user registration")
    public AuthResponse registerUser(@Valid @RequestBody UserRequest request) {
        UserResponse userResponse = userService.registerUser(request);

        // Автоматически аутентифицируем пользователя после регистрации
        AuthRequest authRequest = new AuthRequest();
        authRequest.setUsername(request.getUsername());
        authRequest.setPassword(request.getPassword());

        return userService.authenticate(authRequest);
    }

    @PostMapping("/auth")
    @Operation(summary = "Authenticate user", description = "Public endpoint for user authentication")
    public AuthResponse authenticateUser(@Valid @RequestBody AuthRequest request) {
        return userService.authenticate(request);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get all users", description = "Admin only")
    public List<UserResponse> getAllUsers() {
        return userService.getAllUsers();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Get user by ID", description = "Admin only")
    public UserResponse getUserById(@PathVariable Long id) {
        return userService.getUserById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Create a new user", description = "Admin only")
    public UserResponse createUser(@Valid @RequestBody UserRequest request) {
        return userService.registerUser(request);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Update user", description = "Admin only")
    public UserResponse updateUser(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        return userService.updateUser(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Delete user", description = "Admin only")
    public void deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
    }
}
