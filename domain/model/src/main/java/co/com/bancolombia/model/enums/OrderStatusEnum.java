package co.com.bancolombia.model.enums;

import lombok.Getter;

import java.util.List;

@Getter
public enum OrderStatusEnum {
    PENDING("PENDIENTE"),
    IN_PREPARATION("EN PREPARACIÓN"),
    READY("LISTO"),
    DELIVERED("ENTREGADO"),
    CANCELLED("CANCELADO");

    public static final List<OrderStatusEnum> ACTIVE = List.of(PENDING, IN_PREPARATION, READY);

    private final String label;

    OrderStatusEnum(String label) {
        this.label = label;
    }
}
