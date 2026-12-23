package co.com.bancolombia.api.dish.dto.response;

import java.util.List;

public record DishPageResponse(
    List<DishResponse> content,
    int page,
    int size,
    long totalElements,
    int totalPages,
    boolean last
) {

}
