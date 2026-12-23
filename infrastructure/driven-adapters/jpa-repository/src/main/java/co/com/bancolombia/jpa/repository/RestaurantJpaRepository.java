package co.com.bancolombia.jpa.repository;

import co.com.bancolombia.jpa.entity.RestaurantEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.QueryByExampleExecutor;

import java.math.BigInteger;
import java.util.Optional;

public interface RestaurantJpaRepository extends CrudRepository<RestaurantEntity, BigInteger>, QueryByExampleExecutor<RestaurantEntity> {

    Optional<RestaurantEntity> findRestaurantById(BigInteger id);
    Page<RestaurantEntity> findAll(Pageable pageable);
}
