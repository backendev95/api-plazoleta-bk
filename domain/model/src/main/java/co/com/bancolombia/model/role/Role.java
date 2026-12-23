package co.com.bancolombia.model.role;
import lombok.*;
import lombok.NoArgsConstructor;

import java.math.BigInteger;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class Role {

    private BigInteger id;
    private String name;
    private String description;
}
