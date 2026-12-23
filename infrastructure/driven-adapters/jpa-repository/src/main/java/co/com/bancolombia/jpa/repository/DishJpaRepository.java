package co.com.bancolombia.jpa.repository;

import co.com.bancolombia.jpa.entity.DishEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.QueryByExampleExecutor;

import java.math.BigInteger;
import java.util.Optional;

public interface DishJpaRepository extends CrudRepository<DishEntity, BigInteger>, QueryByExampleExecutor<DishEntity> {
    Optional<DishEntity> findDishById(BigInteger id);
    Page<DishEntity> findAllByRestaurantIdAndActiveTrue(BigInteger restaurantId, Pageable pageable);
}
