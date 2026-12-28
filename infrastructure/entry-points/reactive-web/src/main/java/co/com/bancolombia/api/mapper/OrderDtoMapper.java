package co.com.bancolombia.api.mapper;

import co.com.bancolombia.api.order.dto.request.CreateOrderRequest;
import co.com.bancolombia.api.order.dto.request.UpdateOrderRequest;
import co.com.bancolombia.api.order.dto.response.OrderDishResponse;
import co.com.bancolombia.api.order.dto.response.OrderPageResponse;
import co.com.bancolombia.api.order.dto.response.OrderResponse;
import co.com.bancolombia.api.order.dto.response.OrderTraceResponse;
import co.com.bancolombia.model.order.Order;
import co.com.bancolombia.model.order.OrderDish;
import co.com.bancolombia.model.order.OrderTrace;
import co.com.bancolombia.model.pageable.PageResult;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OrderDtoMapper {

    Order toModel(CreateOrderRequest request);

    Order toModel(UpdateOrderRequest request);

    OrderResponse toResponse(Order dish);

    OrderDishResponse toResponse(OrderDish dish);

    OrderPageResponse toResponse(PageResult<Order> orderPage);

    OrderTraceResponse toResponse(OrderTrace orderTrace);
}
