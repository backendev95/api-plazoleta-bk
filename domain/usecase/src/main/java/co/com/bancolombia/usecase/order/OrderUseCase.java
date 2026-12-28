package co.com.bancolombia.usecase.order;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.enums.OrderStatusEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.order.Order;
import co.com.bancolombia.model.order.OrderDish;
import co.com.bancolombia.model.order.OrderTrace;
import co.com.bancolombia.model.order.gateway.OrderRepository;
import co.com.bancolombia.model.order.gateway.OrderTraceRepository;
import co.com.bancolombia.model.pageable.PageResult;
import co.com.bancolombia.model.role.RoleName;
import co.com.bancolombia.usecase.validations.FieldValidator;
import co.com.bancolombia.usecase.validations.UserValidator;
import co.com.bancolombia.usecase.validations.Validator;
import reactor.core.publisher.Mono;

import java.math.BigInteger;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public record OrderUseCase (
        OrderRepository orderRepository,
        OrderTraceRepository orderTraceRepository,
        Clock clock,
        Validator validator,
        UserValidator userValidator
) {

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
                        .status(OrderStatusEnum.PENDING)
                        .orderDate(LocalDateTime.now(clock))
                        .dishes(items)
                        .build())
                .flatMap(orderRepository::createOrder)
                .flatMap(saved -> changeStatusForOrderTrace(
                        saved,
                        null,
                        saved.getStatus().name()));
    }

    public Mono<PageResult<Order>> getAllByRestaurantIdAndStatusIn(
            OrderStatusEnum orderStatusEnum,
            int page, int size,
            AuthenticatedUser authenticatedUser) {

        return validator.validateRole(authenticatedUser.role(), RoleName.EMPLOYEE)
                .then(userValidator.employeeHaveRestaurantAssigned(authenticatedUser.id()))
                .flatMap(user -> orderRepository
                        .getAllByRestaurantIdStatusIn(
                                user.restaurantId(),
                                orderStatusEnum,
                                page,
                                size))
                .switchIfEmpty(Mono.defer(() -> BusinessException
                        .error(ExceptionCodeEnum.GENERAL_RECORDS_NOT_FOUND)));
    }

    public Mono<Order> assignOrderToEmployee(BigInteger orderId, AuthenticatedUser authenticatedUser) {
        return findOrderForRole(orderId, authenticatedUser, RoleName.EMPLOYEE)
                .flatMap(order -> validator.validateSameRestaurant(order, authenticatedUser))
                .flatMap(order -> authenticatedUser.id().equals(order.getChefId())
                        ? Mono.defer(() -> BusinessException
                        .error(ExceptionCodeEnum.ORDER_ALREADY_ASSIGNED_TO_EMPLOYEE))
                        : Mono.just(order))
                .flatMap(order -> OrderStatusEnum.PENDING.equals(order.getStatus())
                        ? Mono.just(order)
                        : Mono.defer(() -> BusinessException
                        .error(ExceptionCodeEnum.ORDER_ALREADY_ASSIGNED_TO_OTHER_EMPLOYEE)))
                .map(order -> order.toBuilder()
                        .chefId(authenticatedUser.id())
                        .status(OrderStatusEnum.IN_PREPARATION)
                        .build())
                .flatMap(orderRepository::saveOrder)
                .flatMap(saved -> changeStatusForOrderTrace(
                        saved,
                        OrderStatusEnum.PENDING.name(),
                        saved.getStatus().name()));
    }

    public Mono<Order> setOrderReady(BigInteger orderId, AuthenticatedUser authenticatedUser) {
        return findOrderForRole(orderId, authenticatedUser, RoleName.EMPLOYEE)
                .flatMap(order -> validator.validateSameRestaurant(order, authenticatedUser))
                .flatMap(order -> requireAssignedChef(order, authenticatedUser))
                .flatMap(order -> OrderStatusEnum.IN_PREPARATION.equals(order.getStatus())
                        ? Mono.just(order)
                        : Mono.defer(() -> BusinessException
                        .error(ExceptionCodeEnum.ORDER_STATUS_NOT_PREPARING, getStatus(order.getStatus()))))
                .map(order -> order.toBuilder()
                        .status(OrderStatusEnum.READY)
                        .pinNumber(PinGenerator.generate())
                        .build())
                .flatMap(orderRepository::saveOrder)
                .flatMap(saved -> changeStatusForOrderTrace(
                        saved,
                        OrderStatusEnum.IN_PREPARATION.name(),
                        saved.getStatus().name()))
                .flatMap(saved -> userValidator.notifyClient(saved)
                        .thenReturn(saved));
    }

    public Mono<Order> deliverOrder(BigInteger orderId, String pinNumber, AuthenticatedUser authenticatedUser) {
        return findOrderForRole(orderId, authenticatedUser, RoleName.EMPLOYEE)
                .flatMap(order -> validator.validateSameRestaurant(order, authenticatedUser))
                .flatMap(order -> requireAssignedChef(order, authenticatedUser))
                .flatMap(order -> OrderStatusEnum.READY.equals(order.getStatus())
                        ? Mono.just(order)
                        : Mono.defer(() -> BusinessException
                        .error(ExceptionCodeEnum.ORDER_STATUS_NOT_READY, getStatus(order.getStatus()))))
                .flatMap(order -> pinNumber.equals(order.getPinNumber())
                        ? Mono.just(order)
                        : Mono.defer(() -> BusinessException
                        .error(ExceptionCodeEnum.ORDER_INCORRECT_PIN_INSERTED)))
                .map(order -> order.toBuilder()
                        .status(OrderStatusEnum.DELIVERED)
                        .build())
                .flatMap(orderRepository::saveOrder)
                .flatMap(saved -> changeStatusForOrderTrace(
                        saved,
                        OrderStatusEnum.READY.name(),
                        saved.getStatus().name()));
    }

    public Mono<Order> cancelOrder(BigInteger orderId, AuthenticatedUser authenticatedUser) {
        return findOrderForRole(orderId, authenticatedUser, RoleName.CLIENT)
                .flatMap(order -> authenticatedUser.id().equals(order.getClientId())
                        ? Mono.just(order)
                        : Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.ORDER_NOT_BELONG_TO_CLIENT)))
                .flatMap(order -> OrderStatusEnum.PENDING.equals(order.getStatus())
                        ? Mono.just(order)
                        : Mono.defer(() -> BusinessException
                        .error(ExceptionCodeEnum.ORDER_STATUS_NOT_PENDING,
                                getStatus(order.getStatus()))))
                .map(order -> order.toBuilder()
                        .status(OrderStatusEnum.CANCELLED)
                        .build())
                .flatMap(orderRepository::saveOrder)
                .flatMap(saved -> changeStatusForOrderTrace(
                        saved,
                        OrderStatusEnum.PENDING.name(),
                        saved.getStatus().name()));
    }

    public Mono<OrderTrace> getOrderTrace(BigInteger orderId, AuthenticatedUser authenticatedUser) {
        return findOrderForRole(orderId, authenticatedUser, RoleName.CLIENT)
                .switchIfEmpty(Mono.defer(() ->
                        BusinessException.error(ExceptionCodeEnum.ORDER_NOT_FOUND)))
                .doOnNext(order -> System.out.println(
                        "usuario: " + authenticatedUser.id() + " | cliente: " + order.getClientId() +
                                "| order status: " +  order.getStatus().name()))
                .flatMap(order -> authenticatedUser.id().equals(order.getClientId())
                        ? Mono.just(order)
                        : Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.ORDER_NOT_BELONG_TO_CLIENT)))
                .flatMap(order -> orderTraceRepository.findOrderTrace(order.getId())
                        .switchIfEmpty(Mono.defer(() ->
                                BusinessException.error(ExceptionCodeEnum.ORDER_NOT_FOUND))));
    }

    // ------------------------------- HELPERS ------------------------------- //


    private Mono<Order> findOrderForRole(BigInteger orderId, AuthenticatedUser user, String role) {
        return validator.validateRole(user.role(), role)
                .then(validator.validateExistingOrder(orderId));
    }

    private Mono<Order> requireAssignedChef(Order order, AuthenticatedUser user) {
        return user.id().equals(order.getChefId())
                ? Mono.just(order)
                : BusinessException.error(ExceptionCodeEnum.ORDER_ALREADY_ASSIGNED_TO_OTHER_EMPLOYEE);
    }

    private String getStatus(OrderStatusEnum orderStatusEnum) {
        return orderStatusEnum.getLabel();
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

    private Mono<Order> changeStatusForOrderTrace(Order order, String previousStatus, String newStatus) {
        OrderTrace orderTrace = new OrderTrace(
                order.getId(),
                order.getClientId(),
                order.getRestaurantId(),
                List.of(new OrderTrace
                        .HistoryStatus(
                        order.getChefId(),
                        previousStatus,
                        newStatus,
                        Instant.now(clock))));

        Mono<Void> call = previousStatus == null
                ? orderTraceRepository.register(orderTrace)
                : orderTraceRepository.updateStatus(orderTrace);

        return call
                .onErrorResume(error -> Mono.empty())
                .thenReturn(order);
    }

}
