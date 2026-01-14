package com.hotelbooking.hotelservice.service;

import com.hotelbooking.hotelservice.dto.*;
import com.hotelbooking.hotelservice.exception.BadRequestException;
import com.hotelbooking.hotelservice.exception.ResourceNotFoundException;
import com.hotelbooking.hotelservice.mapper.RoomMapper;
import com.hotelbooking.hotelservice.model.Hotel;
import com.hotelbooking.hotelservice.model.Room;
import com.hotelbooking.hotelservice.repository.HotelRepository;
import com.hotelbooking.hotelservice.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class RoomService {

    private final RoomRepository roomRepository;
    private final HotelRepository hotelRepository;
    private final RoomMapper roomMapper;

    // In-memory хранилище временных блокировок (correlationId -> RoomId)
    private final Map<String, Long> temporaryLocks = new ConcurrentHashMap<>();

    @Transactional
    public RoomResponse createRoom(RoomRequest request) {
        log.info("Creating room for hotel ID: {}", request.getHotelId());

        Hotel hotel = hotelRepository.findById(request.getHotelId())
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + request.getHotelId()));

        // Check if room number already exists in this hotel
        boolean roomExists = roomRepository.findByHotelId(hotel.getId()).stream()
                .anyMatch(room -> room.getNumber().equals(request.getNumber()));

        if (roomExists) {
            throw new BadRequestException("Room with number " + request.getNumber() + " already exists in this hotel");
        }

        Room room = roomMapper.toEntity(request);
        room.setHotel(hotel);
        room = roomRepository.save(room);

        log.info("Room created with ID: {}", room.getId());
        return roomMapper.toResponse(room);
    }

    public List<RoomResponse> getAllRooms() {
        log.info("Fetching all rooms");
        return roomRepository.findAll().stream()
                .map(roomMapper::toResponse)
                .toList();
    }

    public List<RoomResponse> getAvailableRooms() {
        log.info("Fetching all available rooms");
        return roomRepository.findByAvailableTrue().stream()
                .map(roomMapper::toResponse)
                .toList();
    }

    public List<RoomResponse> getRecommendedRooms() {
        log.info("Fetching recommended rooms (sorted by timesBooked)");
        return roomRepository.findAllAvailableRoomsOrderByTimesBooked().stream()
                .map(roomMapper::toResponse)
                .toList();
    }

    public List<RoomResponse> getRoomsByHotelId(Long hotelId) {
        log.info("Fetching rooms for hotel ID: {}", hotelId);
        return roomRepository.findByHotelId(hotelId).stream()
                .map(roomMapper::toResponse)
                .toList();
    }

    public RoomResponse getRoomById(Long id) {
        log.info("Fetching room by ID: {}", id);

        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));

        return roomMapper.toResponse(room);
    }

    @Transactional
    public RoomResponse updateRoom(Long id, RoomRequest request) {
        log.info("Updating room with ID: {}", id);

        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));

        // Check if room number already exists in this hotel (excluding current room)
        if (!room.getNumber().equals(request.getNumber())) {
            boolean roomExists = roomRepository.findByHotelId(request.getHotelId()).stream()
                    .anyMatch(r -> r.getNumber().equals(request.getNumber()) && !r.getId().equals(id));

            if (roomExists) {
                throw new BadRequestException("Room with number " + request.getNumber() + " already exists in this hotel");
            }
        }

        // Update hotel if changed
        if (!room.getHotel().getId().equals(request.getHotelId())) {
            Hotel hotel = hotelRepository.findById(request.getHotelId())
                    .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + request.getHotelId()));
            room.setHotel(hotel);
        }

        room.setNumber(request.getNumber());
        room.setType(request.getType());
        room.setPrice(request.getPrice());
        room.setCapacity(request.getCapacity());
        room.setAvailable(request.getAvailable());
        room.setDescription(request.getDescription());

        room = roomRepository.save(room);

        log.info("Room updated with ID: {}", id);
        return roomMapper.toResponse(room);
    }

    @Transactional
    public void deleteRoom(Long id) {
        log.info("Deleting room with ID: {}", id);

        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + id));

        roomRepository.delete(room);
        log.info("Room deleted with ID: {}", id);
    }

    @Transactional
    public void deleteRoomsByHotelId(Long hotelId) {
        log.info("Deleting all rooms for hotel ID: {}", hotelId);
        List<Room> rooms = roomRepository.findByHotelId(hotelId);
        roomRepository.deleteAll(rooms);
    }

    /**
     * Подтверждение доступности номера на указанные даты
     * Этот метод вызывается Booking Service в процессе создания бронирования
     */
    @Transactional
    public AvailabilityResponse confirmAvailability(Long roomId, AvailabilityRequest request) {
        log.info("Confirming availability for room ID: {}, correlationId: {}", roomId, request.getCorrelationId());

        // Проверка корректности дат
        if (!request.isValid()) {
            throw new BadRequestException("End date must be after or equal to start date");
        }

        // Проверяем, не обрабатывался ли уже этот запрос (идемпотентность)
        if (temporaryLocks.containsKey(request.getCorrelationId())) {
            Long lockedRoomId = temporaryLocks.get(request.getCorrelationId());
            if (lockedRoomId.equals(roomId)) {
                log.info("Request already processed for correlationId: {}", request.getCorrelationId());
                return AvailabilityResponse.builder()
                        .roomId(roomId)
                        .available(true)
                        .message("Availability already confirmed")
                        .correlationId(request.getCorrelationId())
                        .build();
            }
        }

        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + roomId));

        // Проверяем доступность номера
        if (!room.getAvailable()) {
            log.warn("Room {} is not available for booking", roomId);
            return AvailabilityResponse.builder()
                    .roomId(roomId)
                    .available(false)
                    .message("Room is not available for booking")
                    .correlationId(request.getCorrelationId())
                    .build();
        }

        // В реальной системе здесь была бы проверка бронирований на пересекающиеся даты
        // Но так как у нас нет доступа к таблице бронирований (она в другом сервисе),
        // мы полагаемся на корректность вызова от Booking Service

        // Увеличиваем счетчик бронирований
        room.setTimesBooked(room.getTimesBooked() + 1);
        roomRepository.save(room);

        // Сохраняем временную блокировку (на практике здесь была бы более сложная логика)
        temporaryLocks.put(request.getCorrelationId(), roomId);

        log.info("Availability confirmed for room ID: {}, correlationId: {}", roomId, request.getCorrelationId());

        return AvailabilityResponse.builder()
                .roomId(roomId)
                .available(true)
                .message("Room is available for booking")
                .correlationId(request.getCorrelationId())
                .build();
    }

    /**
     * Освобождение временной блокировки (компенсирующее действие)
     */
    @Transactional
    public void releaseRoom(Long roomId, String correlationId) {
        log.info("Releasing room ID: {}, correlationId: {}", roomId, correlationId);

        // Проверяем, существует ли блокировка
        if (temporaryLocks.containsKey(correlationId)) {
            Long lockedRoomId = temporaryLocks.get(correlationId);

            if (lockedRoomId.equals(roomId)) {
                // Уменьшаем счетчик бронирований (компенсирующее действие)
                Room room = roomRepository.findById(roomId).orElse(null);
                if (room != null && room.getTimesBooked() > 0) {
                    room.setTimesBooked(room.getTimesBooked() - 1);
                    roomRepository.save(room);
                    log.info("Times booked decremented for room ID: {}", roomId);
                }

                // Удаляем блокировку
                temporaryLocks.remove(correlationId);
                log.info("Room lock released for correlationId: {}", correlationId);
            } else {
                log.warn("CorrelationId {} is locked for different room ID: {}", correlationId, lockedRoomId);
            }
        } else {
            log.warn("No lock found for correlationId: {}", correlationId);
        }
    }

    /**
     * Получение статистики по номерам отеля
     */
    public List<RoomStatistics> getRoomStatistics(Long hotelId) {
        log.info("Fetching room statistics for hotel ID: {}", hotelId);

        List<Room> rooms = roomRepository.findByHotelId(hotelId);

        return rooms.stream()
                .map(room -> RoomStatistics.builder()
                        .roomId(room.getId())
                        .roomNumber(room.getNumber())
                        .timesBooked(room.getTimesBooked())
                        .available(room.getAvailable())
                        .price(room.getPrice())
                        .type(room.getType())
                        .build())
                .toList();
    }

    // DTO для статистики
    @lombok.Builder
    @lombok.Data
    public static class RoomStatistics {
        private Long roomId;
        private String roomNumber;
        private Integer timesBooked;
        private Boolean available;
        private Double price;
        private String type;
    }
}
