package co.com.bancolombia.model.restaurant;
import lombok.*;
import lombok.NoArgsConstructor;

import java.math.BigInteger;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class Restaurant {

    private BigInteger id;
    private String name;
    private String nit;
    private String address;
    private String phoneNumber;
    private String logoUrl;
    private BigInteger ownerId;
}
