package co.com.bancolombia.jpa.entity.orderDish;

import co.com.bancolombia.jpa.entity.OrderEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Table(name = "pedidos_platos")
public class OrderDishEntity {
    @EmbeddedId
    private OrderDishId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("orderId")
    @JoinColumn(name = "id_pedido", columnDefinition = "BIGINT")
    private OrderEntity order;

    @Column(name = "cantidad", nullable = false)
    private Integer quantity;


}
