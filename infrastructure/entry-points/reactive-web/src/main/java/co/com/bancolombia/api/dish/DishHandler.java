package co.com.bancolombia.api.dish;

import co.com.bancolombia.api.config.ApiPaths;
import co.com.bancolombia.api.dish.dto.request.CreateDishRequest;
import co.com.bancolombia.api.dish.dto.request.UpdateDishRequest;
import co.com.bancolombia.api.mapper.DishDtoMapper;
import co.com.bancolombia.api.security.AuthenticatedUserResolver;
import co.com.bancolombia.api.utils.Util;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.usecase.dish.DishUseCase;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DishHandler {

    private final DishUseCase dishUseCase;
    private final DishDtoMapper dishDtoMapper;
    private final Validator validator;
    private final Util util;

    public Mono<ServerResponse> createDish(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith(request.bodyToMono(CreateDishRequest.class)
                        .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.GENERAL_INVALID_REQUEST)))
                .map(this::validateBody)
                .flatMap(tuple -> dishUseCase
                        .createDish(dishDtoMapper.toModel(
                                tuple.getT2()), 
                                tuple.getT1()))
                .flatMap(dish -> ServerResponse
                        .created(URI.create(ApiPaths.BASE_URL + ApiPaths.DISHES + "/" + dish.getId()))
                        .bodyValue(dishDtoMapper.toResponse(dish)));
    }

    public Mono<ServerResponse> deleteDish(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith(util.parseId(request, "id"))
                .flatMap(tuple -> dishUseCase
                        .deleteDish(
                                tuple.getT2(), 
                                tuple.getT1()))
                .then(ServerResponse.noContent().build());
    }

    public Mono<ServerResponse> changeStatus(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith(util.parseId(request, "id"))
                .flatMap(tuple -> dishUseCase
                        .changeStatus(
                                tuple.getT2(),
                                tuple.getT1()))
                .then(ServerResponse.noContent().build());
    }

    public Mono<ServerResponse> updateDish(ServerRequest request) {
        return Mono.zip(
                        AuthenticatedUserResolver.from(request),
                        util.parseId(request, "id"),
                        readBody(request))
                .flatMap(tuple -> dishUseCase
                        .updateDish(
                                tuple.getT2(),
                                dishDtoMapper.toModel(tuple.getT3()),
                                tuple.getT1()))
                .map(dishDtoMapper::toResponse)
                .flatMap(dish -> ServerResponse.ok().bodyValue(dish));
    }

    public Mono<ServerResponse> getDishesByRestaurantId(ServerRequest request) {
        return Mono.zip(
                        AuthenticatedUserResolver.from(request),
                        util.parseQueryParamInt(request, "restaurantId"),
                        util.intParam(request, "page", 0,0, Integer.MAX_VALUE),
                        util.intParam(request, "size", 10,1, 50))
                .flatMapMany(tuple -> dishUseCase
                        .findAllByRestaurantIdAndActiveTrue(
                                tuple.getT2(),
                                tuple.getT3(),
                                tuple.getT4(),
                                tuple.getT1()
                        ))
                .map(dishDtoMapper::toResponse)
                .collectList()
                .flatMap(response -> ServerResponse.ok().bodyValue(response));
    }


    private Mono<UpdateDishRequest> readBody(ServerRequest request) {
        return request.bodyToMono(UpdateDishRequest.class)
                .switchIfEmpty(Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.GENERAL_INVALID_REQUEST)))
                .map(this::validateBody);
    }

    private <T> T validateBody(T body) {
        Set<ConstraintViolation<T>> violations = validator.validate(body);
        if (!violations.isEmpty()) {
            throw new BusinessException(ExceptionCodeEnum.GENERAL_INVALID_REQUEST);
        }
        return body;
    }
}
