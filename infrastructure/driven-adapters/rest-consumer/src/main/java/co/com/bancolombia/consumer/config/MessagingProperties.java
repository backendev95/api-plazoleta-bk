package co.com.bancolombia.consumer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "adapters.messaging")
public record MessagingProperties(
        String url,
        ResilienceProperties resilience
) {
    public ResilienceProperties resilienceOrDefault () {
    return ResilienceProperties.withDefaults(resilience);
}
}
