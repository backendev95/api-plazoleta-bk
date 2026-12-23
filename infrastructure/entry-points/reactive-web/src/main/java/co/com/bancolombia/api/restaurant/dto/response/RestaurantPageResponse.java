package co.com.bancolombia.api.restaurant.dto.response;

import java.util.List;

public record RestaurantPageResponse(
    List<RestaurantResponse> content,
    int page,
    int size,
    long totalElements,
    int totalPages,
    boolean last
) {

}
