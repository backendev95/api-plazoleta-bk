package co.com.bancolombia.usecase.order;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.enums.OrderStatusEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.exceptions.ValidationException;
import co.com.bancolombia.model.order.Order;
import co.com.bancolombia.model.order.OrderDish;
import co.com.bancolombia.model.order.OrderTrace;
import co.com.bancolombia.model.order.gateway.OrderRepository;
import co.com.bancolombia.model.order.gateway.OrderTraceRepository;
import co.com.bancolombia.model.pageable.PageResult;
import co.com.bancolombia.model.role.RoleName;
import co.com.bancolombia.model.user.User;
import co.com.bancolombia.usecase.validations.UserValidator;
import co.com.bancolombia.usecase.validations.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigInteger;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OrderUseCaseTest {

    private static final BigInteger ORDER_ID = BigInteger.ONE;
    private static final BigInteger USER_ID = BigInteger.TWO;
    private static final BigInteger OTHER_ID = BigInteger.valueOf(3);
    private static final BigInteger RESTAURANT_ID = BigInteger.TEN;
    private static final String PIN = "123456";
    private static final Instant NOW = Instant.parse("2026-12-12T12:00:00Z");

    private OrderRepository orderRepository;
    private OrderTraceRepository traceRepository;
    private Validator validator;
    private UserValidator userValidator;
    private OrderUseCase useCase;

    @BeforeEach
    void setUp() {
        orderRepository = mock(OrderRepository.class);
        traceRepository = mock(OrderTraceRepository.class);
        validator = mock(Validator.class);
        userValidator = mock(UserValidator.class);
        useCase = new OrderUseCase(orderRepository, traceRepository,
                Clock.fixed(NOW, ZoneOffset.UTC), validator, userValidator);

        when(validator.validateRole(any(), any())).thenReturn(Mono.empty());
        when(orderRepository.saveOrder(any()))
                .thenAnswer(inv -> Mono.just(inv.<Order>getArgument(0)));
        when(traceRepository.register(any())).thenReturn(Mono.empty());
        when(traceRepository.updateStatus(any())).thenReturn(Mono.empty());
    }

    // --- create ---

    @Test
    void createOrderMergesDuplicatesAndRegistersTrace() {
        List<OrderDish> merged = List.of(new OrderDish(BigInteger.ONE, 3));
        mockCreation(merged);

        StepVerifier.create(useCase.createOrder(newOrder(), user()))
                .assertNext(saved -> {
                    assertEquals(OrderStatusEnum.PENDING, saved.getStatus());
                    assertEquals(USER_ID, saved.getClientId());
                    assertNull(saved.getChefId());
                    assertEquals(LocalDateTime.of(2026, 12, 12, 12, 0), saved.getOrderDate());
                    assertEquals(merged, saved.getDishes());
                })
                .verifyComplete();

        verify(traceRepository).register(trace(null, null, "PENDING"));
    }

    @Test
    void createOrderRejectsMissingRestaurant() {
        Order invalid = newOrder().toBuilder().restaurantId(null).build();

        StepVerifier.create(useCase.createOrder(invalid, user()))
                .expectError(ValidationException.class)
                .verify();

        verifyNoInteractions(orderRepository, traceRepository);
    }

    // --- list ---

    @Test
    void listReturnsTheOrdersOfTheEmployeesRestaurant() {
        @SuppressWarnings("unchecked")
        PageResult<Order> page = mock(PageResult.class);
        mockEmployeeRestaurant();
        when(orderRepository.getAllByRestaurantIdStatusIn(
                RESTAURANT_ID, OrderStatusEnum.PENDING, 0, 10)).thenReturn(Mono.just(page));

        StepVerifier.create(useCase.getAllByRestaurantIdAndStatusIn(
                        OrderStatusEnum.PENDING, 0, 10, user()))
                .expectNext(page)
                .verifyComplete();
    }

    @Test
    void listFailsWhenThereAreNoRecords() {
        mockEmployeeRestaurant();
        when(orderRepository.getAllByRestaurantIdStatusIn(
                RESTAURANT_ID, OrderStatusEnum.PENDING, 0, 10)).thenReturn(Mono.empty());

        assertCode(useCase.getAllByRestaurantIdAndStatusIn(OrderStatusEnum.PENDING, 0, 10, user()),
                ExceptionCodeEnum.GENERAL_RECORDS_NOT_FOUND);
    }

    // --- assign ---

    @Test
    void assignMovesOrderToPreparation() {
        mockEmployeeOrder(order(OrderStatusEnum.PENDING, null));

        StepVerifier.create(useCase.assignOrderToEmployee(ORDER_ID, user()))
                .assertNext(saved -> {
                    assertEquals(OrderStatusEnum.IN_PREPARATION, saved.getStatus());
                    assertEquals(USER_ID, saved.getChefId());
                })
                .verifyComplete();

        verify(traceRepository).updateStatus(trace(USER_ID, "PENDING", "IN_PREPARATION"));
    }

    @Test
    void assignRejectsOrderAlreadyMine() {
        mockEmployeeOrder(order(OrderStatusEnum.IN_PREPARATION, USER_ID));

        assertCode(useCase.assignOrderToEmployee(ORDER_ID, user()),
                ExceptionCodeEnum.ORDER_ALREADY_ASSIGNED_TO_EMPLOYEE);
    }

    @Test
    void assignRejectsOrderTakenByAnotherEmployee() {
        mockEmployeeOrder(order(OrderStatusEnum.IN_PREPARATION, OTHER_ID));

        assertCode(useCase.assignOrderToEmployee(ORDER_ID, user()),
                ExceptionCodeEnum.ORDER_ALREADY_ASSIGNED_TO_OTHER_EMPLOYEE);
    }

    // --- ready ---

    @Test
    void readyGeneratesPinTracesAndNotifies() {
        mockEmployeeOrder(order(OrderStatusEnum.IN_PREPARATION, USER_ID));
        when(userValidator.notifyClient(any())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.setOrderReady(ORDER_ID, user()))
                .assertNext(saved -> {
                    assertEquals(OrderStatusEnum.READY, saved.getStatus());
                    assertTrue(saved.getPinNumber().matches("\\d{6}"));
                })
                .verifyComplete();

        verify(traceRepository).updateStatus(trace(USER_ID, "IN_PREPARATION", "READY"));
        verify(userValidator).notifyClient(any());
    }

    @Test
    void readyRejectsAnotherChef() {
        mockEmployeeOrder(order(OrderStatusEnum.IN_PREPARATION, OTHER_ID));

        assertCode(useCase.setOrderReady(ORDER_ID, user()),
                ExceptionCodeEnum.ORDER_ALREADY_ASSIGNED_TO_OTHER_EMPLOYEE);
    }

    @Test
    void readyRejectsWrongStatus() {
        mockEmployeeOrder(order(OrderStatusEnum.PENDING, USER_ID));

        assertCode(useCase.setOrderReady(ORDER_ID, user()),
                ExceptionCodeEnum.ORDER_STATUS_NOT_PREPARING);
        verify(orderRepository, never()).saveOrder(any());
    }

    // --- deliver ---

    @Test
    void deliverAcceptsTheCorrectPin() {
        mockEmployeeOrder(order(OrderStatusEnum.READY, USER_ID));

        StepVerifier.create(useCase.deliverOrder(ORDER_ID, PIN, user()))
                .assertNext(saved -> assertEquals(OrderStatusEnum.DELIVERED, saved.getStatus()))
                .verifyComplete();

        verify(traceRepository).updateStatus(trace(USER_ID, "READY", "DELIVERED"));
    }

    @Test
    void deliverRejectsWrongPin() {
        mockEmployeeOrder(order(OrderStatusEnum.READY, USER_ID));

        assertCode(useCase.deliverOrder(ORDER_ID, "000000", user()),
                ExceptionCodeEnum.ORDER_INCORRECT_PIN_INSERTED);
        verify(orderRepository, never()).saveOrder(any());
    }

    @Test
    void deliverRejectsOrderThatIsNotReady() {
        mockEmployeeOrder(order(OrderStatusEnum.IN_PREPARATION, USER_ID));

        assertCode(useCase.deliverOrder(ORDER_ID, PIN, user()),
                ExceptionCodeEnum.ORDER_STATUS_NOT_READY);
    }

    // --- cancel ---

    @Test
    void cancelCancelsAPendingOrder() {
        mockOrder(order(OrderStatusEnum.PENDING, null));

        StepVerifier.create(useCase.cancelOrder(ORDER_ID, user()))
                .assertNext(saved -> assertEquals(OrderStatusEnum.CANCELLED, saved.getStatus()))
                .verifyComplete();

        verify(traceRepository).updateStatus(trace(null, "PENDING", "CANCELLED"));
    }

    @Test
    void cancelRejectsAnotherClientsOrder() {
        mockOrder(order(OrderStatusEnum.PENDING, null).toBuilder().clientId(OTHER_ID).build());

        assertCode(useCase.cancelOrder(ORDER_ID, user()),
                ExceptionCodeEnum.ORDER_NOT_BELONG_TO_CLIENT);
    }

    @Test
    void cancelRejectsOrderThatIsNotPending() {
        mockOrder(order(OrderStatusEnum.READY, OTHER_ID));

        assertCode(useCase.cancelOrder(ORDER_ID, user()),
                ExceptionCodeEnum.ORDER_STATUS_NOT_PENDING);
    }

    @Test
    void traceFailureDoesNotFailTheOrder() {
        mockOrder(order(OrderStatusEnum.PENDING, null));
        when(traceRepository.updateStatus(any()))
                .thenReturn(Mono.error(new IllegalStateException()));

        StepVerifier.create(useCase.cancelOrder(ORDER_ID, user()))
                .expectNextCount(1)
                .verifyComplete();
    }

    // --- trace query ---

    @Test
    void getTraceReturnsTheClientsTrace() {
        mockOrder(order(OrderStatusEnum.PENDING, null));
        OrderTrace trace = trace(null, null, "PENDING");
        when(traceRepository.findOrderTrace(ORDER_ID)).thenReturn(Mono.just(trace));

        StepVerifier.create(useCase.getOrderTrace(ORDER_ID, user()))
                .expectNext(trace)
                .verifyComplete();
    }

    @Test
    void getTraceRejectsAnotherClient() {
        mockOrder(order(OrderStatusEnum.PENDING, null).toBuilder().clientId(OTHER_ID).build());

        assertCode(useCase.getOrderTrace(ORDER_ID, user()),
                ExceptionCodeEnum.ORDER_NOT_BELONG_TO_CLIENT);
        verifyNoInteractions(traceRepository);
    }

    // --- helpers ---

    private void mockCreation(List<OrderDish> items) {
        when(validator.validateItems(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(validator.validateNoActiveOrderClient(USER_ID)).thenReturn(Mono.empty());
        when(validator.validateDishes(items, RESTAURANT_ID)).thenReturn(Mono.empty());
        when(orderRepository.createOrder(any())).thenAnswer(inv ->
                Mono.just(inv.<Order>getArgument(0).toBuilder().id(ORDER_ID).build()));
    }

    private void mockEmployeeRestaurant() {
        User employee = mock(User.class);
        when(employee.restaurantId()).thenReturn(RESTAURANT_ID);
        when(userValidator.employeeHaveRestaurantAssigned(USER_ID)).thenReturn(Mono.just(employee));
    }

    private void mockOrder(Order order) {
        when(validator.validateExistingOrder(ORDER_ID)).thenReturn(Mono.just(order));
    }

    private void mockEmployeeOrder(Order order) {
        mockOrder(order);
        when(validator.validateSameRestaurant(any(), any())).thenReturn(Mono.just(order));
    }

    private AuthenticatedUser user() {
        AuthenticatedUser user = mock(AuthenticatedUser.class);
        when(user.id()).thenReturn(USER_ID);
        when(user.role()).thenReturn(RoleName.CLIENT);
        return user;
    }

    private Order newOrder() {
        return Order.builder()
                .restaurantId(RESTAURANT_ID)
                .dishes(List.of(new OrderDish(BigInteger.ONE, 1), new OrderDish(BigInteger.ONE, 2)))
                .build();
    }

    private Order order(OrderStatusEnum status, BigInteger chefId) {
        return Order.builder()
                .id(ORDER_ID)
                .clientId(USER_ID)
                .chefId(chefId)
                .restaurantId(RESTAURANT_ID)
                .status(status)
                .pinNumber(PIN)
                .build();
    }

    private OrderTrace trace(BigInteger chefId, String previous, String next) {
        return new OrderTrace(ORDER_ID, USER_ID, RESTAURANT_ID,
                List.of(new OrderTrace.HistoryStatus(chefId, previous, next, NOW)));
    }

    private void assertCode(Mono<?> result, ExceptionCodeEnum code) {
        StepVerifier.create(result)
                .expectErrorMatches(error -> error instanceof BusinessException exception
                        && exception.getCode() == code)
                .verify();
    }

}