package co.com.bancolombia.api.order;

import co.com.bancolombia.api.mapper.OrderDtoMapper;
import co.com.bancolombia.api.order.dto.request.CreateOrderRequest;
import co.com.bancolombia.api.security.AuthenticatedUserResolver;
import co.com.bancolombia.api.utils.Util;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.enums.OrderStatusEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.usecase.order.OrderUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.math.BigInteger;

@Component
@RequiredArgsConstructor
public class OrderHandler {

    private final OrderUseCase orderUseCase;
    private final OrderDtoMapper orderDtoMapper;
    private final Util util;

    public Mono<ServerResponse> createOrder(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith(request.bodyToMono(CreateOrderRequest.class)
                        .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.GENERAL_INVALID_REQUEST)))
                .flatMap(tupla ->
                        orderUseCase.createOrder(orderDtoMapper.toModel(tupla.getT2()), tupla.getT1()))
                .map(orderDtoMapper::toResponse)
                .flatMap(order -> ServerResponse
                .status(HttpStatus.CREATED)
                .bodyValue(order));
    }

    public Mono<ServerResponse> getAllByRestaurantIdAndStatusIn(ServerRequest request) {
        return Mono.zip(
                AuthenticatedUserResolver.from(request),
                util.parseQueryParamEnum(request, "orderStatus", OrderStatusEnum.class),
                util.intParam(request, "page", 0,0, Integer.MAX_VALUE),
                util.intParam(request, "size", 10,1, 50))
                .flatMapMany(tupla -> orderUseCase
                        .getAllByRestaurantIdAndStatusIn(
                                tupla.getT2(),
                                tupla.getT3(),
                                tupla.getT4(),
                                tupla.getT1()))
                .map(orderDtoMapper::toResponse)
                .collectList()
                .flatMap(orders -> ServerResponse.ok().bodyValue(orders));
    }

    public Mono<ServerResponse> assignOrderToEmployee(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith(util.parseId(request, "id"))
                .flatMap(tupla -> orderUseCase
                        .assignOrderToEmployee(
                                tupla.getT2(),
                                tupla.getT1()
                        ))
                .map(orderDtoMapper::toResponse)
                .flatMap(order -> ServerResponse.ok().bodyValue(order));
    }

}
