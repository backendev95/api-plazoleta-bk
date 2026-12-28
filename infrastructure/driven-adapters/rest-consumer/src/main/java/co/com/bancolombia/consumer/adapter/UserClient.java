package co.com.bancolombia.consumer.adapter;

import co.com.bancolombia.consumer.config.UserProperties;
import co.com.bancolombia.consumer.dto.response.UserDtoResponse;
import co.com.bancolombia.consumer.util.WebClientUtil;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.user.User;
import co.com.bancolombia.model.user.gateways.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigInteger;

@Slf4j
@Component
public class UserClient implements UserRepository {

    private static final String USERS_PATH = "/api/v1/users";

    private final WebClient userWebClient;
    private final WebClientUtil webClientUtil;
    private final UserProperties userProperties;

    public UserClient(@Qualifier("userWebClient") WebClient userWebClient,
                      WebClientUtil webClientUtil, UserProperties userProperties) {
        this.userWebClient = userWebClient;
        this.webClientUtil = webClientUtil;
        this.userProperties = userProperties;
    }

    @Override
    public Mono<User> getUserById(BigInteger id) {
        return Mono.defer(() -> webClientUtil
                .get(
                        userWebClient,
                        getUserPath(id),
                        new ParameterizedTypeReference<UserDtoResponse>(){},
                        userProperties.resilienceOrDefault(),
                        ExceptionCodeEnum.USER_SERVICE_ERROR)
                )
                .map(this::toUser);
    }

    private User toUser(UserDtoResponse userResponse) {
        return User.builder()
                .id(userResponse.id())
                .name(userResponse.name())
                .lastName(userResponse.lastName())
                .phoneNumber(userResponse.phoneNumber())
                .email(userResponse.email())
                .roleName(userResponse.roleName())
                .restaurantId(userResponse.restaurantId())
                .build();
    }

    static String getUserPath(BigInteger userId) {
        if (userId == null) {
            throw new BusinessException(ExceptionCodeEnum.USER_ID_REQUIRED);
        }
        return USERS_PATH + "/" + userId;
    }
}
