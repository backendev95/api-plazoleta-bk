package co.com.bancolombia.model.category;
import lombok.*;
import lombok.NoArgsConstructor;

import java.math.BigInteger;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class Category {
    private BigInteger id;
    private String name;
    private String description;
}
