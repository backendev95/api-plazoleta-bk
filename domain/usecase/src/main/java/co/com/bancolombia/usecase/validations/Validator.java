package co.com.bancolombia.usecase.validations;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.dish.Dish;
import co.com.bancolombia.model.dish.gateway.DishRepository;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.enums.OrderStatusEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.exceptions.FieldError;
import co.com.bancolombia.model.exceptions.ValidationException;
import co.com.bancolombia.model.order.Order;
import co.com.bancolombia.model.order.OrderDish;
import co.com.bancolombia.model.order.OrderTrace;
import co.com.bancolombia.model.order.gateway.OrderRepository;
import co.com.bancolombia.model.restaurant.gateway.RestaurantRepository;
import co.com.bancolombia.model.user.gateways.UserRepository;
import reactor.core.publisher.Mono;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record Validator(
        RestaurantRepository restaurantRepository,
        DishRepository dishRepository,
        OrderRepository orderRepository,
        UserRepository userRepository
) {


    public Mono<Void> validateRestaurantOwnership(BigInteger restaurantId, BigInteger userId) {
        return restaurantRepository.findByRestaurantId(restaurantId)
                .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.RESTAURANT_NOT_FOUND))
                .filter(restaurant -> userId.equals(restaurant.getOwnerId()))
                .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.DISH_USER_NOT_AUTHORIZED_OR_NOT_OWNER))
                .then();
    }

    public Mono<Void> validateRole(String roleName, String matchesRoleName) {
        return matchesRoleName.equals(roleName)
                ? Mono.empty()
                : BusinessException.error(ExceptionCodeEnum.AUTH_USER_NOT_AUTHORIZED);
    }

    public Mono<List<OrderDish>> validateItems(List<OrderDish> items) {
        if (items == null || items.isEmpty()) {
            return BusinessException.error(ExceptionCodeEnum.ORDER_MUST_HAVE_AT_LEAST_ONE_DISH);
        }
        boolean itemsInvalidos = items.stream()
                .anyMatch(item -> item.dishId() == null || item.quantity() == null || item.quantity() <= 0);
        return itemsInvalidos
                ? BusinessException.error(ExceptionCodeEnum.ORDER_DISH_QUANTITY_MUST_BE_GREATER_THAN_ZERO)
                : Mono.just(items);
    }

    public Mono<Void> validateNoActiveOrderClient (BigInteger clientId) {
        return orderRepository.existByClientIdAndStatusIn(clientId, OrderStatusEnum.ACTIVE)
                .flatMap(exists -> exists
                        ? BusinessException.<Void>error(ExceptionCodeEnum.ORDER_ALREADY_IN_PROGRESS)
                        : Mono.<Void>empty());
    }

    public Mono<Order> validateSameRestaurant(Order order, AuthenticatedUser authenticatedUser) {
        return userRepository.getUserById(authenticatedUser.id())
                .switchIfEmpty(Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.USER_NOT_FOUND)))
                .filter(user -> order.getRestaurantId().equals(user.restaurantId()))
                .switchIfEmpty(Mono.defer(() ->
                        BusinessException.error(ExceptionCodeEnum.ORDER_AND_EMPLOYEE_DIFFERENT_RESTAURANT)))
                .thenReturn(order);
    }

    public Mono<Order> validateExistingOrder(BigInteger orderId) {
        return orderRepository.getById(orderId)
                .switchIfEmpty(Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.ORDER_NOT_FOUND)));
    }

    public Mono<Void> validateDishes(List<OrderDish> dishes, BigInteger restaurantId) {
        Set<BigInteger> ids = dishes.stream()
                .map(OrderDish::dishId)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return dishRepository.findAllByIds(ids)
                .collectList()
                .flatMap(found -> {
                    List<FieldError> errors = new ArrayList<>();

                    Set<BigInteger> foundIds = found.stream()
                            .map(Dish::getId)
                            .collect(Collectors.toSet());

                    ids.stream()
                            .filter(id -> !foundIds.contains(id))
                            .forEach(id -> errors.add(
                                    new FieldError("dish." + id, ExceptionCodeEnum.ORDER_ONE_OR_MORE_DISHES_NOT_FOUND)));

                    found.stream()
                            .filter(dish -> !restaurantId.equals(dish.getRestaurantId()))
                            .forEach(dish -> errors.add(
                                    new FieldError("dish." + dish.getId(), ExceptionCodeEnum.ORDER_DISHES_MUST_BELONG_TO_SELECTED_RESTAURANT)));

                    found.stream()
                            .filter(dish -> !Boolean.TRUE.equals(dish.getActive()))
                            .forEach(dish -> errors.add(
                                    new FieldError("dish." + dish.getId(), ExceptionCodeEnum.ORDER_ONE_OR_MORE_DISHES_UNAVAILABLE)));

                    return errors.isEmpty()
                            ? Mono.<Void>empty()
                            : Mono.<Void>error(new ValidationException(List.copyOf(errors)));
                });
    }

}
