package co.com.bancolombia.api.order.dto.request;

import java.math.BigInteger;
import java.util.List;

public record CreateOrderRequest(
        BigInteger restaurantId,
        List<OrderDishRequest> dishes
) {
}
