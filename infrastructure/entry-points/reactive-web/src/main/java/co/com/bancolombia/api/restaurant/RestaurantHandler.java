package co.com.bancolombia.api.restaurant;

import co.com.bancolombia.api.mapper.RestaurantDtoMapper;
import co.com.bancolombia.api.restaurant.dto.request.CreateRestaurantRequest;
import co.com.bancolombia.api.security.AuthenticatedUserResolver;
import co.com.bancolombia.api.utils.Util;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.usecase.restaurant.RestauranteUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class RestaurantHandler {

    private final RestauranteUseCase restauranteUseCase;
    private final RestaurantDtoMapper restaurantDtoMapper;
    private final Util util;

    public Mono<ServerResponse> createRestaurant(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith(request.bodyToMono(CreateRestaurantRequest.class)
                        .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.GENERAL_INVALID_REQUEST)))
                .flatMap(tuple -> restauranteUseCase
                        .createRestaurant(restaurantDtoMapper.toModel(
                                tuple.getT2()),
                                tuple.getT1()))
                .then(ServerResponse.status(HttpStatus.CREATED).build());
    }

    public Mono<ServerResponse> getAllRestaurants(ServerRequest request) {
        return Mono.zip(
                AuthenticatedUserResolver.from(request),
                util.intParam(request, "page", 0,0, Integer.MAX_VALUE),
                util.intParam(request, "size", 10,1, 50))
                .flatMapMany(tuple -> restauranteUseCase
                        .getAllRestaurants(
                                tuple.getT2(),
                                tuple.getT3(),
                                tuple.getT1()))
                .map(restaurantDtoMapper::toResponse)
                .collectList()
                .flatMap(restaurants -> ServerResponse.ok().bodyValue(restaurants));
    }

    @Operation(
            operationId = "validateRestaurantOwnership",
            summary = "Validar que el usuario autenticado es propietario del restaurante",
            tags = "Restaurants",
            security = @SecurityRequirement(name = "bearerAuth"),
            parameters = @Parameter(
                    name = "id",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Id del restaurante",
                    schema = @Schema(type = "integer", format = "int64")),
            responses = {
                    @ApiResponse(responseCode = "204", description = "El usuario es propietario del restaurante"),
                    @ApiResponse(responseCode = "403", description = "Es de otro propietario o el rol no es OWNER"),
                    @ApiResponse(responseCode = "404", description = "Restaurante no encontrado")
            })
    public Mono<ServerResponse> validateIsOwnership(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith(util.parseId(request, "id"))
                .flatMap(tuple -> restauranteUseCase
                        .validateIsOwnership(
                                tuple.getT2(),
                                tuple.getT1()))
                .then(ServerResponse.noContent().build());
    }

}
