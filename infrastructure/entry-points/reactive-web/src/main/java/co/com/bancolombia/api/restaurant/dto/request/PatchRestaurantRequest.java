package co.com.bancolombia.api.restaurant.dto.request;

import java.math.BigInteger;

public record PatchRestaurantRequest(
        BigInteger id,
        String name,
        String nit,
        String address,
        String phoneNumber,
        String logoUrl,
        BigInteger ownerId
) {


}
