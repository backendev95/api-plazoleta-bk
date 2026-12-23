package co.com.bancolombia.api.error;

import co.com.bancolombia.api.validations.FieldErrorDetail;
import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import co.com.bancolombia.model.exceptions.ValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebInputException;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Slf4j
@Component
@Order(-2)
@RequiredArgsConstructor
public class GlobalErrorHandler implements WebExceptionHandler {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {

        if (exchange.getResponse().isCommitted()) {
            return Mono.error(ex);
        }

        if (ex instanceof ValidationException validationException) {
            List<FieldErrorDetail> errors = validationException.getErrors().stream()
                    .map(error -> new FieldErrorDetail(error.field(), error.message()))
                    .toList();
            return write(exchange, HttpStatus.BAD_REQUEST, ErrorResponse.ofValidation(errors));
        }

        if (ex instanceof BusinessException businessException) {
            return write(exchange,
                    ErrorMapper.toHttpStatus(businessException.getCode()),
                    ErrorResponse.of(businessException));
        }

        if (ex instanceof ServerWebInputException) {
            log.debug("Petición inválida en {}: {}", exchange.getRequest().getPath(), ex.getMessage());
            return write(exchange, HttpStatus.BAD_REQUEST, ErrorResponse.of(ExceptionCodeEnum.GENERAL_FIELD_REQUIRED));
        }

        if (ex instanceof ResponseStatusException responseStatusException) {
            HttpStatusCode status = responseStatusException.getStatusCode();
            return write(exchange, status,
                    ErrorResponse.of(ExceptionCodeEnum.GENERAL_FIELD_REQUIRED.getCode(), messageFor(status)));
        }

        log.error("Error no controlado en {}", exchange.getRequest().getPath(), ex);
        return write(exchange, HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorResponse.of(ExceptionCodeEnum.GENERAL_UNEXPECTED_ERROR));
    }

    private String messageFor(HttpStatusCode status) {
        return switch (status.value()) {
            case 404 -> "La ruta solicitada no existe.";
            case 405 -> "Método HTTP no permitido para esta ruta.";
            case 415 -> "Tipo de contenido no soportado. Use application/json.";
            default -> ExceptionCodeEnum.GENERAL_FIELD_REQUIRED.getDescription();
        };
    }

    private Mono<Void> write(ServerWebExchange exchange, HttpStatusCode status, ErrorResponse body) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return Mono.fromCallable(() -> objectMapper.writeValueAsBytes(body))
                .map(bytes -> response.bufferFactory().wrap(bytes))
                .flatMap(buffer -> response.writeWith(Mono.just(buffer)));
    }
}