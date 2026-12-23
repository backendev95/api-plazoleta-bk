package co.com.bancolombia.consumer.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Builder;

import java.math.BigInteger;

@JsonIgnoreProperties(ignoreUnknown = true)
@Builder(toBuilder = true)
public record UserDtoResponse(
        BigInteger id,
        String name,
        String lastName,
        String phoneNumber,
        String email,
        String roleName,
        BigInteger restaurantId
) {



}