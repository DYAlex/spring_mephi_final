package com.hotelbooking.hotelservice.mapper;

import com.hotelbooking.hotelservice.dto.RoomRequest;
import com.hotelbooking.hotelservice.dto.RoomResponse;
import com.hotelbooking.hotelservice.model.Room;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface RoomMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "hotel", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "timesBooked", ignore = true)
    Room toEntity(RoomRequest request);

    @Mapping(source = "hotel.id", target = "hotelId")
    @Mapping(source = "hotel.name", target = "hotelName")
    RoomResponse toResponse(Room room);

    default RoomResponse toResponseWithHotel(Room room) {
        if (room == null) {
            return null;
        }
        RoomResponse response = new RoomResponse();
        response.setId(room.getId());
        response.setHotelId(room.getHotel() != null ? room.getHotel().getId() : null);
        response.setHotelName(room.getHotel() != null ? room.getHotel().getName() : null);
        response.setNumber(room.getNumber());
        response.setType(room.getType());
        response.setPrice(room.getPrice());
        response.setCapacity(room.getCapacity());
        response.setAvailable(room.getAvailable());
        response.setTimesBooked(room.getTimesBooked());
        response.setDescription(room.getDescription());
        response.setCreatedAt(room.getCreatedAt());
        return response;
    }
}
