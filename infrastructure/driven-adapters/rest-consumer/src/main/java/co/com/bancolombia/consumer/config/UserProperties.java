package co.com.bancolombia.consumer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "adapters.users")
public record UserProperties(
        String url,
        ResilienceProperties resilience
) {
    public ResilienceProperties resilienceOrDefault () {
        return ResilienceProperties.withDefaults(resilience);
    }
}
