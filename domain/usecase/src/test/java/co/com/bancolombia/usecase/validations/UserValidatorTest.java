package co.com.bancolombia.usecase.validations;

import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.order.Order;
import co.com.bancolombia.model.order.gateway.OrderNotificationRepository;
import co.com.bancolombia.model.role.RoleName;
import co.com.bancolombia.model.user.User;
import co.com.bancolombia.model.user.gateways.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

public class UserValidatorTest {

    private static final BigInteger USER_ID = BigInteger.ONE;
    private static final String PHONE = "+573001234567";

    private UserRepository userRepository;
    private OrderNotificationRepository notificationRepository;
    private UserValidator validator;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        notificationRepository = mock(OrderNotificationRepository.class);
        validator = new UserValidator(userRepository, notificationRepository);
    }

    @Test
    void validateOwnerReturnsTheOwner() {
        User user = mock(User.class);
        when(user.roleName()).thenReturn(RoleName.OWNER);
        mockUser(user);

        StepVerifier.create(validator.validateOwner(USER_ID))
                .expectNext(user)
                .verifyComplete();
    }

    @Test
    void validateOwnerRejectsAnotherRole() {
        User user = mock(User.class);
        when(user.roleName()).thenReturn(RoleName.CLIENT);
        mockUser(user);

        assertCode(validator.validateOwner(USER_ID), ExceptionCodeEnum.USER_MUST_HAVE_OWNER_ROLE);
    }

    @Test
    void validateOwnerFailsWhenUserDoesNotExist() {
        when(userRepository.getUserById(USER_ID)).thenReturn(Mono.empty());

        assertCode(validator.validateOwner(USER_ID), ExceptionCodeEnum.USER_NOT_FOUND);
    }

    @Test
    void employeeWithRestaurantIsReturned() {
        User user = mock(User.class);
        when(user.restaurantId()).thenReturn(BigInteger.TEN);
        mockUser(user);

        StepVerifier.create(validator.employeeHaveRestaurantAssigned(USER_ID))
                .expectNext(user)
                .verifyComplete();
    }

    @Test
    void employeeWithoutRestaurantIsRejected() {
        User user = mock(User.class);
        when(user.restaurantId()).thenReturn(null);
        mockUser(user);

        assertCode(validator.employeeHaveRestaurantAssigned(USER_ID),
                ExceptionCodeEnum.EMPLOYEE_NOT_ASSIGNED_TO_RESTAURANT);
    }

    @Test
    void employeeValidationFailsWhenUserDoesNotExist() {
        when(userRepository.getUserById(USER_ID)).thenReturn(Mono.empty());

        assertCode(validator.employeeHaveRestaurantAssigned(USER_ID),
                ExceptionCodeEnum.USER_NOT_FOUND);
    }

    @Test
    void notifyClientSendsTheClientPhone() {
        Order order = order();
        mockClientWithPhone();
        when(notificationRepository.notifyOrderReady(order, PHONE)).thenReturn(Mono.empty());

        StepVerifier.create(validator.notifyClient(order))
                .verifyComplete();

        verify(notificationRepository).notifyOrderReady(order, PHONE);
    }

    @Test
    void notifyClientIgnoresNotificationErrors() {
        Order order = order();
        mockClientWithPhone();
        when(notificationRepository.notifyOrderReady(any(), any()))
                .thenReturn(Mono.error(new IllegalStateException("SNS no disponible")));

        StepVerifier.create(validator.notifyClient(order))
                .verifyComplete();
    }

    @Test
    void notifyClientDoesNothingWhenClientDoesNotExist() {
        Order order = order();
        when(userRepository.getUserById(USER_ID)).thenReturn(Mono.empty());

        StepVerifier.create(validator.notifyClient(order))
                .verifyComplete();

        verifyNoInteractions(notificationRepository);
    }

    private void mockUser(User user) {
        when(userRepository.getUserById(USER_ID)).thenReturn(Mono.just(user));
    }

    private void mockClientWithPhone() {
        User client = mock(User.class);
        when(client.phoneNumber()).thenReturn(PHONE);
        mockUser(client);
    }

    private Order order() {
        Order order = mock(Order.class);
        when(order.getClientId()).thenReturn(USER_ID);
        return order;
    }

    private void assertCode(Mono<?> result, ExceptionCodeEnum code) {
        BusinessException exception = assertThrows(BusinessException.class, result::block);
        assertEquals(code, exception.getCode());
    }
}
