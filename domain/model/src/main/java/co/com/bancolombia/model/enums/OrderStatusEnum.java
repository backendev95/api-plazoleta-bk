package co.com.bancolombia.model.enums;

import java.util.List;

public enum OrderStatusEnum {
    PENDIENTE,
    EN_PREPARACION,
    LISTO,
    ENTREGADO,
    CANCELADO;

    public static final List<OrderStatusEnum> ACTIVE = List.of(PENDIENTE, EN_PREPARACION, LISTO);

}
