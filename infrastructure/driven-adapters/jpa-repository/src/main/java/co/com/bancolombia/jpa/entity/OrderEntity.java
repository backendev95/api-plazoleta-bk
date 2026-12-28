package co.com.bancolombia.jpa.entity;

import co.com.bancolombia.jpa.entity.order.OrderDishEntity;
import co.com.bancolombia.model.enums.OrderStatusEnum;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Table(name = "pedidos")
public class OrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(columnDefinition = "BIGINT")
    private BigInteger id;

    @Column(name = "id_cliente", nullable = false)
    private BigInteger clientId;

    @Column(name = "id_restaurante", nullable = false)
    private BigInteger restaurantId;

    @Column(name = "id_chef")
    private BigInteger chefId;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private OrderStatusEnum status;

    @Column(name = "fecha_orden", nullable = false)
    private LocalDateTime orderDate;

    @Column(name = "numero_pin", unique = true, length = 10)
    private String pinNumber;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderDishEntity> dishes = new ArrayList<>();

}
