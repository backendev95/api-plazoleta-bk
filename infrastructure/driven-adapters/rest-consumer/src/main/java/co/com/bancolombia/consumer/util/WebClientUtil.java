package co.com.bancolombia.consumer.util;

import co.com.bancolombia.consumer.config.ResilienceProperties;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.*;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.net.ConnectException;
import java.util.Arrays;
import java.util.concurrent.TimeoutException;

@Slf4j
@Component
public class WebClientUtil {

    private final CircuitBreakerRegistry circuitBreakerRegistry;

    public WebClientUtil(CircuitBreakerRegistry circuitBreakerRegistry) {
        this.circuitBreakerRegistry = circuitBreakerRegistry == null
                ? CircuitBreakerRegistry.ofDefaults()
                : circuitBreakerRegistry;
    }

    public <T> Mono<T> get(WebClient webClient, String uri, ParameterizedTypeReference<T> responseType, ResilienceProperties resilience, ExceptionCodeEnum exceptionCode) {
        return execute(webClient.get()
                        .uri(uri), HttpMethod.GET, uri, responseType, resilience, exceptionCode);
    }

    public <T> Mono<T> post(WebClient webClient, String uri, Object body, ParameterizedTypeReference<T> responseType, ResilienceProperties resilience, ExceptionCodeEnum exceptionCode) {
        return execute(webClient.post()
                        .uri(uri)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(body), HttpMethod.POST, uri, responseType, resilience, exceptionCode);
    }

    public <T> Mono<T> postForm(WebClient webClient, String uri, MultiValueMap<String, String> formData, ParameterizedTypeReference<T> responseType, ResilienceProperties resilience, ExceptionCodeEnum exceptionCode) {
        return execute(webClient.post()
                        .uri(uri)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(BodyInserters.fromFormData(formData)), HttpMethod.POST,  uri, responseType, resilience, exceptionCode);
    }

    public <T> Mono<T> put(WebClient webClient, String uri, Object body, ParameterizedTypeReference<T> responseType, ResilienceProperties resilience, ExceptionCodeEnum exceptionCode) {
        return execute(webClient.put()
                        .uri(uri)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(body), HttpMethod.PUT, uri, responseType, resilience, exceptionCode);
    }

    public <T> Mono<T> patch(WebClient webClient, String uri, Object body, ParameterizedTypeReference<T> responseType, ResilienceProperties resilience, ExceptionCodeEnum exceptionCode) {
        return execute(webClient.patch()
                        .uri(uri)
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(body), HttpMethod.PATCH, uri, responseType, resilience, exceptionCode);
    }

    public <T> Mono<T> delete(WebClient webClient, String uri, ParameterizedTypeReference<T> responseType, ResilienceProperties resilience, ExceptionCodeEnum exceptionCode) {
        return execute(webClient.delete()
                        .uri(uri), HttpMethod.DELETE,  uri, responseType, resilience, exceptionCode);
    }

    private <T> Mono<T> execute(WebClient.RequestHeadersSpec<?> requestSpec, HttpMethod method, String uri, ParameterizedTypeReference<T> responseType, ResilienceProperties resilience, ExceptionCodeEnum exceptionCode) {
        return Mono.defer(() -> {
            long start = System.nanoTime();

            log.debug("Integration request → {} {}", method, uri);

            Mono<T> mono = requestSpec
                    .exchangeToMono(response ->
                            handleResponse(response, method, uri, responseType, exceptionCode)
                    );

            mono = applyResilience(mono, resilience, method, uri, exceptionCode);

            return mono
                    .doOnSuccess(r -> log.info(
                            "Integration success → {} {} | Time {} ms",
                            method, uri, elapsedMillis(start)
                    ))
                    .doOnError(e -> log.error(
                            "Integration error → {} {} | Time {} ms | {}: {}",
                            method, uri, elapsedMillis(start), e.getClass().getName(), e.getMessage()))
                    .onErrorMap(this::isRetryable, e -> new BusinessException(exceptionCode));
        });
    }

    private <T> Mono<T> applyResilience(Mono<T> mono, ResilienceProperties resilience, HttpMethod method, String uri, ExceptionCodeEnum exceptionCode) {
        if (resilience == null) {
            return mono;
        }

        Mono<T> result = mono.timeout(resilience.timeout());
        int maxRetries = resilience.maxRetries();
        if (maxRetries > 0) {
            result = result.retryWhen(
                    Retry.backoff(maxRetries, resilience.retryBackoff())
                            .jitter(0.5)
                            .filter(this::isRetryable)
                            .doBeforeRetry(retrySignal ->
                                    log.warn("Reintento {} de {} para {} {}", retrySignal.totalRetries() + 1, maxRetries, method, uri))
                            .onRetryExhaustedThrow((spec, signal) -> signal.failure())

            );
        }

        ResilienceProperties.CircuitBreakerProperties cbProps = resilience.circuitBreaker();
        if (cbProps.isEnabled()) {
            CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(cbProps.name());
            result = result
                    .transformDeferred(CircuitBreakerOperator.of(circuitBreaker))
                    .onErrorMap(CallNotPermittedException.class, error -> {
                        log.warn("Circuit breaker '{}' abierto para {} {}", circuitBreaker.getName(), method, uri);
                        return new BusinessException(exceptionCode);
                    });
        }

        return result;
    }

    private boolean isRetryable(Throwable error) {
        return error instanceof ConnectException
                || error instanceof TimeoutException
                || error instanceof WebClientRequestException;
    }

    private <T> Mono<T> handleResponse(ClientResponse response, HttpMethod method, String uri, ParameterizedTypeReference<T> responseType, ExceptionCodeEnum exceptionCode) {
        HttpStatusCode status = response.statusCode();

        if (status.is2xxSuccessful()) {
            return response.bodyToMono(responseType);
        }

        if (status.value() == HttpStatus.NOT_FOUND.value()) {
            log.info("Integration not found → {} {}", method, uri);
            return response.releaseBody().then(Mono.empty());
        }

        if (status.is4xxClientError()) {
            return response.bodyToMono(RemoteError.class)
                    .map(remote -> toBusinessException(remote, exceptionCode))
                    // Body vacío o ilegible: error genérico de integración.
                    .defaultIfEmpty(new BusinessException(exceptionCode))
                    .onErrorResume(e -> Mono.just(new BusinessException(exceptionCode)))
                    .doOnNext(e -> log.warn("Integration error → {} {} | status: {} | code: {}",
                            method, uri, status.value(), e.getCode()))
                    .flatMap(e -> Mono.<T>error(e));
        }

        return response.bodyToMono(String.class)
                .defaultIfEmpty("<empty body>")
                .flatMap(body -> {
                    log.warn("Integration error → {} {} | status: {} | body: {}", method, uri, status.value(), body);
                    return Mono.error(new BusinessException(exceptionCode));
                });
    }

    private BusinessException toBusinessException(RemoteError remote, ExceptionCodeEnum fallback) {
        return Arrays.stream(ExceptionCodeEnum.values())
                .filter(code -> code.name().equals(remote.code()))
                .findFirst()
                .map(BusinessException::new)
                .orElseGet(() -> new BusinessException(fallback));
    }

    private long elapsedMillis(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }

    private record RemoteError(String code, String message) { }
}