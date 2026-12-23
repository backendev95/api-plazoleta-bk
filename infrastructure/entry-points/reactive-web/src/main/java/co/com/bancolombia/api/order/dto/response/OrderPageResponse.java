package co.com.bancolombia.api.order.dto.response;

import java.util.List;

public record OrderPageResponse(
    List<OrderResponse> content,
    int page,
    int size,
    long totalElements,
    int totalPages,
    boolean last
) {

}
