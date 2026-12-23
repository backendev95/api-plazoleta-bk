package co.com.bancolombia.api.mapper;

import co.com.bancolombia.api.dish.dto.response.DishPageResponse;
import co.com.bancolombia.api.restaurant.dto.request.CreateRestaurantRequest;
import co.com.bancolombia.api.restaurant.dto.request.PatchRestaurantRequest;
import co.com.bancolombia.api.restaurant.dto.request.UpdateRestaurantRequest;
import co.com.bancolombia.api.restaurant.dto.response.RestaurantPageResponse;
import co.com.bancolombia.api.restaurant.dto.response.RestaurantResponse;
import co.com.bancolombia.model.dish.Dish;
import co.com.bancolombia.model.pageable.PageResult;
import co.com.bancolombia.model.restaurant.Restaurant;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface RestaurantDtoMapper {

    Restaurant toModel(CreateRestaurantRequest request);
    Restaurant toModel(UpdateRestaurantRequest request);
    Restaurant toModel(PatchRestaurantRequest request);

    RestaurantResponse toResponse(Restaurant dish);

    RestaurantPageResponse toResponse(PageResult<Restaurant> restaurantPage);


}
