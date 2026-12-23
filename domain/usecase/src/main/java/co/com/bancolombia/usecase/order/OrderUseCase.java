package co.com.bancolombia.usecase.order;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.enums.OrderStatusEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.order.Order;
import co.com.bancolombia.model.order.OrderDish;
import co.com.bancolombia.model.order.gateway.OrderRepository;
import co.com.bancolombia.model.pageable.PageResult;
import co.com.bancolombia.model.role.RoleName;
import co.com.bancolombia.model.user.User;
import co.com.bancolombia.usecase.validations.FieldValidator;
import co.com.bancolombia.usecase.validations.UserValidator;
import co.com.bancolombia.usecase.validations.Validator;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.math.BigInteger;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class OrderUseCase {

    private final OrderRepository orderRepository;
    private final Clock clock;
    private final Validator validator;
    private final UserValidator userValidator;

    public Mono<Order> createOrder(Order order, AuthenticatedUser authenticatedUser) {
        return validator.validateRole(authenticatedUser.role(), RoleName.CLIENT)
                .then(Mono.defer(() -> validateFields(order)))
                .then(Mono.defer(()-> validator.validateItems(order.getDishes())))
                .map(this::mergeDuplicates)
                .flatMap(items -> validator.validateNoActiveOrderClient(authenticatedUser.id())
                        .then(validator.validateDishes(items, order.getRestaurantId()))
                        .thenReturn(items))
                .map(items -> order.toBuilder()
                        .id(null)
                        .chefId(null)
                        .clientId(authenticatedUser.id())
                        .restaurantId(order.getRestaurantId())
                        .status(OrderStatusEnum.PENDIENTE)
                        .orderDate(LocalDateTime.now(clock))
                        .dishes(items)
                        .build())
                .flatMap(orderRepository::createOrder);
    }

    public Mono<PageResult<Order>> getAllByRestaurantIdAndStatusIn(
            OrderStatusEnum orderStatusEnum,
            int page,
            int size,
            AuthenticatedUser authenticatedUser) {

        return validator.validateRole(authenticatedUser.role(), RoleName.EMPLOYEE)
                .then(userValidator.employeeHaveRestaurantAssigned(authenticatedUser.id()))
                .flatMap(user -> orderRepository
                        .getAllByRestaurantIdStatusIn(
                                user.restaurantId(),
                                orderStatusEnum,
                                page,
                                size))
                .switchIfEmpty(Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.GENERAL_RECORDS_NOT_FOUND)));
    }

    public Mono<Order> assignOrderToEmployee(BigInteger orderId, AuthenticatedUser authenticatedUser) {
        return validator.validateRole(authenticatedUser.role(), RoleName.EMPLOYEE)
                .then(orderRepository.getById(orderId))
                .switchIfEmpty(Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.ORDER_NOT_FOUND)))
                .flatMap(order -> authenticatedUser.id().equals(order.getChefId())
                        ? Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.ORDER_ALREADY_ASSIGNED_TO_EMPLOYEE))
                        : Mono.just(order))
                .flatMap(order -> OrderStatusEnum.PENDIENTE.equals(order.getStatus())
                        ? validator.validateSameRestaurant(order, authenticatedUser)
                        : Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.ORDER_STATUS_NOT_PENDING)))
                .map(order -> order.toBuilder()
                        .chefId(authenticatedUser.id())
                        .status(OrderStatusEnum.EN_PREPARACION)
                        .build())
                .flatMap(orderRepository::saveOrder);
    }

    private Mono<Void> validateFields(Order order) {
        return Mono.defer(() -> new FieldValidator()
                .required("restaurantId", order.getRestaurantId())
                .required("dishes", order.getDishes())
                .validate());
    }

    private List<OrderDish> mergeDuplicates(List<OrderDish> items) {
        return items.stream()
                .collect(Collectors.toMap(OrderDish::dishId, OrderDish::quantity,
                        Integer::sum, LinkedHashMap::new))
                .entrySet().stream()
                .map(merge -> new OrderDish(merge.getKey(), merge.getValue()))
                .toList();
    }
}
