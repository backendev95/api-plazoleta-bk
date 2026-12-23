package co.com.bancolombia.api.mapper;

import co.com.bancolombia.api.dish.dto.request.CreateDishRequest;
import co.com.bancolombia.api.dish.dto.request.PatchDishRequest;
import co.com.bancolombia.api.dish.dto.request.UpdateDishRequest;
import co.com.bancolombia.api.dish.dto.response.DishPageResponse;
import co.com.bancolombia.api.dish.dto.response.DishResponse;
import co.com.bancolombia.model.dish.Dish;
import co.com.bancolombia.model.pageable.PageResult;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface DishDtoMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    Dish toModel(CreateDishRequest request);

    Dish toModel(UpdateDishRequest request);

    Dish toModel(PatchDishRequest request);

    DishResponse toResponse(Dish dish);

    DishPageResponse toResponse(PageResult<Dish> dishPage);
}
