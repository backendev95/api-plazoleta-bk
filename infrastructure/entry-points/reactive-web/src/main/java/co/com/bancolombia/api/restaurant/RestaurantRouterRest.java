package co.com.bancolombia.api.restaurant;

import co.com.bancolombia.api.config.ApiPaths;
import co.com.bancolombia.api.dish.DishHandler;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class RestaurantRouterRest {

    @Bean
    @RouterOperations({
            @RouterOperation(path = ApiPaths.BASE_URL + ApiPaths.RESTAURANT, method = RequestMethod.POST,
                    beanClass = RestaurantHandler.class, beanMethod = "createRestaurant"),
            @RouterOperation(path = ApiPaths.BASE_URL + ApiPaths.RESTAURANT, method = RequestMethod.GET,
                    beanClass = RestaurantHandler.class, beanMethod = "getAllRestaurants"),
            @RouterOperation(path = ApiPaths.BASE_URL + ApiPaths.RESTAURANT + ApiPaths.ID + ApiPaths.OWNERSHIP,
                    method = RequestMethod.GET,
                    beanClass = RestaurantHandler.class, beanMethod = "validateIsOwnership")
    })
    public RouterFunction<ServerResponse> restaurantRouterFunction(RestaurantHandler restaurantHandler) {
        return route()
                .path(ApiPaths.BASE_URL, restaurant -> restaurant
                        .POST(ApiPaths.RESTAURANT, restaurantHandler::createRestaurant)
                        .GET(ApiPaths.RESTAURANT, restaurantHandler::getAllRestaurants)
                        .GET(ApiPaths.RESTAURANT + ApiPaths.ID + ApiPaths.OWNERSHIP,
                                restaurantHandler::validateIsOwnership)
                )
                .build();
    }
}
