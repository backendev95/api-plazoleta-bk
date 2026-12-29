package co.com.bancolombia.usecase.auth;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.auth.gateways.TokenValidatorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.Mockito.*;

public class AuthUseCaseTest {

    private static final String TOKEN = "token";

    private TokenValidatorRepository tokenValidatorRepository;
    private AuthUseCase useCase;

    @BeforeEach
    void setUp() {
        tokenValidatorRepository = mock(TokenValidatorRepository.class);
        useCase = new AuthUseCase(tokenValidatorRepository);
    }

    @Test
    void validTokenReturnsTheAuthenticatedUser() {
        AuthenticatedUser user = mock(AuthenticatedUser.class);
        when(tokenValidatorRepository.validate(TOKEN)).thenReturn(user);

        StepVerifier.create(useCase.validateToken(TOKEN))
                .expectNext(user)
                .verifyComplete();

        verify(tokenValidatorRepository).validate(TOKEN);
    }

    @Test
    void invalidTokenPropagatesTheError() {
        IllegalStateException error = new IllegalStateException("Invalid token");
        when(tokenValidatorRepository.validate(TOKEN)).thenThrow(error);

        StepVerifier.create(useCase.validateToken(TOKEN))
                .expectErrorMatches(thrown -> thrown == error)
                .verify();
    }

    @Test
    void tokenIsNotValidatedUntilSubscription() {
        Mono<AuthenticatedUser> result = useCase.validateToken(TOKEN);

        verifyNoInteractions(tokenValidatorRepository);
    }
}
