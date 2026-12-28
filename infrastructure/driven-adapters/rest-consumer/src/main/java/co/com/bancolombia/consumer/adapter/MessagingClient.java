package co.com.bancolombia.consumer.adapter;

import co.com.bancolombia.consumer.config.MessagingProperties;
import co.com.bancolombia.consumer.dto.request.MessagingRequest;
import co.com.bancolombia.consumer.util.WebClientUtil;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.order.Order;
import co.com.bancolombia.model.order.gateway.OrderNotificationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class MessagingClient implements OrderNotificationRepository {

    private static final String MESSAGING_PATH = "/api/v1/messaging";

    private final WebClient messagingWebClient;
    private final WebClientUtil webClientUtil;
    private final MessagingProperties messagingProperties;

    public MessagingClient(@Qualifier("messagingWebClient") WebClient messagingWebClient,
                            WebClientUtil webClientUtil, MessagingProperties messagingProperties) {
        this.messagingWebClient = messagingWebClient;
        this.webClientUtil = webClientUtil;
        this.messagingProperties = messagingProperties;
    }

    @Override
    public Mono<Void> notifyOrderReady(Order order, String phoneNumber) {
        return webClientUtil.post(
                messagingWebClient,
                MESSAGING_PATH,
                toRequest(order, phoneNumber),
                new ParameterizedTypeReference<Void>(){},
                messagingProperties.resilienceOrDefault(),
                ExceptionCodeEnum.ORDER_TRACE_SERVICE_ERROR);
    }

    private MessagingRequest toRequest(Order order, String phoneNumber) {
        return new MessagingRequest(order.getId(), phoneNumber, order.getPinNumber());
    }
}
