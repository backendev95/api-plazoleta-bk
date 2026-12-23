package co.com.bancolombia.api.dish.dto.response;

import java.math.BigInteger;

public record DishResponse(
        BigInteger id,
        String name,
        Integer price,
        String description,
        String imageUrl,
        Boolean active,
        BigInteger categoryId,
        BigInteger restaurantId
) { }
