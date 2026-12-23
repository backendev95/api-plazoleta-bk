package co.com.bancolombia.model.dish;
import lombok.*;
import lombok.NoArgsConstructor;

import java.math.BigInteger;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class Dish {

    private BigInteger id;
    private String name;
    private Integer price;
    private String description;
    private String imageUrl;
    private Boolean active;
    private BigInteger categoryId;
    private BigInteger restaurantId;

    public Dish toggleActive() {
        return toBuilder().active(!Boolean.TRUE.equals(active)).build();
    }
}
