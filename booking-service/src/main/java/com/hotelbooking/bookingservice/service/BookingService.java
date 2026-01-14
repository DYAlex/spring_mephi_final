package com.hotelbooking.bookingservice.service;

import com.hotelbooking.bookingservice.client.HotelServiceClient;
import com.hotelbooking.bookingservice.client.dto.HotelRoomResponse;
import com.hotelbooking.bookingservice.dto.*;
import com.hotelbooking.bookingservice.exception.BadRequestException;
import com.hotelbooking.bookingservice.exception.ResourceNotFoundException;
import com.hotelbooking.bookingservice.mapper.BookingMapper;
import com.hotelbooking.bookingservice.model.Booking;
import com.hotelbooking.bookingservice.model.User;
import com.hotelbooking.bookingservice.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {

    private final BookingRepository bookingRepository;
    private final BookingMapper bookingMapper;
    private final UserService userService;
    private final HotelServiceClient hotelServiceClient;
    private final CircuitBreakerFactory circuitBreakerFactory;

    private static final String HOTEL_SERVICE_CIRCUIT_BREAKER = "hotelService";

    /**
     * Создание бронирования с двухшаговым подтверждением (Saga Pattern)
     */
    @Transactional
    public BookingResponse createBooking(String username, BookingRequest request) {
        log.info("Creating booking for user: {}, request: {}", username, request);

        // Валидация дат
        if (!request.isValid()) {
            throw new BadRequestException("End date must be after or equal to start date");
        }

        User user = userService.getUserByUsername(username);

        // Генерация correlationId для идемпотентности
        String correlationId = UUID.randomUUID().toString();

        // Проверяем, не существует ли уже бронирование с таким correlationId
        bookingRepository.findByCorrelationId(correlationId)
                .ifPresent(booking -> {
                    throw new BadRequestException("Booking with this correlation ID already exists");
                });

        Long roomId = request.getRoomId();

        // Если autoSelect = true, выбираем комнату автоматически
        if (request.isAutoSelect()) {
            log.info("Auto-selecting room for user: {}", username);
            HotelRoomResponse recommendedRoom = selectRecommendedRoom(request);
            if (recommendedRoom == null) {
                throw new BadRequestException("No available rooms found for the selected dates");
            }
            roomId = recommendedRoom.getId();
            log.info("Auto-selected room ID: {}", roomId);
        }

        // Делаем переменные effectively final для использования в лямбда-выражении
        final Long finalRoomId = roomId;
        final String finalCorrelationId = correlationId;

        // Шаг 1: Создаем бронирование в статусе PENDING
        Booking booking = bookingMapper.toEntity(request);
        booking.setUser(user);
        booking.setRoomId(finalRoomId);
        booking.setCorrelationId(finalCorrelationId);
        booking.setStatus(Booking.Status.PENDING);

        // Получаем информацию о номере для расчета цены
        HotelRoomResponse roomInfo = getRoomInfoWithCircuitBreaker(finalRoomId);
        booking.setHotelId(roomInfo.getHotelId());
        booking.setTotalPrice(calculateTotalPrice(roomInfo.getPrice(), request.getStartDate(), request.getEndDate()));

        booking = bookingRepository.save(booking);
        log.info("Booking created with ID: {} in PENDING status", booking.getId());

        try {
            // Шаг 2: Подтверждаем доступность номера в Hotel Service
            AvailabilityRequest availabilityRequest = new AvailabilityRequest();
            availabilityRequest.setStartDate(request.getStartDate());
            availabilityRequest.setEndDate(request.getEndDate());
            availabilityRequest.setCorrelationId(finalCorrelationId);

            log.info("Confirming availability with Hotel Service for room ID: {}, correlationId: {}",
                    finalRoomId, finalCorrelationId);

            // Используем Circuit Breaker для вызова Hotel Service
            AvailabilityResponse availabilityResponse = circuitBreakerFactory
                    .create(HOTEL_SERVICE_CIRCUIT_BREAKER)
                    .run(() -> hotelServiceClient.confirmAvailability(finalRoomId, availabilityRequest),
                            throwable -> {
                                log.error("Hotel Service call failed for room {}", finalRoomId, throwable);
                                AvailabilityResponse fallback = new AvailabilityResponse();
                                fallback.setRoomId(finalRoomId);
                                fallback.setAvailable(false);
                                fallback.setMessage("Hotel service unavailable");
                                fallback.setCorrelationId(finalCorrelationId);
                                return fallback;
                            });

            if (availabilityResponse.isAvailable()) {
                // Шаг 3: Если доступно, подтверждаем бронирование
                booking.setStatus(Booking.Status.CONFIRMED);
                booking = bookingRepository.save(booking);
                log.info("Booking {} confirmed successfully", booking.getId());
            } else {
                // Если недоступно, отменяем бронирование
                booking.setStatus(Booking.Status.CANCELLED);
                booking = bookingRepository.save(booking);
                log.warn("Booking {} cancelled: {}", booking.getId(), availabilityResponse.getMessage());
                throw new BadRequestException("Room is not available: " + availabilityResponse.getMessage());
            }

        } catch (Exception e) {
            // При любой ошибке от Hotel Service выполняем компенсацию
            log.error("Error confirming availability, performing compensation for booking {}", booking.getId(), e);
            performCompensation(booking, finalCorrelationId);
            throw new BadRequestException("Failed to create booking: " + e.getMessage());
        }

        return enrichBookingResponse(booking);
    }

    /**
     * Получение информации о номере с Circuit Breaker
     */
    private HotelRoomResponse getRoomInfoWithCircuitBreaker(Long roomId) {
        return circuitBreakerFactory
                .create(HOTEL_SERVICE_CIRCUIT_BREAKER)
                .run(() -> hotelServiceClient.getRoomById(roomId),
                        throwable -> {
                            log.error("Failed to get room info for room ID: {}", roomId, throwable);
                            throw new BadRequestException("Cannot get room information. Please try again later.");
                        });
    }

    /**
     * Выбор рекомендованной комнаты (алгоритм распределения)
     */
    private HotelRoomResponse selectRecommendedRoom(BookingRequest request) {
        log.info("Selecting recommended room for dates: {} to {}",
                request.getStartDate(), request.getEndDate());

        try {
            // Используем Circuit Breaker для вызова Hotel Service
            List<HotelRoomResponse> recommendedRooms = circuitBreakerFactory
                    .create(HOTEL_SERVICE_CIRCUIT_BREAKER)
                    .run(() -> hotelServiceClient.getRecommendedRooms(),
                            throwable -> {
                                log.error("Failed to get recommended rooms", throwable);
                                return List.of();
                            });

            // Фильтруем только доступные комнаты
            List<HotelRoomResponse> availableRooms = recommendedRooms.stream()
                    .filter(HotelRoomResponse::getAvailable)
                    .toList();

            if (availableRooms.isEmpty()) {
                return null;
            }

            // Берем первую (наименее загруженную) комнату
            return availableRooms.get(0);

        } catch (Exception e) {
            log.error("Error selecting recommended room", e);
            return null;
        }
    }

    /**
     * Компенсирующее действие при ошибке
     */
    private void performCompensation(Booking booking, String correlationId) {
        try {
            // Меняем статус на CANCELLED
            booking.setStatus(Booking.Status.CANCELLED);
            bookingRepository.save(booking);
            log.info("Booking {} set to CANCELLED status", booking.getId());

            // Освобождаем блокировку в Hotel Service
            hotelServiceClient.releaseRoom(booking.getRoomId(), correlationId);
            log.info("Compensation completed for booking {}", booking.getId());

        } catch (Exception e) {
            log.error("Error during compensation for booking {}", booking.getId(), e);
            // Даже если компенсация не удалась, бронирование уже в статусе CANCELLED
        }
    }

    /**
     * Расчет общей стоимости
     */
    private Double calculateTotalPrice(Double pricePerNight, LocalDate startDate, LocalDate endDate) {
        long nights = endDate.toEpochDay() - startDate.toEpochDay();
        return pricePerNight * nights;
    }

    public List<BookingResponse> getUserBookings(String username) {
        log.info("Fetching bookings for user: {}", username);

        User user = userService.getUserByUsername(username);
        List<Booking> bookings = bookingRepository.findByUserId(user.getId());

        return bookings.stream()
                .map(this::enrichBookingResponse)
                .toList();
    }

    public BookingResponse getBookingById(Long id, String username) {
        log.info("Fetching booking by ID: {} for user: {}", id, username);

        User user = userService.getUserByUsername(username);
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));

        // Проверяем, что пользователь имеет доступ к этому бронированию
        if (!booking.getUser().getId().equals(user.getId()) &&
                !user.getRole().equals(User.Role.ADMIN)) {
            throw new BadRequestException("Access denied");
        }

        return enrichBookingResponse(booking);
    }

    @Transactional
    public BookingResponse cancelBooking(Long id, String username) {
        log.info("Cancelling booking ID: {} for user: {}", id, username);

        User user = userService.getUserByUsername(username);
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));

        // Проверяем, что пользователь имеет доступ к этому бронированию
        if (!booking.getUser().getId().equals(user.getId()) &&
                !user.getRole().equals(User.Role.ADMIN)) {
            throw new BadRequestException("Access denied");
        }

        // Проверяем, можно ли отменить бронирование
        if (booking.getStatus() != Booking.Status.PENDING &&
                booking.getStatus() != Booking.Status.CONFIRMED) {
            throw new BadRequestException("Cannot cancel booking in status: " + booking.getStatus());
        }

        // Если бронирование было подтверждено, освобождаем номер в Hotel Service
        if (booking.getStatus() == Booking.Status.CONFIRMED && booking.getCorrelationId() != null) {
            try {
                hotelServiceClient.releaseRoom(booking.getRoomId(), booking.getCorrelationId());
                log.info("Room released for booking {}", booking.getId());
            } catch (Exception e) {
                log.error("Error releasing room for booking {}", booking.getId(), e);
                // Продолжаем отмену даже если не удалось освободить номер
            }
        }

        booking.setStatus(Booking.Status.CANCELLED);
        booking = bookingRepository.save(booking);

        log.info("Booking {} cancelled successfully", booking.getId());
        return enrichBookingResponse(booking);
    }

    /**
     * Обогащение ответа дополнительной информацией
     */
    private BookingResponse enrichBookingResponse(Booking booking) {
        BookingResponse response = bookingMapper.toResponse(booking);
        response.setUserId(booking.getUser().getId());
        response.setUsername(booking.getUser().getUsername());

        // В реальном приложении здесь бы мы получали информацию из Hotel Service
        // Для простоты используем базовую информацию
        response.setHotelName("Hotel #" + booking.getHotelId());
        response.setRoomNumber("Room #" + booking.getRoomId());

        return response;
    }

    public List<BookingResponse> getAllBookings(String username) {
        log.info("Fetching all bookings for admin: {}", username);

        User user = userService.getUserByUsername(username);
        if (!user.getRole().equals(User.Role.ADMIN)) {
            throw new BadRequestException("Access denied");
        }

        List<Booking> bookings = bookingRepository.findAll();

        return bookings.stream()
                .map(this::enrichBookingResponse)
                .toList();
    }
}
