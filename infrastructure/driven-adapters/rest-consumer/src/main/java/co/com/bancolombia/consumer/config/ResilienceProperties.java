package co.com.bancolombia.consumer.config;

import java.time.Duration;

public record ResilienceProperties(
        Duration timeout,
        int maxRetries,
        Duration retryBackoff,
        CircuitBreakerProperties circuitBreaker
) {
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(10);
    private static final int DEFAULT_MAX_RETRIES = 3;
    private static final Duration DEFAULT_RETRY_BACKOFF = Duration.ofSeconds(1);
    private static final CircuitBreakerProperties DEFAULT_CIRCUIT_BREAKER = new CircuitBreakerProperties(
            true,
            "rest-client",
            50,
            100,
            DEFAULT_TIMEOUT,
            50,
            10,
            5,
            Duration.ofSeconds(30)
    );

    public ResilienceProperties {
        timeout = timeout == null ? DEFAULT_TIMEOUT : timeout;
        maxRetries = Math.max(maxRetries, 0);
        retryBackoff = retryBackoff == null ? DEFAULT_RETRY_BACKOFF : retryBackoff;
        circuitBreaker = circuitBreaker == null ? DEFAULT_CIRCUIT_BREAKER : circuitBreaker;
    }

    public ResilienceProperties withoutRetries() {
        return new ResilienceProperties(timeout, 0, retryBackoff, circuitBreaker);
    }

    static ResilienceProperties withDefaults(ResilienceProperties resilience) {
        return resilience == null
                ? new ResilienceProperties(DEFAULT_TIMEOUT, DEFAULT_MAX_RETRIES, DEFAULT_RETRY_BACKOFF, DEFAULT_CIRCUIT_BREAKER)
                : resilience;
    }

    public record CircuitBreakerProperties(
            Boolean enabled,
            String name,
            float failureRateThreshold,
            float slowCallRateThreshold,
            Duration slowCallDurationThreshold,
            int slidingWindowSize,
            int minimumNumberOfCalls,
            int permittedNumberOfCallsInHalfOpenState,
            Duration waitDurationInOpenState
    ) {
        public CircuitBreakerProperties {
            enabled = enabled == null || enabled;
            failureRateThreshold = defaultPercentage(failureRateThreshold, 50);
            slowCallRateThreshold = defaultPercentage(slowCallRateThreshold, 100);
            slowCallDurationThreshold = slowCallDurationThreshold == null ? DEFAULT_TIMEOUT : slowCallDurationThreshold;
            slidingWindowSize = positiveOrDefault(slidingWindowSize, 50);
            minimumNumberOfCalls = positiveOrDefault(minimumNumberOfCalls, 10);
            permittedNumberOfCallsInHalfOpenState = positiveOrDefault(permittedNumberOfCallsInHalfOpenState, 5);
            waitDurationInOpenState = waitDurationInOpenState == null ? Duration.ofSeconds(30) : waitDurationInOpenState;
        }

        public boolean isEnabled() {
            return Boolean.TRUE.equals(enabled);
        }

        private static float defaultPercentage(float value, float defaultValue) {
            return value <= 0 || value > 100 ? defaultValue : value;
        }

        private static int positiveOrDefault(int value, int defaultValue) {
            return value <= 0 ? defaultValue : value;
        }
    }
}