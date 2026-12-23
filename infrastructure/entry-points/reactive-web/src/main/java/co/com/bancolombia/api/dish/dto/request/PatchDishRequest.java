package co.com.bancolombia.api.dish.dto.request;

import java.math.BigInteger;

public record PatchDishRequest(
        BigInteger id,
        String name,
        double price,
        String description,
        String imageUrl,
        boolean active,
        BigInteger categoryId,
        BigInteger ownerId
) {
}
