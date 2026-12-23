package co.com.bancolombia.jpa.repository;

import co.com.bancolombia.jpa.entity.OrderEntity;
import co.com.bancolombia.model.enums.OrderStatusEnum;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.QueryByExampleExecutor;

import java.math.BigInteger;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderJpaRepository extends CrudRepository<OrderEntity, BigInteger>, QueryByExampleExecutor<OrderEntity> {
    Boolean existsByClientIdAndStatusIn(BigInteger clientId, Collection<OrderStatusEnum> statuses);
    Page<OrderEntity> getAllByRestaurantIdAndStatus(BigInteger clientId, OrderStatusEnum status, Pageable pageable);

    @EntityGraph(attributePaths = "dishes")
    List<OrderEntity> findAllByIdIn(Collection<BigInteger> ids);

    @Override
    @EntityGraph(attributePaths = "dishes")
    Optional<OrderEntity> findById(BigInteger id);
}
