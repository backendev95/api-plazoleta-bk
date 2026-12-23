package co.com.bancolombia.jpa.entity.orderDish;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;
import java.math.BigInteger;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class OrderDishId implements Serializable {

    @Column(name = "id_pedido", columnDefinition = "BIGINT")
    private BigInteger orderId;

    @Column(name = "id_plato", columnDefinition = "BIGINT")
    private BigInteger dishId;
}
