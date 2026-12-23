package co.com.bancolombia.api.dish.dto.request;

import java.math.BigInteger;

public record UpdateDishRequest(
        BigInteger id,
        double price,
        String description,
        BigInteger restaurantId
) {
}
