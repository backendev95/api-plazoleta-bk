package co.com.bancolombia.jpa.entity.employeerestaurant;

import jakarta.persistence.Column;

import java.io.Serializable;
import java.math.BigInteger;

public class EmployeeRestaurantEntity implements Serializable {

    @Column(name = "id_restaurante")
    private BigInteger restaurantId;

    @Column(name = "id_empleado")
    private BigInteger employeeId;
}
