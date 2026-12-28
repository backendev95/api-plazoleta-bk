package co.com.bancolombia.usecase.validations;

import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.order.Order;
import co.com.bancolombia.model.order.gateway.OrderNotificationRepository;
import co.com.bancolombia.model.role.RoleName;
import co.com.bancolombia.model.user.User;
import co.com.bancolombia.model.user.gateways.UserRepository;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.math.BigInteger;

@RequiredArgsConstructor
public class UserValidator {

    private final UserRepository userRepository;
    private final OrderNotificationRepository orderNotificationRepository;

    public Mono<User> validateOwner(BigInteger userId) {
        return validateRole(userId, RoleName.OWNER, ExceptionCodeEnum.USER_MUST_HAVE_OWNER_ROLE, "ownerId");
    }

    private Mono<User> validateRole(BigInteger userId, String roleName, ExceptionCodeEnum exception, String field) {
        return userRepository.getUserById(userId)
                .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.USER_NOT_FOUND, field))
                .flatMap(user -> roleName.equals(user.roleName())
                        ? Mono.just(user)
                        : BusinessException.error(exception, field));
    }

    public Mono<User> employeeHaveRestaurantAssigned(BigInteger userId) {
        return userRepository.getUserById(userId)
                .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.USER_NOT_FOUND))
                .flatMap(user -> user.restaurantId() != null
                        ? Mono.just(user)
                        : BusinessException.error(ExceptionCodeEnum.EMPLOYEE_NOT_ASSIGNED_TO_RESTAURANT));
    }

    public Mono<Void> notifyClient(Order order) {
        return userRepository.getUserById(order.getClientId())
                .flatMap(client -> orderNotificationRepository.notifyOrderReady(order, client.phoneNumber()))
                .onErrorResume(e -> Mono.empty());
    }
}
