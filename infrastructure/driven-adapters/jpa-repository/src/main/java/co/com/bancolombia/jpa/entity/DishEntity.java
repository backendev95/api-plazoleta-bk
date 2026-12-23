package co.com.bancolombia.jpa.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigInteger;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Table(name = "platos")
public class DishEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(columnDefinition = "BIGINT")
    private BigInteger id;

    @Column(name = "nombre", nullable = false, length = 30)
    private String name;

    @Column(name = "precio", nullable = false)
    private Integer price;

    @Column(name = "descripcion", nullable = false, length = 200)
    private String description;

    @Column(name = "imagen_url", nullable = false, length = 200)
    private String imageUrl;

    @Column(name = "id_categoria", nullable = false)
    private BigInteger categoryId;

    @Column(name = "id_restaurante", nullable = false)
    private BigInteger restaurantId;

    @Column(name = "activo")
    private Boolean active;
}
