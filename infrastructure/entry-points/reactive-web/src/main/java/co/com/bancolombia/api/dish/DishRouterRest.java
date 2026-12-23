package co.com.bancolombia.api.dish;

import co.com.bancolombia.api.config.ApiPaths;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class DishRouterRest {

    @Bean
    @RouterOperations({
            @RouterOperation(path = ApiPaths.BASE_URL + ApiPaths.DISHES, method = RequestMethod.POST,
                    beanClass = DishHandler.class, beanMethod = "createDish"),
            @RouterOperation(path = ApiPaths.BASE_URL + ApiPaths.DISHES, method = RequestMethod.GET,
                    beanClass = DishHandler.class, beanMethod = "getDishesByRestaurantId"),
            @RouterOperation(path = ApiPaths.BASE_URL + ApiPaths.DISHES + ApiPaths.ID, method = RequestMethod.DELETE,
                    beanClass = DishHandler.class, beanMethod = "deleteDish"),
            @RouterOperation(path = ApiPaths.BASE_URL + ApiPaths.DISHES + ApiPaths.ID, method = RequestMethod.PATCH,
                    beanClass = DishHandler.class, beanMethod = "changeStatus"),
            @RouterOperation(path = ApiPaths.BASE_URL + ApiPaths.DISHES + ApiPaths.ID_UPDATE, method = RequestMethod.PATCH,
                    beanClass = DishHandler.class, beanMethod = "updateDish")
    })
    public RouterFunction<ServerResponse> dishRouterFunction(DishHandler dishHandler) {
        return route()
                .path(ApiPaths.BASE_URL , dishes -> dishes
                        .POST(ApiPaths.DISHES, dishHandler::createDish)
                        .DELETE(ApiPaths.DISHES + ApiPaths.ID, dishHandler::deleteDish)
                        .PATCH(ApiPaths.DISHES + ApiPaths.ID, dishHandler::changeStatus)
                        .PATCH(ApiPaths.DISHES + ApiPaths.ID_UPDATE, dishHandler::updateDish)
                        .GET(ApiPaths.DISHES, dishHandler::getDishesByRestaurantId)
                )
                .build();
    }

}
