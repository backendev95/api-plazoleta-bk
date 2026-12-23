package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.OrderEntity;
import co.com.bancolombia.jpa.entity.orderDish.OrderDishEntity;
import co.com.bancolombia.jpa.entity.orderDish.OrderDishId;
import co.com.bancolombia.jpa.helper.AdapterOperations;
import co.com.bancolombia.jpa.repository.OrderJpaRepository;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.enums.OrderStatusEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.order.Order;
import co.com.bancolombia.model.order.OrderDish;
import co.com.bancolombia.model.order.gateway.OrderRepository;
import co.com.bancolombia.model.pageable.PageResult;
import org.reactivecommons.utils.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.math.BigInteger;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class OrderJpaRepositoryAdapter extends AdapterOperations<Order, OrderEntity, BigInteger, OrderJpaRepository> implements OrderRepository
{
    public OrderJpaRepositoryAdapter(OrderJpaRepository repository, ObjectMapper mapper) {
        super(repository, mapper, order -> mapper.map(order, Order.class));
    }

    @Override
    public Mono<Order> createOrder(Order order) {
        return blocking(() -> toDomain(repository.save(toEntity(order))));
    }

    @Override
    public Mono<Boolean> existByClientIdAndStatusIn(BigInteger clientId, List<OrderStatusEnum> statuses) {
        return blocking(() -> repository.existsByClientIdAndStatusIn(clientId, statuses));
    }

    @Override
    public Mono<PageResult<Order>> getAllByRestaurantIdStatusIn(
            BigInteger restaurantId,
            OrderStatusEnum orderStatusEnum,
            int page, int size) {

        return blocking(() -> {
            Page<OrderEntity> result = repository.getAllByRestaurantIdAndStatus(
                    restaurantId,
                    orderStatusEnum,
                    PageRequest.of(page, size, Sort.by("orderDate", "id")));

            List<BigInteger> ids = result.getContent().stream().map(OrderEntity::getId).toList();

            Map<BigInteger, OrderEntity> dishes = ids.isEmpty()
                    ? Map.of()
                    : repository.findAllByIdIn(ids).stream()
                            .collect(Collectors.toMap(OrderEntity::getId, Function.identity()));

            List<Order> content = ids.stream()
                    .map(dishes::get)
                    .map(this::toDomain)
                    .toList();

            return new PageResult<>(content, result.getNumber(), result.getSize(),
                    result.getTotalElements(), result.getTotalPages(), result.isLast());

        });
    }

    @Override
    public Mono<Order> getById(BigInteger id) {
        return blocking(() -> repository.findById(id).map(this::toDomain))
                .flatMap(Mono::justOrEmpty);
    }

    @Override
    public Mono<Order> saveOrder(Order order) {
        return blocking(() -> toDomain(repository.save(toEntity(order))));
    }

    private OrderEntity toEntity(Order order) {
        OrderEntity entity = new OrderEntity();
        entity.setId(order.getId());
        entity.setChefId(order.getChefId());
        entity.setClientId(order.getClientId());
        entity.setRestaurantId(order.getRestaurantId());
        entity.setStatus(order.getStatus());
        entity.setOrderDate(order.getOrderDate());

        order.getDishes().forEach(item -> {
            OrderDishEntity dish = new OrderDishEntity();
            dish.setId(new OrderDishId(order.getId(), item.dishId()));
            dish.setOrder(entity);
            dish.setQuantity(item.quantity());
            entity.getDishes().add(dish);
        });
        return entity;
    }

    private Order toDomain(OrderEntity entity) {
        return Order.builder()
                .id(entity.getId())
                .chefId(entity.getChefId())
                .clientId(entity.getClientId())
                .restaurantId(entity.getRestaurantId())
                .status(entity.getStatus())
                .orderDate(entity.getOrderDate())
                .dishes(entity.getDishes().stream()
                        .map(orderDish -> new OrderDish(orderDish.getId().getDishId(), orderDish.getQuantity()))
                        .toList())
                .build();
    }

}
