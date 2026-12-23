package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.DishEntity;
import co.com.bancolombia.jpa.helper.AdapterOperations;
import co.com.bancolombia.jpa.repository.DishJpaRepository;
import co.com.bancolombia.model.dish.Dish;
import co.com.bancolombia.model.dish.gateway.DishRepository;
import co.com.bancolombia.model.pageable.PageResult;
import org.reactivecommons.utils.ObjectMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.math.BigInteger;
import java.util.Collection;
import java.util.Map;

@Repository
public class DishJpaRepositoryAdapter extends AdapterOperations<Dish, DishEntity, BigInteger, DishJpaRepository> implements DishRepository
{
    public DishJpaRepositoryAdapter(DishJpaRepository repository, ObjectMapper mapper) {
        super(repository, mapper, dish -> mapper.map(dish, Dish.class));
    }

    @Override
    public Mono<Dish> createDish(Dish dish) {
        return saveReactive(dish, Map.of());
    }

    @Override
    public Mono<Dish> updateDish(Dish dish) {
        return saveReactive(dish, Map.of());
    }

    @Override
    public Mono<Void> deleteDish(BigInteger id) {
        return Mono.fromRunnable(() -> repository.deleteById(id))
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }

    @Override
    public Mono<Dish> getDishById(BigInteger id) {
        return optional(() -> repository.findDishById(id));
    }

    @Override
    public Flux<Dish> findAllByIds(Collection<BigInteger> ids) {
        return Mono.fromCallable(() -> repository.findAllById(ids))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(Flux::fromIterable)
                .map(this::toEntity);
    }

    @Override
    public Mono<PageResult<Dish>> findAllByRestaurantIdAndActive(BigInteger restaurantId, int page, int size) {
        return Mono.fromCallable(() -> repository.findAllByRestaurantIdAndActiveTrue(
                restaurantId, PageRequest.of(page, size, Sort.by("name"))))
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
