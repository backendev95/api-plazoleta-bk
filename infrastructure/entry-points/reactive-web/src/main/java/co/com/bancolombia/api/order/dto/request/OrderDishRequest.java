package co.com.bancolombia.api.order.dto.request;

import java.math.BigInteger;

public record OrderDishRequest(
        BigInteger dishId,
        Integer quantity
) {
}
