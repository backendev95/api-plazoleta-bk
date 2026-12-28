package co.com.bancolombia.api.order;

import co.com.bancolombia.api.config.ApiPaths;
import co.com.bancolombia.api.restaurant.RestaurantHandler;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class OrderRouterRest {

    @Bean
    @RouterOperations({
            @RouterOperation(path = ApiPaths.BASE_URL + ApiPaths.ORDER, method = RequestMethod.POST,
                    beanClass = OrderHandler.class, beanMethod = "createOrder")
    })
    public RouterFunction<ServerResponse> orderRouterFunction(OrderHandler orderHandler) {
        return route()
                .path(ApiPaths.BASE_URL, order -> order
                        .POST(ApiPaths.ORDER, orderHandler::createOrder)
                        .GET(ApiPaths.ORDER, orderHandler::getAllByRestaurantIdAndStatusIn)
                        .GET(ApiPaths.ORDER + ApiPaths.ID, orderHandler::getOrderTrace)
                        .PATCH(ApiPaths.ORDER + ApiPaths.ID, orderHandler::assignOrderToEmployee)
                        .PATCH(ApiPaths.ORDER + ApiPaths.CANCEL, orderHandler::cancelOrder)
                        .PATCH(ApiPaths.ORDER + ApiPaths.READY, orderHandler::setOrderReady)
                        .PATCH(ApiPaths.ORDER + ApiPaths.DELIVER, orderHandler::deliverOrder)
                )
                .build();
    }
}
