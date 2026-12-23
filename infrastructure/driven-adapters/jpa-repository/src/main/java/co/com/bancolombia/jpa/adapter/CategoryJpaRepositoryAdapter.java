package co.com.bancolombia.jpa.adapter;

import co.com.bancolombia.jpa.entity.CategoryEntity;
import co.com.bancolombia.jpa.helper.AdapterOperations;
import co.com.bancolombia.jpa.repository.CategoryJpaRepository;
import co.com.bancolombia.model.category.Category;
import co.com.bancolombia.model.category.gateway.CategoryRepository;
import org.reactivecommons.utils.ObjectMapper;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.math.BigInteger;
import java.util.Map;

@Repository
public class CategoryJpaRepositoryAdapter extends AdapterOperations<Category, CategoryEntity, BigInteger, CategoryJpaRepository> implements CategoryRepository
{
    public CategoryJpaRepositoryAdapter(CategoryJpaRepository repository, ObjectMapper mapper) {
        super(repository, mapper, dish -> mapper.map(dish, Category.class));
    }

    @Override
    public Mono<Category> createCategory(Category category) {
        return saveReactive(category, Map.of());
    }

    @Override
    public Mono<Category> getCategoryById(BigInteger id) {
        return optional(() -> repository.findById(id));
    }
}
