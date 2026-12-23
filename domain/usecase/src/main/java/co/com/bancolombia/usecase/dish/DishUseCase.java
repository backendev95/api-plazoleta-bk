package co.com.bancolombia.usecase.dish;

import co.com.bancolombia.model.auth.AuthenticatedUser;
import co.com.bancolombia.model.category.gateway.CategoryRepository;
import co.com.bancolombia.model.dish.Dish;
import co.com.bancolombia.model.dish.gateway.DishRepository;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.pageable.PageResult;
import co.com.bancolombia.model.restaurant.gateway.RestaurantRepository;
import co.com.bancolombia.model.role.RoleName;
import co.com.bancolombia.usecase.validations.FieldValidator;
import co.com.bancolombia.usecase.validations.Validator;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.math.BigInteger;

@RequiredArgsConstructor
public class DishUseCase {

    private final DishRepository dishRepository;
    private final RestaurantRepository  restaurantRepository;
    private final CategoryRepository categoryRepository;
    private final Validator validator;

    public Mono<Dish> createDish(Dish dish, AuthenticatedUser authenticatedUser) {
        return validateFields(dish)
                .then(Mono.defer(() -> validateIsOwner(authenticatedUser.role())))
                .then(Mono.defer(() -> validator.validateRestaurantOwnership(dish.getRestaurantId(), authenticatedUser.id())))
                .then(Mono.defer(() -> validateCategory(dish.getCategoryId())))
                .then(Mono.defer(() -> dishRepository.createDish(
                        Dish.builder()
                                .id(null)
                                .name(dish.getName())
                                .price(dish.getPrice())
                                .description(dish.getDescription())
                                .imageUrl(dish.getImageUrl())
                                .active(Boolean.TRUE)
                                .categoryId(dish.getCategoryId())
                                .restaurantId(dish.getRestaurantId())
                                .build())
                        )
                );
    }

    public Mono<Void> deleteDish(BigInteger id, AuthenticatedUser authenticatedUser) {
        return validateIsOwner(authenticatedUser.role())
                .then(Mono.defer(() -> dishRepository.getDishById(id)))
                .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.DISH_NOT_FOUND))
                .flatMap(dish -> validator.validateRestaurantOwnership(dish.getRestaurantId(), authenticatedUser.id())
                        .thenReturn(dish))
                .flatMap(dish -> dishRepository.deleteDish(dish.getId()));
    }

    public Mono<Void> changeStatus(BigInteger id, AuthenticatedUser authenticatedUser) {
        return validateIsOwner(authenticatedUser.role())
                .then(Mono.defer(() -> dishRepository.getDishById(id)))
                .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.DISH_NOT_FOUND))
                .flatMap(dish -> validator.validateRestaurantOwnership(dish.getRestaurantId(), authenticatedUser.id())
                        .thenReturn(dish))
                .map(Dish::toggleActive)
                .flatMap(dishRepository::updateDish)
                .then();
    }

    public Mono<Dish> updateDish(BigInteger id, Dish dish, AuthenticatedUser authenticatedUser) {
        return validateIsOwner(authenticatedUser.role())
                .then(Mono.defer(() -> new FieldValidator().positive("price", dish.getPrice()).validate()))
                .then(Mono.defer(() -> dishRepository.getDishById(id)))
                .switchIfEmpty(Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.DISH_NOT_FOUND)))
                .flatMap(existing -> validator.validateRestaurantOwnership(existing.getRestaurantId(), authenticatedUser.id())
                        .thenReturn(existing))
                .map(existing -> existing.toBuilder()
                        .price(dish.getPrice() != null ? dish.getPrice() : existing.getPrice())
                        .description(dish.getDescription() != null ? dish.getDescription() : existing.getDescription())
                        .build())
                .flatMap(dishRepository::updateDish);
    }

    public Mono<PageResult<Dish>> findAllByRestaurantIdAndActiveTrue(BigInteger restaurantId, int page, int size, AuthenticatedUser authenticatedUser) {
        return validateIsClientAndOwner(authenticatedUser.role())
                .then(Mono.defer(() -> restaurantRepository.existsById(restaurantId)))
                .filter(Boolean::booleanValue)
                .switchIfEmpty(Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.RESTAURANT_NOT_FOUND)))
                .then(Mono.defer(() -> dishRepository.findAllByRestaurantIdAndActive(restaurantId, page, size)))
                .switchIfEmpty(Mono.defer(() -> BusinessException.error(ExceptionCodeEnum.GENERAL_RECORDS_NOT_FOUND)));
    }

    // helpesrs //

    private Mono<Void> validateFields(Dish dish) {
        return Mono.defer(() -> new FieldValidator()
                .required("name", dish.getName())
                .maxLength("name", dish.getName(), 100)
                .required("price", dish.getPrice())
                .positive("price", dish.getPrice())
                .required("description", dish.getDescription())
                .required("imageUrl", dish.getImageUrl())
                .required("categoryId", dish.getCategoryId())
                .required("restaurantId", dish.getRestaurantId())
                .validate());
    }

    private Mono<Void> validateIsOwner(String roleName) {
        return RoleName.OWNER.equals(roleName)
                ? Mono.empty()
                : BusinessException.error(ExceptionCodeEnum.AUTH_USER_NOT_AUTHORIZED);
    }

    private Mono<Void> validateIsClientAndOwner(String roleName) {
        if(RoleName.CLIENT.equals(roleName) || RoleName.OWNER.equals(roleName)) {
            return Mono.empty();
        }
        return BusinessException.error(ExceptionCodeEnum.AUTH_USER_NOT_AUTHORIZED);
    }


    private Mono<Void> validateCategory(BigInteger categoryId) {
        return categoryRepository.getCategoryById(categoryId)
                .switchIfEmpty(BusinessException.error(ExceptionCodeEnum.DISH_CATEGORY_NOT_FOUND))
                .then();
    }

}

