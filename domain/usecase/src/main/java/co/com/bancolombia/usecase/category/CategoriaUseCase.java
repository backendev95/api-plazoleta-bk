package co.com.bancolombia.usecase.category;

import co.com.bancolombia.model.category.gateway.CategoryRepository;
import co.com.bancolombia.model.dish.gateway.DishRepository;
import lombok.RequiredArgsConstructor;
@RequiredArgsConstructor
public class CategoriaUseCase {

    private final CategoryRepository categoryRepository;
}
