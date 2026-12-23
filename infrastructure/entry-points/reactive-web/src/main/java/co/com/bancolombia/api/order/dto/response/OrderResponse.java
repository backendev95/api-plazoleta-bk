package co.com.bancolombia.api.order.dto.response;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        BigInteger id,
        BigInteger restaurantId,
        BigInteger clientId,
        BigInteger chefId,
        String status,
        LocalDateTime orderDate,
        List<OrderDishResponse> dishes
) {
}
