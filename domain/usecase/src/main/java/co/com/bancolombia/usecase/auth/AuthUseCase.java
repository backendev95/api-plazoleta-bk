package co.com.bancolombia.usecase.auth;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.auth.gateways.TokenValidatorRepository;
import reactor.core.publisher.Mono;

public record AuthUseCase (
        TokenValidatorRepository tokenValidatorRepository
){
    public Mono<AuthenticatedUser> validateToken(String token) {
        return Mono.fromCallable(() -> tokenValidatorRepository.validate(token));
    }
}
