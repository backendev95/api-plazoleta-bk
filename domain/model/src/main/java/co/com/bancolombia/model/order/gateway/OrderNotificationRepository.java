package co.com.bancolombia.model.order.gateway;

import co.com.bancolombia.model.order.Order;
import reactor.core.publisher.Mono;

public interface OrderNotificationRepository {
    Mono<Void> notifyOrderReady(Order order, String phoneNumber);
}
