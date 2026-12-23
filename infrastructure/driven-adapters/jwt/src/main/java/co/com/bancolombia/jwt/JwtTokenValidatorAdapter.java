package co.com.bancolombia.jwt;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.auth.gateways.TokenValidatorRepository;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigInteger;

@Component
public class JwtTokenValidatorAdapter implements TokenValidatorRepository {

    static final String CLAIM_EMAIL = "email";
    static final String CLAIM_ROLE = "role";

    private final JwtParser parser;

    public JwtTokenValidatorAdapter(@Value("${jwt.secret}") String secret, @Value("${jwt.issuer:api-usuarios}") String issuer) {
        this.parser = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret)))
                .requireIssuer(issuer)
                .clockSkewSeconds(30)
                .build();
    }

    @Override
    public AuthenticatedUser validate(String token) {
        try {
            Claims claims = parser.parseSignedClaims(token).getPayload();
            String subject = claims.getSubject();
            String role = claims.get(CLAIM_ROLE, String.class);
            if (subject == null || role == null) {
                throw new BusinessException(ExceptionCodeEnum.AUTH_TOKEN_MISSING_INVALID_OR_EXPIRED);
            }
            return new AuthenticatedUser(new BigInteger(subject), claims.get(CLAIM_EMAIL, String.class), role);
        }catch (JwtException | IllegalArgumentException exception) {
            throw new BusinessException(ExceptionCodeEnum.AUTH_TOKEN_MISSING_INVALID_OR_EXPIRED);
        }
    }
}
