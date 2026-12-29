package co.com.bancolombia.usecase.dish;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.category.Category;
import co.com.bancolombia.model.category.gateway.CategoryRepository;
import co.com.bancolombia.model.dish.Dish;
import co.com.bancolombia.model.dish.gateway.DishRepository;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.exceptions.ValidationException;
import co.com.bancolombia.model.pageable.PageResult;
import co.com.bancolombia.model.restaurant.gateway.RestaurantRepository;
import co.com.bancolombia.model.role.RoleName;
import co.com.bancolombia.usecase.validations.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DishUseCaseTest {

    private static final BigInteger DISH_ID = BigInteger.ONE;
    private static final BigInteger USER_ID = BigInteger.TWO;
    private static final BigInteger RESTAURANT_ID = BigInteger.TEN;
    private static final BigInteger CATEGORY_ID = BigInteger.valueOf(7);
    // Change the type here if Dish.price is not BigInteger
    private static final Integer PRICE = 16300;
    private static final Integer NEW_PRICE = 18000;

    private DishRepository dishRepository;
    private RestaurantRepository restaurantRepository;
    private CategoryRepository categoryRepository;
    private Validator validator;
    private DishUseCase useCase;

    @BeforeEach
    void setUp() {
        dishRepository = mock(DishRepository.class);
        restaurantRepository = mock(RestaurantRepository.class);
        categoryRepository = mock(CategoryRepository.class);
        validator = mock(Validator.class);
        useCase = new DishUseCase(dishRepository, restaurantRepository, categoryRepository, validator);
    }

    @Test
    void createDishSavesAnActiveDishWithoutId() {
        mockOwnership();
        when(categoryRepository.getCategoryById(CATEGORY_ID))
                .thenReturn(Mono.just(mock(Category.class)));
        when(dishRepository.createDish(any()))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(useCase.createDish(dish(), user(RoleName.OWNER)))
                .assertNext(saved -> {
                    assertNull(saved.getId());
                    assertTrue(saved.getActive());
                    assertEquals(PRICE, saved.getPrice());
                })
                .verifyComplete();
    }

    @Test
    void createDishRejectsMissingFields() {
        Dish invalid = dish().toBuilder().name(" ").build();

        StepVerifier.create(useCase.createDish(invalid, user(RoleName.OWNER)))
                .expectError(ValidationException.class)
                .verify();

        verifyNoInteractions(dishRepository);
    }

    @Test
    void createDishRejectsNonOwner() {
        assertCode(useCase.createDish(dish(), user(RoleName.CLIENT)),
                ExceptionCodeEnum.AUTH_USER_NOT_AUTHORIZED);

        verifyNoInteractions(dishRepository);
    }

    @Test
    void createDishRejectsUnknownCategory() {
        mockOwnership();
        when(categoryRepository.getCategoryById(CATEGORY_ID)).thenReturn(Mono.empty());

        assertCode(useCase.createDish(dish(), user(RoleName.OWNER)),
                ExceptionCodeEnum.DISH_CATEGORY_NOT_FOUND);

        verify(dishRepository, never()).createDish(any());
    }

    @Test
    void deleteDishDeletesTheOwnersDish() {
        mockExistingDish();
        mockOwnership();
        when(dishRepository.deleteDish(DISH_ID)).thenReturn(Mono.empty());

        StepVerifier.create(useCase.deleteDish(DISH_ID, user(RoleName.OWNER)))
                .verifyComplete();

        verify(dishRepository).deleteDish(DISH_ID);
    }

    @Test
    void deleteDishFailsWhenDishDoesNotExist() {
        when(dishRepository.getDishById(DISH_ID)).thenReturn(Mono.empty());

        assertCode(useCase.deleteDish(DISH_ID, user(RoleName.OWNER)),
                ExceptionCodeEnum.DISH_NOT_FOUND);

        verify(dishRepository, never()).deleteDish(any());
    }

    @Test
    void changeStatusTogglesTheDish() {
        mockExistingDish();
        mockOwnership();
        when(dishRepository.updateDish(any()))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(useCase.changeStatus(DISH_ID, user(RoleName.OWNER)))
                .verifyComplete();

        ArgumentCaptor<Dish> captor = ArgumentCaptor.forClass(Dish.class);
        verify(dishRepository).updateDish(captor.capture());
        assertEquals(Boolean.FALSE, captor.getValue().getActive());
    }

    @Test
    void updateDishChangesOnlyTheSentFields() {
        mockExistingDish();
        mockOwnership();
        when(dishRepository.updateDish(any()))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        Dish changes = Dish.builder().price(NEW_PRICE).build();

        StepVerifier.create(useCase.updateDish(DISH_ID, changes, user(RoleName.OWNER)))
                .assertNext(updated -> {
                    assertEquals(NEW_PRICE, updated.getPrice());
                    assertEquals("Arroz con leche descremada", updated.getDescription());
                    assertEquals("Arroz con leche", updated.getName());
                })
                .verifyComplete();
    }

    @Test
    void updateDishRejectsZeroPrice() {
        Dish changes = Dish.builder().price(0).build();

        StepVerifier.create(useCase.updateDish(DISH_ID, changes, user(RoleName.OWNER)))
                .expectError(ValidationException.class)
                .verify();

        verifyNoInteractions(dishRepository);
    }

    @Test
    void findDishesReturnsThePage() {
        @SuppressWarnings("unchecked")
        PageResult<Dish> page = mock(PageResult.class);
        when(restaurantRepository.existsById(RESTAURANT_ID)).thenReturn(Mono.just(true));
        when(dishRepository.findAllByRestaurantIdAndActive(RESTAURANT_ID, 0, 10))
                .thenReturn(Mono.just(page));

        StepVerifier.create(useCase.findAllByRestaurantIdAndActiveTrue(
                        RESTAURANT_ID, 0, 10, user(RoleName.CLIENT)))
                .expectNext(page)
                .verifyComplete();
    }

    @Test
    void findDishesFailsWhenRestaurantDoesNotExist() {
        when(restaurantRepository.existsById(RESTAURANT_ID)).thenReturn(Mono.just(false));

        assertCode(useCase.findAllByRestaurantIdAndActiveTrue(
                        RESTAURANT_ID, 0, 10, user(RoleName.OWNER)),
                ExceptionCodeEnum.RESTAURANT_NOT_FOUND);

        verifyNoInteractions(dishRepository);
    }

    private void assertCode(Mono<?> result, ExceptionCodeEnum code) {
        StepVerifier.create(result)
                .expectErrorMatches(error -> error instanceof BusinessException exception
                        && exception.getCode() == code)
                .verify();
    }

    private void mockOwnership() {
        when(validator.validateRestaurantOwnership(RESTAURANT_ID, USER_ID))
                .thenReturn(Mono.empty());
    }

    private void mockExistingDish() {
        when(dishRepository.getDishById(DISH_ID)).thenReturn(Mono.just(dish()));
    }

    private AuthenticatedUser user(String role) {
        AuthenticatedUser user = mock(AuthenticatedUser.class);
        when(user.id()).thenReturn(USER_ID);
        when(user.role()).thenReturn(role);
        return user;
    }

    private Dish dish() {
        return Dish.builder()
                .id(DISH_ID)
                .name("Arroz con leche")
                .price(PRICE)
                .description("Arroz con leche descremada")
                .imageUrl("http://arroz.png")
                .active(true)
                .categoryId(CATEGORY_ID)
                .restaurantId(RESTAURANT_ID)
                .build();
    }
}