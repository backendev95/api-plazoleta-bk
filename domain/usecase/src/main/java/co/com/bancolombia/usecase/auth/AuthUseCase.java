package co.com.bancolombia.usecase.auth;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.auth.gateways.TokenValidatorRepository;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

@RequiredArgsConstructor
public class AuthUseCase {

    private final TokenValidatorRepository tokenValidatorRepository;

    public Mono<AuthenticatedUser> validateToken(String token) {
        return Mono.fromCallable(() -> tokenValidatorRepository.validate(token));
    }
}
