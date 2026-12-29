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
import co.com.bancolombia.model.order.gateway.OrderRepository;
import co.com.bancolombia.model.restaurant.Restaurant;
import co.com.bancolombia.model.restaurant.gateway.RestaurantRepository;
import co.com.bancolombia.model.role.RoleName;
import co.com.bancolombia.model.user.User;
import co.com.bancolombia.model.user.gateways.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigInteger;
import java.util.List;

public class ValidatorTest {

    private static final BigInteger ID = BigInteger.ONE;
    private static final BigInteger OTHER_ID = BigInteger.TWO;
    private static final BigInteger RESTAURANT_ID = BigInteger.TEN;

    private RestaurantRepository restaurantRepository;
    private DishRepository dishRepository;
    private OrderRepository orderRepository;
    private UserRepository userRepository;
    private Validator validator;

    @BeforeEach
    void setUp() {
        restaurantRepository = mock(RestaurantRepository.class);
        dishRepository = mock(DishRepository.class);
        orderRepository = mock(OrderRepository.class);
        userRepository = mock(UserRepository.class);
        validator = new Validator(restaurantRepository, dishRepository, orderRepository, userRepository);
    }

    //------ PROPIETARIO ------//

    @Test
    void ownershipIsValidForTheOwner() {
        mockRestaurantOwner(ID);

        StepVerifier.create(validator.validateRestaurantOwnership(RESTAURANT_ID, ID))
                .verifyComplete();
    }

    @Test
    void ownershipFailsForAnotherUser() {
        mockRestaurantOwner(OTHER_ID);

        assertCode(validator.validateRestaurantOwnership(RESTAURANT_ID, ID),
                ExceptionCodeEnum.DISH_USER_NOT_AUTHORIZED_OR_NOT_OWNER);
    }

    @Test
    void ownershipFailsWhenRestaurantDoesNotExist() {
        when(restaurantRepository.findByRestaurantId(RESTAURANT_ID)).thenReturn(Mono.empty());

        assertCode(validator.validateRestaurantOwnership(RESTAURANT_ID, ID),
                ExceptionCodeEnum.RESTAURANT_NOT_FOUND);
    }

    // --- rol ---

    @Test
    void roleIsValidWhenItMatches() {
        StepVerifier.create(validator.validateRole(RoleName.CLIENT, RoleName.CLIENT))
                .verifyComplete();
    }

    @Test
    void roleFailsWhenItDoesNotMatch() {
        assertCode(validator.validateRole(RoleName.CLIENT, RoleName.OWNER),
                ExceptionCodeEnum.AUTH_USER_NOT_AUTHORIZED);
    }

    // --- items ---

    @Test
    void validItemsAreReturned() {
        List<OrderDish> items = List.of(new OrderDish(ID, 2));

        StepVerifier.create(validator.validateItems(items))
                .expectNext(items)
                .verifyComplete();
    }

    @Test
    void nullOrEmptyItemsAreRejected() {
        ExceptionCodeEnum code = ExceptionCodeEnum.ORDER_MUST_HAVE_AT_LEAST_ONE_DISH;

        assertCode(validator.validateItems(null), code);
        assertCode(validator.validateItems(List.of()), code);
    }

    @Test
    void invalidItemsAreRejected() {
        ExceptionCodeEnum code = ExceptionCodeEnum.ORDER_DISH_QUANTITY_MUST_BE_GREATER_THAN_ZERO;

        assertCode(validator.validateItems(List.of(new OrderDish(null, 1))), code);
        assertCode(validator.validateItems(List.of(new OrderDish(ID, null))), code);
        assertCode(validator.validateItems(List.of(new OrderDish(ID, 0))), code);
    }

    // --- pedido activo ---

    @Test
    void clientWithoutActiveOrderIsValid() {
        when(orderRepository.existByClientIdAndStatusIn(ID, OrderStatusEnum.ACTIVE))
                .thenReturn(Mono.just(false));

        StepVerifier.create(validator.validateNoActiveOrderClient(ID))
                .verifyComplete();
    }

    @Test
    void clientWithActiveOrderIsRejected() {
        when(orderRepository.existByClientIdAndStatusIn(ID, OrderStatusEnum.ACTIVE))
                .thenReturn(Mono.just(true));

        assertCode(validator.validateNoActiveOrderClient(ID),
                ExceptionCodeEnum.ORDER_ALREADY_IN_PROGRESS);
    }

    // --- mismo restaurante ---

