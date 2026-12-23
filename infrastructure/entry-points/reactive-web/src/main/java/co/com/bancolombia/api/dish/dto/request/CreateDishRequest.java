package co.com.bancolombia.api.dish.dto.request;

import java.math.BigInteger;

public record CreateDishRequest(
        String name,
        Integer price,
        String description,
        String imageUrl,
        BigInteger categoryId,
        BigInteger restaurantId
) {
}
