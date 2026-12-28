package co.com.bancolombia.model.order.gateway;

import co.com.bancolombia.model.order.OrderTrace;
import reactor.core.publisher.Mono;

import java.math.BigInteger;

public interface OrderTraceRepository {

    Mono<Void> register(OrderTrace orderTrace);

    Mono<Void> updateStatus(OrderTrace change);

    Mono<OrderTrace> findOrderTrace(BigInteger orderId);
}
