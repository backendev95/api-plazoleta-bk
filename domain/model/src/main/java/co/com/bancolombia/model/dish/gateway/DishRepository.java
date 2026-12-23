package co.com.bancolombia.model.dish.gateway;

import co.com.bancolombia.model.dish.Dish;
import co.com.bancolombia.model.pageable.PageResult;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigInteger;
import java.util.Collection;

public interface DishRepository {

    Mono<Dish> createDish(Dish dish);
    Mono<Dish> updateDish(Dish dish);
    Mono<Void> deleteDish(BigInteger id);
    Mono<Dish> getDishById(BigInteger id);
    Flux<Dish> findAllByIds(Collection<BigInteger> ids);
    Mono<PageResult<Dish>> findAllByRestaurantIdAndActive(BigInteger restaurantId, int page, int size);

}
