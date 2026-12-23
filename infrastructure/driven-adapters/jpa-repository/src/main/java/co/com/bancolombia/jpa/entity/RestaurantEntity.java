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
@Table(name = "restaurantes", uniqueConstraints = {
        @UniqueConstraint(name = RestaurantEntity.UK_NIT, columnNames = "nit")
})
public class RestaurantEntity {

    public static final String UK_NIT = "uk_restaurantes_nit";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(columnDefinition = "BIGINT")
    private BigInteger id;

    @Column(name = "nombre", nullable = false, length = 100)
    private String name;

    @Column(name = "nit", nullable = false, length = 10)
    private String nit;

    @Column(name = "direccion", length = 200)
    private String address;

    @Column(name = "telefono", length = 200)
    private String phoneNumber;

    @Column(name = "logo_url", length = 200)
    private String logoUrl;

    @Column(name = "id_propietario", length = 200)
    private BigInteger ownerId;

}
