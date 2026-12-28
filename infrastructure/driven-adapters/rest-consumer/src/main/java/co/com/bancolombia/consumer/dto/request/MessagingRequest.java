package co.com.bancolombia.consumer.dto.request;

import java.math.BigInteger;

public record MessagingRequest(
        BigInteger orderId,
        String phoneNumber,
        String pinNumber
) {
}
