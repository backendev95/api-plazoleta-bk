package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.RestaurantEntity;
import co.com.bancolombia.jpa.helper.AdapterOperations;
import co.com.bancolombia.jpa.repository.RestaurantJpaRepository;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.pageable.PageResult;
import co.com.bancolombia.model.restaurant.Restaurant;
import co.com.bancolombia.model.restaurant.gateway.RestaurantRepository;
import org.reactivecommons.utils.ObjectMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.math.BigInteger;
import java.util.Map;

@Repository
public class RestaurantJpaRepositoryAdapter extends AdapterOperations<Restaurant, RestaurantEntity, BigInteger, RestaurantJpaRepository> implements RestaurantRepository
{
    private static final Map<String, ExceptionCodeEnum> UNIQUE_CONSTRAINTS = Map.of(
            RestaurantEntity.UK_NIT, ExceptionCodeEnum.NIT_ALREADY_REGISTERED
    );

    public RestaurantJpaRepositoryAdapter(RestaurantJpaRepository repository, ObjectMapper mapper) {
        super(repository, mapper, restaurant -> mapper.map(restaurant, Restaurant.class));
    }

    @Override
    public Mono<Restaurant> createRestaurant(Restaurant restaurant) {
        return saveReactive(restaurant, UNIQUE_CONSTRAINTS);
    }

    @Override
    public Mono<Restaurant> findByRestaurantId(BigInteger id) {
        return optional(() -> repository.findById(id));
    }

    @Override
    public Mono<Boolean> existsById(BigInteger id) {
        return blocking(() -> repository.existsById(id));
    }

    @Override
    public Mono<PageResult<Restaurant>> getAllRestaurants(int page, int size) {
        return Mono.fromCallable(() -> repository
                        .findAll(PageRequest.of(page, size, Sort.by("name"))))
                .subscribeOn(Schedulers.boundedElastic())
                .map(result -> new PageResult<>(
                        result.getContent().stream().map(this::toEntity).toList(),
                        result.getNumber(),
                        result.getSize(),
                        result.getTotalElements(),
                        result.getTotalPages(),
                        result.isLast()
                ));
    }

}
