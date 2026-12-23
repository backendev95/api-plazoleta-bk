package co.com.bancolombia.api.security;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.web.reactive.function.server.ServerRequest;
import reactor.core.publisher.Mono;

public final class AuthenticatedUserResolver {

    private AuthenticatedUserResolver() {}

    public static Mono<AuthenticatedUser> from(ServerRequest request) {
        return request.principal()
                .cast(Authentication.class)
                .map(auth -> (AuthenticatedUser) auth.getPrincipal())
                .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.AUTH_TOKEN_MISSING_INVALID_OR_EXPIRED));
    }
}
