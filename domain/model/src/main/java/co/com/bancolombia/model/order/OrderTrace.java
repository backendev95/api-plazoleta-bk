package co.com.bancolombia.model.order;

import java.math.BigInteger;
import java.time.Instant;
import java.util.List;

public record OrderTrace(
        BigInteger orderId,
        BigInteger clientId,
        BigInteger restaurantId,
        List<HistoryStatus> historyStatuses
) {
    public record HistoryStatus (
            BigInteger employeeId,
            String previousStatus,
            String newStatus,
            Instant changeAt
    ){}
}
