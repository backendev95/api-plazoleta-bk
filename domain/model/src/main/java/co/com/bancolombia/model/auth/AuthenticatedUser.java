package co.com.bancolombia.model.auth;
import lombok.Builder;
import lombok.AllArgsConstructor;
import lombok.Getter;
//import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigInteger;

@Builder(toBuilder = true)
public record AuthenticatedUser(BigInteger id, String email, String role) {
}
