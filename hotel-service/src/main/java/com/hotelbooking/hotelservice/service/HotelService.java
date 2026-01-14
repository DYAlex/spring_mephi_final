package com.hotelbooking.hotelservice.service;

import com.hotelbooking.hotelservice.dto.HotelRequest;
import com.hotelbooking.hotelservice.dto.HotelResponse;
import com.hotelbooking.hotelservice.dto.RoomResponse;
import com.hotelbooking.hotelservice.exception.ResourceNotFoundException;
import com.hotelbooking.hotelservice.mapper.HotelMapper;
import com.hotelbooking.hotelservice.model.Hotel;
import com.hotelbooking.hotelservice.repository.HotelRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class HotelService {

    private final HotelRepository hotelRepository;
    private final RoomService roomService;
    private final HotelMapper hotelMapper;

    @Transactional
    public HotelResponse createHotel(HotelRequest request) {
        log.info("Creating hotel: {}", request.getName());

        Hotel hotel = hotelMapper.toEntity(request);
        hotel = hotelRepository.save(hotel);

        log.info("Hotel created with ID: {}", hotel.getId());
        return hotelMapper.toResponse(hotel);
    }

    public List<HotelResponse> getAllHotels() {
        log.info("Fetching all hotels");
        return hotelRepository.findAll().stream()
                .map(hotelMapper::toResponse)
                .toList();
    }

    public HotelResponse getHotelById(Long id) {
        log.info("Fetching hotel by ID: {}", id);

        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + id));

        List<RoomResponse> rooms = roomService.getRoomsByHotelId(id);
        HotelResponse response = hotelMapper.toResponse(hotel);
        response.setRooms(rooms);

        return response;
    }

    @Transactional
    public HotelResponse updateHotel(Long id, HotelRequest request) {
        log.info("Updating hotel with ID: {}", id);

        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + id));

        hotel.setName(request.getName());
        hotel.setAddress(request.getAddress());
        hotel = hotelRepository.save(hotel);

        log.info("Hotel updated with ID: {}", id);
        return hotelMapper.toResponse(hotel);
    }

    @Transactional
    public void deleteHotel(Long id) {
        log.info("Deleting hotel with ID: {}", id);

        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel not found with id: " + id));

        // First delete all rooms
        roomService.deleteRoomsByHotelId(id);

        // Then delete hotel
        hotelRepository.delete(hotel);

        log.info("Hotel deleted with ID: {}", id);
    }
}
