package co.com.bancolombia.model.user;

import lombok.*;

import java.math.BigInteger;

@Builder(toBuilder = true)
public record User(
        BigInteger id,
        String name,
        String lastName,
        String phoneNumber,
        String email,
        String roleName,
        BigInteger restaurantId
) {
}
