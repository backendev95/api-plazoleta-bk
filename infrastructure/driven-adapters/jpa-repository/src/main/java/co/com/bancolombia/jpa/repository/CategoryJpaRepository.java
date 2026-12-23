package co.com.bancolombia.jpa.repository;

import co.com.bancolombia.jpa.entity.CategoryEntity;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.QueryByExampleExecutor;

import java.math.BigInteger;

public interface CategoryJpaRepository extends CrudRepository<CategoryEntity, BigInteger>, QueryByExampleExecutor<CategoryEntity> {
}
