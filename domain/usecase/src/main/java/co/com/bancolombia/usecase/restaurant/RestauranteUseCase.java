package co.com.bancolombia.usecase.restaurant;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.pageable.PageResult;
import co.com.bancolombia.model.restaurant.Restaurant;
import co.com.bancolombia.model.restaurant.gateway.RestaurantRepository;
import co.com.bancolombia.model.role.RoleName;
import co.com.bancolombia.usecase.validations.FieldValidator;
import co.com.bancolombia.usecase.validations.UserValidator;
import co.com.bancolombia.usecase.validations.Validator;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.math.BigInteger;
import java.util.regex.Pattern;

@RequiredArgsConstructor
public class RestauranteUseCase {

    private static final Pattern NAME = Pattern.compile("^(?=.*[A-Za-zÁÉÍÓÚáéíóúÑñÜü])[A-Za-zÁÉÍÓÚáéíóúÑñÜü0-9 ]+$");
    private static final Pattern NIT = Pattern.compile("^[0-9]{10}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?[0-9]{1,12}$");

    private final RestaurantRepository restaurantRepository;
    private final UserValidator userValidator;
    private final Validator validator;

    public Mono<Restaurant> createRestaurant(Restaurant restaurant, AuthenticatedUser authenticatedUser) {
        return validator.validateRole(authenticatedUser.role(), RoleName.ADMIN)
                .then(Mono.defer(() -> validateFields(restaurant)))
                .then(Mono.defer(() -> userValidator.validateOwner(restaurant.getOwnerId())))
                .then(Mono.defer(() -> restaurantRepository.createRestaurant(restaurant)));
    }

    public Mono<PageResult<Restaurant>> getAllRestaurants(int page, int size, AuthenticatedUser authenticatedUser) {
        return validator.validateRole(authenticatedUser.role(), RoleName.CLIENT)
                .then(Mono.defer(() -> restaurantRepository.getAllRestaurants(page, size)))
                .switchIfEmpty(Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.GENERAL_RECORDS_NOT_FOUND)));

    }

    public Mono<Void> validateIsOwnership(BigInteger restaurantId, AuthenticatedUser authenticatedUser) {
        return validator.validateRole(authenticatedUser.role(), RoleName.OWNER)
                .then(Mono.defer(() -> validator.validateRestaurantOwnership(restaurantId, authenticatedUser.id())))
                .then();
    }

    private Mono<Void> validateFields (Restaurant restaurant) {
        return Mono.defer(() -> new FieldValidator()
                .required("name", restaurant.getName())
                .maxLength("name", restaurant.getName(), 100)
                .matches(
                        "name", restaurant.getName(), NAME,
                        ExceptionCodeEnum.RESTAURANT_NAME_MUST_CONTAIN_LETTERS)
                .required("nit",  restaurant.getNit())
                .matches("nit", restaurant.getNit(), NIT,
                        ExceptionCodeEnum.NIT_MUST_BE_NUMERIC_AND_MAX_10_DIGITS)
                .required("address", restaurant.getAddress())
                .required("phoneNumber", restaurant.getPhoneNumber())
                .matches("phoneNumber", restaurant.getPhoneNumber(), PHONE,
                        ExceptionCodeEnum.RESTAURANT_PHONE_MUST_HAVE_MAX_13_CHARACTERS)
                .required("logoUrl", restaurant.getLogoUrl())
                .required("ownerId", restaurant.getOwnerId())
                .validate());
    }


}
