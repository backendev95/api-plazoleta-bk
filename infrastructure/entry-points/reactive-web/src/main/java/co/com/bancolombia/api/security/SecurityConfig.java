package co.com.bancolombia.api.security;

import co.com.bancolombia.api.config.ApiPaths;
import co.com.bancolombia.model.role.RoleName;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.AuthenticationWebFilter;
import org.springframework.security.web.server.authentication.ServerAuthenticationEntryPointFailureHandler;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String[] PUBLIC_PATHS = {"/actuator/health/**", "/actuator/prometheus", "/v3/api-docs/**",
            "/swagger-ui.html", "/swagger-ui/**", "/webjars/**"};
    private static final String RESTAURANTS = ApiPaths.BASE_URL + ApiPaths.RESTAURANT;
    private static final String DISHES = ApiPaths.BASE_URL + ApiPaths.DISHES;
    private static final String ORDERS = ApiPaths.BASE_URL + ApiPaths.ORDER;
    private static final String RESTAURANT_OWNERSHIP = ApiPaths.BASE_URL + ApiPaths.RESTAURANT + ApiPaths.ID + ApiPaths.OWNERSHIP;


    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http,
                                                         JwtAuthenticationManager manager,
                                                         JwtAuthenticationConverter converter,
                                                         SecurityErrorHandler error) {

        AuthenticationWebFilter authFilter = new AuthenticationWebFilter(manager);
        authFilter.setServerAuthenticationConverter(converter);
        authFilter.setAuthenticationFailureHandler(
                new ServerAuthenticationEntryPointFailureHandler(error));

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .cors(Customizer.withDefaults())
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(error)
                        .accessDeniedHandler(error))
                .authorizeExchange(auth -> auth
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers(PUBLIC_PATHS).permitAll()
                        // -----------------  RESTAURANTS  ----------------- //
                        .pathMatchers(HttpMethod.POST, RESTAURANTS).hasRole(RoleName.ADMIN)
                        .pathMatchers(HttpMethod.GET, RESTAURANT_OWNERSHIP).hasRole(RoleName.OWNER)
                        .pathMatchers(HttpMethod.GET, RESTAURANTS + "/**").hasRole(RoleName.CLIENT)

                        // -----------------  DISHES  ----------------- //
                        .pathMatchers(HttpMethod.POST, DISHES+ "/**").hasRole(RoleName.OWNER)
                        .pathMatchers(HttpMethod.PATCH, DISHES + "/**").hasRole(RoleName.OWNER)
                        .pathMatchers(HttpMethod.DELETE, DISHES + "/**").hasRole(RoleName.OWNER)
                        .pathMatchers(HttpMethod.GET, DISHES + "/**").hasAnyRole(RoleName.CLIENT, RoleName.OWNER)

                        // -----------------  ORDERS  ----------------- //
                        .pathMatchers(HttpMethod.POST, ORDERS + "/**").hasRole(RoleName.CLIENT)
                        .pathMatchers(HttpMethod.PATCH, ORDERS + ApiPaths.CANCEL).hasRole(RoleName.CLIENT)
                        .pathMatchers(HttpMethod.GET, ORDERS + "/**").hasAnyRole(RoleName.EMPLOYEE, RoleName.CLIENT)
                        .pathMatchers(HttpMethod.PATCH, ORDERS + "/**").hasRole(RoleName.EMPLOYEE)
                        .anyExchange().authenticated())
                .addFilterAt(authFilter, SecurityWebFiltersOrder.AUTHENTICATION)
                .build();
    }
}