    @Test
    void employeeOfTheSameRestaurantIsValid() {
        Order order = order();
        mockEmployee(RESTAURANT_ID);

        StepVerifier.create(validator.validateSameRestaurant(order, authenticatedUser()))
                .expectNext(order)
                .verifyComplete();
    }

    @Test
    void employeeOfAnotherRestaurantIsRejected() {
        mockEmployee(OTHER_ID);

        assertCode(validator.validateSameRestaurant(order(), authenticatedUser()),
                ExceptionCodeEnum.ORDER_AND_EMPLOYEE_DIFFERENT_RESTAURANT);
    }

    @Test
    void missingEmployeeIsRejected() {
        when(userRepository.getUserById(ID)).thenReturn(Mono.empty());

        assertCode(validator.validateSameRestaurant(order(), authenticatedUser()),
                ExceptionCodeEnum.USER_NOT_FOUND);
    }

    // --- pedido existente ---

    @Test
    void existingOrderIsReturned() {
        Order order = order();
        when(orderRepository.getById(ID)).thenReturn(Mono.just(order));

        StepVerifier.create(validator.validateExistingOrder(ID))
                .expectNext(order)
                .verifyComplete();
    }

    @Test
    void missingOrderIsRejected() {
        when(orderRepository.getById(ID)).thenReturn(Mono.empty());

        assertCode(validator.validateExistingOrder(ID), ExceptionCodeEnum.ORDER_NOT_FOUND);
    }

    // --- platos ---

    @Test
    void availableDishesOfTheRestaurantAreValid() {
        Dish dish = dish(ID, RESTAURANT_ID, true);
        when(dishRepository.findAllByIds(any())).thenReturn(Flux.just(dish));

        StepVerifier.create(validator.validateDishes(List.of(new OrderDish(ID, 1)), RESTAURANT_ID))
                .verifyComplete();
    }

    @Test
    void missingForeignAndInactiveDishesAreReported() {
        Dish foreign = dish(OTHER_ID, OTHER_ID, true);
        Dish inactive = dish(BigInteger.valueOf(3), RESTAURANT_ID, false);
        when(dishRepository.findAllByIds(any())).thenReturn(Flux.just(foreign, inactive));

        List<OrderDish> items = List.of(
                new OrderDish(ID, 1),
                new OrderDish(OTHER_ID, 1),
                new OrderDish(BigInteger.valueOf(3), 1));

        ValidationException exception = assertThrows(ValidationException.class,
                () -> validator.validateDishes(items, RESTAURANT_ID).block());

        assertEquals(List.of(
                        new FieldError("dish.1", ExceptionCodeEnum.ORDER_ONE_OR_MORE_DISHES_NOT_FOUND),
                        new FieldError("dish.2", ExceptionCodeEnum.ORDER_DISHES_MUST_BELONG_TO_SELECTED_RESTAURANT),
                        new FieldError("dish.3", ExceptionCodeEnum.ORDER_ONE_OR_MORE_DISHES_UNAVAILABLE)),
                exception.getErrors());
    }

    // --- ayudas ---

    private void assertCode(Mono<?> result, ExceptionCodeEnum code) {
        BusinessException exception = assertThrows(BusinessException.class, result::block);
        assertEquals(code, exception.getCode());
    }

    private void mockRestaurantOwner(BigInteger ownerId) {
        Restaurant restaurant = mock(Restaurant.class);
        when(restaurant.getOwnerId()).thenReturn(ownerId);
        when(restaurantRepository.findByRestaurantId(RESTAURANT_ID)).thenReturn(Mono.just(restaurant));
    }

    private void mockEmployee(BigInteger restaurantId) {
        User user = mock(User.class);
        when(user.restaurantId()).thenReturn(restaurantId);
        when(userRepository.getUserById(ID)).thenReturn(Mono.just(user));
    }

    private AuthenticatedUser authenticatedUser() {
        AuthenticatedUser user = mock(AuthenticatedUser.class);
        when(user.id()).thenReturn(ID);
        return user;
    }

    private Order order() {
        Order order = mock(Order.class);
        when(order.getRestaurantId()).thenReturn(RESTAURANT_ID);
        return order;
    }

    private Dish dish(BigInteger id, BigInteger restaurantId, boolean active) {
        Dish dish = mock(Dish.class);
        when(dish.getId()).thenReturn(id);
        when(dish.getRestaurantId()).thenReturn(restaurantId);
        when(dish.getActive()).thenReturn(active);
        return dish;
    }
}
