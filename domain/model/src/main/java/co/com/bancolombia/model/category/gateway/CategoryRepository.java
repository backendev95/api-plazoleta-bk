package co.com.bancolombia.model.category.gateway;

import co.com.bancolombia.model.category.Category;
import reactor.core.publisher.Mono;

import java.math.BigInteger;

public interface CategoryRepository {

    Mono<Category> createCategory(Category category);
    Mono<Category> getCategoryById(BigInteger id);
}
