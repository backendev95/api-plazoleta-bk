package co.com.bancolombia.consumer.adapter;

import co.com.bancolombia.consumer.config.OrderTraceProperties;
import co.com.bancolombia.consumer.dto.request.OrderTraceRequest;
import co.com.bancolombia.consumer.util.WebClientUtil;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.order.OrderTrace;
import co.com.bancolombia.model.order.gateway.OrderTraceRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigInteger;

@Slf4j
@Component
public class OrderTraceClient implements OrderTraceRepository {

    private static final String TRACE_PATH = "/api/v1/traceability";
    private static final String ORDERS = "/orders";

    private final WebClient orderTraceWebClient;
    private final WebClientUtil webClientUtil;
    private final OrderTraceProperties orderTraceProperties;

    public OrderTraceClient(@Qualifier("orderTraceWebClient") WebClient orderTraceWebClient,
                            WebClientUtil webClientUtil, OrderTraceProperties orderTraceProperties) {
        this.orderTraceWebClient = orderTraceWebClient;
        this.webClientUtil = webClientUtil;
        this.orderTraceProperties = orderTraceProperties;
    }

    @Override
    public Mono<Void> register(OrderTrace orderStatus) {
        return webClientUtil.post(
                orderTraceWebClient,
                TRACE_PATH + ORDERS,
                OrderTraceRequest.from(orderStatus),
                new ParameterizedTypeReference<Void>(){},
                orderTraceProperties.resilienceOrDefault(),
                ExceptionCodeEnum.ORDER_TRACE_SERVICE_ERROR);
    }

    @Override
    public Mono<Void> updateStatus(OrderTrace orderTrace) {
        return webClientUtil.patch(
                orderTraceWebClient,
                TRACE_PATH + ORDERS,
                OrderTraceRequest.from(orderTrace),
                new ParameterizedTypeReference<Void>(){},
                orderTraceProperties.resilienceOrDefault(),
                ExceptionCodeEnum.ORDER_TRACE_SERVICE_ERROR);
    }

    @Override
    public Mono<OrderTrace> findOrderTrace(BigInteger orderId) {
        return webClientUtil.get(
                orderTraceWebClient,
                TRACE_PATH + ORDERS + "/" + orderId,
                new ParameterizedTypeReference<OrderTrace>(){},
                orderTraceProperties.resilienceOrDefault(),
                ExceptionCodeEnum.ORDER_TRACE_SERVICE_ERROR);
    }

}
