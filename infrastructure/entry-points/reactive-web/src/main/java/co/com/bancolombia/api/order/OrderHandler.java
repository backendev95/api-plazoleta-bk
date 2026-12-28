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

import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class OrderHandler {

    private final OrderUseCase orderUseCase;
    private final OrderDtoMapper orderDtoMapper;
    private final Util util;

    private static final Pattern PIN_PATTERN = Pattern.compile("\\d{6}");

    public Mono<ServerResponse> createOrder(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith(request.bodyToMono(CreateOrderRequest.class)
                        .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.GENERAL_INVALID_REQUEST)))
                .flatMap(tuple -> orderUseCase
                        .createOrder(orderDtoMapper.toModel(
                                tuple.getT2()),
                                tuple.getT1()))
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
                .flatMapMany(tuple -> orderUseCase
                        .getAllByRestaurantIdAndStatusIn(
                                tuple.getT2(),
                                tuple.getT3(),
                                tuple.getT4(),
                                tuple.getT1()))
                .map(orderDtoMapper::toResponse)
                .collectList()
                .flatMap(orders -> ServerResponse.ok().bodyValue(orders));
    }

    public Mono<ServerResponse> assignOrderToEmployee(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith(util.parseId(request, "id"))
                .flatMap(tuple -> orderUseCase
                        .assignOrderToEmployee(
                                tuple.getT2(),
                                tuple.getT1()))
                .then(ServerResponse.noContent().build());
    }

    public Mono<ServerResponse> cancelOrder(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith(util.parseId(request, "id"))
                .flatMap(tuple -> orderUseCase
                        .cancelOrder(
                                tuple.getT2(),
                                tuple.getT1()))
                .map(orderDtoMapper::toResponse)
                .then(ServerResponse.noContent().build());
    }

    public Mono<ServerResponse> setOrderReady(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith(util.parseId(request, "id"))
                .flatMap(tuple -> orderUseCase
                        .setOrderReady(
                                tuple.getT2(),
                                tuple.getT1()))
                .then(ServerResponse.noContent().build());
    }

    public Mono<ServerResponse> deliverOrder(ServerRequest request) {
        return Mono.zip(
                        AuthenticatedUserResolver.from(request),
                        util.parseId(request, "id"),
                        util.parseQueryParamString(request, "pinNumber", PIN_PATTERN))
                .flatMap(tuple -> orderUseCase
                        .deliverOrder(
                                tuple.getT2(),
                                tuple.getT3(),
                                tuple.getT1()))
                .then(ServerResponse.noContent().build());
    }

    public Mono<ServerResponse> getOrderTrace(ServerRequest request) {
        return AuthenticatedUserResolver.from(request)
                .zipWith((util.parseId(request, "id")))
                .flatMap(tuple -> orderUseCase
                        .getOrderTrace(
                                tuple.getT2(),
                                tuple.getT1()))
                .map(orderDtoMapper::toResponse)
                .flatMap(orderTrace -> ServerResponse.ok().bodyValue(orderTrace));
    }

}
