package co.com.bancolombia.model.order.gateway;

import co.com.bancolombia.model.enums.OrderStatusEnum;
import co.com.bancolombia.model.order.Order;
import co.com.bancolombia.model.pageable.PageResult;
import reactor.core.publisher.Mono;

import java.math.BigInteger;
import java.util.List;

public interface OrderRepository {

    Mono<Order> createOrder(Order order);
    Mono<Boolean>  existByClientIdAndStatusIn(BigInteger clientId, List<OrderStatusEnum> statuses);
    Mono<PageResult<Order>> getAllByRestaurantIdStatusIn(BigInteger restaurantId,
                                                         OrderStatusEnum orderStatusEnum,
                                                         int page, int size);
    Mono<Order> getById(BigInteger id);
    Mono<Order> saveOrder(Order order);
}
