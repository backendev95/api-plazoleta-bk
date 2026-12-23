package co.com.bancolombia.model.restaurant.gateway;

import co.com.bancolombia.model.pageable.PageResult;
import co.com.bancolombia.model.restaurant.Restaurant;
import reactor.core.publisher.Mono;

import java.math.BigInteger;

public interface RestaurantRepository {

    Mono<Restaurant> createRestaurant(Restaurant restaurant);
    Mono<Restaurant> findByRestaurantId(BigInteger id);
    Mono<Boolean> existsById(BigInteger id);
    Mono<PageResult<Restaurant>> getAllRestaurants(int page, int size);

}
