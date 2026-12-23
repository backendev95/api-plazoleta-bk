package co.com.bancolombia.model.auth.gateways;

import co.com.bancolombia.model.auth.AuthenticatedUser;

public interface TokenValidatorRepository {

    AuthenticatedUser validate(String token);
}
