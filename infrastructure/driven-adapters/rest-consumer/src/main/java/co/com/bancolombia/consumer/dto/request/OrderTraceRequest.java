package co.com.bancolombia.consumer.dto.request;

import co.com.bancolombia.model.order.OrderTrace;

import java.math.BigInteger;
import java.time.Instant;
import java.util.List;

public record OrderTraceRequest(
        BigInteger orderId,
        BigInteger clientId,
        BigInteger restaurantId,
        List<HistoryStatusRequest> historyStatuses
) {
    public record HistoryStatusRequest (
            BigInteger employeeId,
            String previousStatus,
            String newStatus,
            Instant changeAt
    ){}

    public static OrderTraceRequest from(OrderTrace trace) {
        return new OrderTraceRequest(
                trace.orderId(),
                trace.clientId(),
                trace.restaurantId(),
                trace.historyStatuses().stream()
                        .map(history -> new HistoryStatusRequest(
                                history.employeeId(),
                                history.previousStatus(),
                                history.newStatus(),
                                history.changeAt()))
                        .toList());
    }
}

