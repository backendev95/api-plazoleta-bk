package co.com.bancolombia.consumer.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.netty.channel.ChannelOption;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.net.ConnectException;
import java.util.concurrent.TimeoutException;


@Slf4j
@Configuration
@RequiredArgsConstructor
public class WebClientConfig {

    private final UserProperties  userProperties;
    private final OrderTraceProperties orderTraceProperties;
    private final MessagingProperties messagingProperties;

    @Bean
    public WebClient userWebClient(WebClient.Builder builder,
                                   @Value("${adapters.users.timeout-ms:5000}") int timeoutMs) {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, timeoutMs)
                .responseTimeout(Duration.ofMillis(timeoutMs));

        return builder
                .baseUrl(userProperties.url())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .filter(propagateBearerToken())
                .build();
    }

    @Bean
    public WebClient orderTraceWebClient(WebClient.Builder builder,
                                   @Value("${adapters.traceability.timeout-ms:5000}") int timeoutMs) {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, timeoutMs)
                .responseTimeout(Duration.ofMillis(timeoutMs));
        return builder
                .baseUrl(orderTraceProperties.url())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .filter(propagateBearerToken())
                .build();
    }

    @Bean
    public WebClient messagingWebClient(WebClient.Builder builder,
                                   @Value("${adapters.messaging.timeout-ms:5000}") int timeoutMs) {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, timeoutMs)
                .responseTimeout(Duration.ofMillis(timeoutMs));
        return builder
                .baseUrl(messagingProperties.url())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .filter(propagateBearerToken())
                .build();
    }

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        CircuitBreakerRegistry registry = CircuitBreakerRegistry.ofDefaults();
        registerCircuitBreaker(registry, userProperties.resilienceOrDefault().circuitBreaker());
        registerCircuitBreaker(registry, orderTraceProperties.resilienceOrDefault().circuitBreaker());
        registerCircuitBreaker(registry, messagingProperties.resilienceOrDefault().circuitBreaker());
        return registry;
    }

    private void registerCircuitBreaker(CircuitBreakerRegistry registry,
                                        ResilienceProperties.CircuitBreakerProperties properties) {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .failureRateThreshold(properties.failureRateThreshold())
                .slowCallRateThreshold(properties.slowCallRateThreshold())
                .slowCallDurationThreshold(properties.slowCallDurationThreshold())
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(properties.slidingWindowSize())
                .minimumNumberOfCalls(properties.minimumNumberOfCalls())
                .permittedNumberOfCallsInHalfOpenState(properties.permittedNumberOfCallsInHalfOpenState())
                .waitDurationInOpenState(properties.waitDurationInOpenState())
                .recordException(this::isInfrastructureError)
                .build();
        registry.circuitBreaker(properties.name(), config);
    }

    private boolean isInfrastructureError(Throwable error) {
        return error instanceof ConnectException
                || error instanceof TimeoutException
                || error instanceof WebClientRequestException;
    }

    private ExchangeFilterFunction propagateBearerToken() {
        return ExchangeFilterFunction.ofRequestProcessor(request ->
                ReactiveSecurityContextHolder.getContext()
                        .map(SecurityContext::getAuthentication)
                        .flatMap(auth -> Mono.justOrEmpty(auth.getCredentials()))
                        .map(String::valueOf)
                        .map(token -> ClientRequest.from(request)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                                .build())
                        .defaultIfEmpty(request));
    }
}
