package co.com.bancolombia.model.order;
import co.com.bancolombia.model.enums.OrderStatusEnum;
import lombok.*;
import lombok.NoArgsConstructor;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.util.List;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class Order {

    private BigInteger id;
    private BigInteger clientId;
    private BigInteger restaurantId;
    private BigInteger chefId;
    private OrderStatusEnum status;
    private LocalDateTime orderDate;
    private String pinNumber;
    private List<OrderDish> dishes;

}
