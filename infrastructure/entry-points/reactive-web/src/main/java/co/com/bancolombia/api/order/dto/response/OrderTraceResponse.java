package co.com.bancolombia.api.order.dto.response;

import java.math.BigInteger;
import java.time.Instant;
import java.util.List;

public record OrderTraceResponse(
        BigInteger orderId,
        BigInteger clientId,
        BigInteger restaurantId,
        List<HistoryStatuesResponse> historyStatuses
) {
    public record HistoryStatuesResponse(
            BigInteger employeeId,
            String previousStatus,
            String newStatus,
            Instant changeAt
    ) {
    }
}
