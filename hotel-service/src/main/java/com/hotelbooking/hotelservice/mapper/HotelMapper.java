package com.hotelbooking.hotelservice.mapper;

import com.hotelbooking.hotelservice.dto.HotelRequest;
import com.hotelbooking.hotelservice.dto.HotelResponse;
import com.hotelbooking.hotelservice.model.Hotel;
import org.mapstruct.*;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface HotelMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "rooms", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Hotel toEntity(HotelRequest request);

    @Mapping(target = "rooms", ignore = true)
    HotelResponse toResponse(Hotel hotel);

    default HotelResponse toResponseWithRooms(Hotel hotel) {
        HotelResponse response = toResponse(hotel);
        // Rooms will be set separately in service
        return response;
    }
}
