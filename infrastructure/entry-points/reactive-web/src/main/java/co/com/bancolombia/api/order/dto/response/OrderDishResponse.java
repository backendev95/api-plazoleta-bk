package co.com.bancolombia.api.order.dto.response;


import java.math.BigInteger;

public record OrderDishResponse(
        BigInteger dishId,
        Integer quantity
) {
}
