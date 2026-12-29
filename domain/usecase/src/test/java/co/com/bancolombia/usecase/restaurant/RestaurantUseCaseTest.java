package co.com.bancolombia.usecase.restaurant;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.exceptions.FieldError;
import co.com.bancolombia.model.exceptions.ValidationException;
import co.com.bancolombia.model.pageable.PageResult;
import co.com.bancolombia.model.restaurant.Restaurant;
import co.com.bancolombia.model.restaurant.gateway.RestaurantRepository;
import co.com.bancolombia.model.role.RoleName;
import co.com.bancolombia.model.user.User;
import co.com.bancolombia.usecase.validations.UserValidator;
import co.com.bancolombia.usecase.validations.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigInteger;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

public class RestaurantUseCaseTest {


    private static final BigInteger USER_ID = BigInteger.ONE;
    private static final BigInteger OWNER_ID = BigInteger.TWO;
    private static final BigInteger RESTAURANT_ID = BigInteger.TEN;

    private RestaurantUseCase useCase;
    private RestaurantRepository restaurantRepository;
    private UserValidator userValidator;
    private Validator validator;

    @BeforeEach
    void setup(){
        restaurantRepository = mock(RestaurantRepository.class);
        userValidator = mock(UserValidator.class);
        validator = mock(Validator.class);

        useCase = new RestaurantUseCase(restaurantRepository, userValidator, validator);
    }

    @Test
    void createRestaurantSavesAValidRestaurant() {
        Restaurant restaurant = restaurant();
        mockRole(RoleName.ADMIN);
        when(userValidator.validateOwner(OWNER_ID)).thenReturn(Mono.just(mock(User.class)));
        when(restaurantRepository.createRestaurant(restaurant)).thenReturn(Mono.just(restaurant));

        StepVerifier.create(useCase.createRestaurant(restaurant, user(RoleName.ADMIN)))
                .expectNext(restaurant)
                .verifyComplete();

        verify(restaurantRepository).createRestaurant(restaurant);
    }


    @Test
    void createRestaurantRejectsAnotherRole() {
        mockRoleError(RoleName.CLIENT, RoleName.ADMIN);

        assertCode(useCase.createRestaurant(restaurant(), user(RoleName.CLIENT)),
                ExceptionCodeEnum.AUTH_USER_NOT_AUTHORIZED);

        verifyNoInteractions(userValidator, restaurantRepository);
    }

    @Test
    void createRestaurantReportsInvalidFormats() {
        mockRole(RoleName.ADMIN);
        Restaurant invalid = restaurant().toBuilder()
                .name("12345")
                .nit("12a")
                .phoneNumber("abc")
                .build();

        ValidationException exception = assertThrows(ValidationException.class,
                () -> useCase.createRestaurant(invalid, user(RoleName.ADMIN)).block());

        assertEquals(List.of(
                        new FieldError("name", ExceptionCodeEnum.RESTAURANT_NAME_MUST_CONTAIN_LETTERS),
                        new FieldError("nit", ExceptionCodeEnum.NIT_MUST_BE_NUMERIC_AND_MAX_10_DIGITS),
                        new FieldError("phoneNumber",
                                ExceptionCodeEnum.RESTAURANT_PHONE_MUST_HAVE_MAX_13_CHARACTERS)),
                exception.getErrors());
        verifyNoInteractions(userValidator, restaurantRepository);
    }

    @Test
    void createRestaurantRejectsAnInvalidOwner() {
        mockRole(RoleName.ADMIN);
        when(userValidator.validateOwner(OWNER_ID))
                .thenReturn(BusinessException.error(ExceptionCodeEnum.USER_MUST_HAVE_OWNER_ROLE));

        assertCode(useCase.createRestaurant(restaurant(), user(RoleName.ADMIN)),
                ExceptionCodeEnum.USER_MUST_HAVE_OWNER_ROLE);

        verifyNoInteractions(restaurantRepository);
    }

    @Test
    void getAllRestaurantsReturnsThePage() {
        @SuppressWarnings("unchecked")
        PageResult<Restaurant> page = mock(PageResult.class);
        mockRole(RoleName.CLIENT);
        when(restaurantRepository.getAllRestaurants(0, 10)).thenReturn(Mono.just(page));

        StepVerifier.create(useCase.getAllRestaurants(0, 10, user(RoleName.CLIENT)))
                .expectNext(page)
                .verifyComplete();
    }

    @Test
    void getAllRestaurantsFailsWhenThereAreNoRecords() {
        mockRole(RoleName.CLIENT);
        when(restaurantRepository.getAllRestaurants(0, 10)).thenReturn(Mono.empty());

        assertCode(useCase.getAllRestaurants(0, 10, user(RoleName.CLIENT)),
                ExceptionCodeEnum.GENERAL_RECORDS_NOT_FOUND);
    }

    @Test
    void validateIsOwnershipCompletesForTheOwner() {
        mockRole(RoleName.OWNER);
        when(validator.validateRestaurantOwnership(RESTAURANT_ID, USER_ID))
                .thenReturn(Mono.empty());

        StepVerifier.create(useCase.validateIsOwnership(RESTAURANT_ID, user(RoleName.OWNER)))
                .verifyComplete();

        verify(validator).validateRestaurantOwnership(RESTAURANT_ID, USER_ID);
    }

    @Test
    void validateIsOwnershipFailsForAnotherOwner() {
        mockRole(RoleName.OWNER);
        when(validator.validateRestaurantOwnership(RESTAURANT_ID, USER_ID))
                .thenReturn(BusinessException.error(
                        ExceptionCodeEnum.DISH_USER_NOT_AUTHORIZED_OR_NOT_OWNER));

        assertCode(useCase.validateIsOwnership(RESTAURANT_ID, user(RoleName.OWNER)),
                ExceptionCodeEnum.DISH_USER_NOT_AUTHORIZED_OR_NOT_OWNER);
    }

    // --- helpers ---

    private void assertCode(Mono<?> result, ExceptionCodeEnum code) {
        StepVerifier.create(result)
                .expectErrorMatches(error -> error instanceof BusinessException exception
                        && exception.getCode() == code)
                .verify();
    }

    private void mockRole(String role) {
        when(validator.validateRole(role, role)).thenReturn(Mono.empty());
    }

    private void mockRoleError(String actual, String required) {
        when(validator.validateRole(actual, required))
                .thenReturn(BusinessException.error(ExceptionCodeEnum.AUTH_USER_NOT_AUTHORIZED));
    }

    private AuthenticatedUser user(String role) {
        AuthenticatedUser user = mock(AuthenticatedUser.class);
        when(user.id()).thenReturn(USER_ID);
        when(user.role()).thenReturn(role);
        return user;
    }

    private Restaurant restaurant() {
        return Restaurant.builder()
                .name("La Casa 24")
                .nit("9001234567")
                .address("Calle 10 # 5-20")
                .phoneNumber("+573001234567")
                .logoUrl("http://logo.png")
                .ownerId(OWNER_ID)
                .build();
    }
}
