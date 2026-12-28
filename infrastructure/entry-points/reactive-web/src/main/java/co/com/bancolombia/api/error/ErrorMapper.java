package co.com.bancolombia.api.error;

import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

public final class ErrorMapper {
    private ErrorMapper() {}

    public static Mono<ServerResponse> toResponse(BusinessException exception) {
        return ServerResponse.status(toHttpStatus(exception.getCode()))
                .bodyValue(ErrorResponse.of(exception));
    }

    public static HttpStatus toHttpStatus(ExceptionCodeEnum code) {
        return switch (code) {

            case RESTAURANT_NAME_MUST_CONTAIN_LETTERS,
                 NIT_MUST_BE_NUMERIC_AND_MAX_10_DIGITS,
                 RESTAURANT_PHONE_MUST_HAVE_MAX_13_CHARACTERS,
                 USER_MUST_HAVE_OWNER_ROLE,
                 USER_MUST_HAVE_EMPLOYEE_ROLE,
                 USER_MUST_HAVE_CLIENT_ROLE,
                 EMPLOYEE_NOT_ASSIGNED_TO_RESTAURANT,

                 GENERAL_FIELD_REQUIRED,
                 GENERAL_FIELD_EXCEEDS_MAX_LENGTH,
                 GENERAL_VALUE_MUST_BE_GREATER_THAN_ZERO,
                 GENERAL_INVALID_REQUEST,
                 GENERAL_REQUIRED_PARAMETER,
                 GENERAL_INVALID_FIELD_VALUE,
                 GENERAL_PARAMETER_OUT_OF_RANGE,

                 ORDER_MUST_HAVE_AT_LEAST_ONE_DISH,
                 ORDER_DISH_QUANTITY_MUST_BE_GREATER_THAN_ZERO,
                 ORDER_ALREADY_IN_PROGRESS,
                 ORDER_DISHES_MUST_BELONG_TO_SELECTED_RESTAURANT,
                 ORDER_ONE_OR_MORE_DISHES_UNAVAILABLE,
                 ORDER_AND_EMPLOYEE_DIFFERENT_RESTAURANT,
                 ORDER_STATUS_NOT_PENDING,
                 ORDER_STATUS_CANCELLED,
                 ORDER_STATUS_NOT_PREPARING,
                 ORDER_STATUS_NOT_READY,
                 ORDER_INCORRECT_PIN_INSERTED,


                 USER_ID_REQUIRED -> HttpStatus.BAD_REQUEST;

            case AUTH_TOKEN_MISSING_INVALID_OR_EXPIRED ->
                    HttpStatus.UNAUTHORIZED;

            case DISH_USER_NOT_AUTHORIZED_OR_NOT_OWNER,
                 ORDER_NOT_BELONG_TO_CLIENT,
                 ORDER_ALREADY_ASSIGNED_TO_OTHER_EMPLOYEE,
                 AUTH_USER_NOT_AUTHORIZED -> HttpStatus.FORBIDDEN;

            case RESTAURANT_NOT_FOUND,
                 DISH_CATEGORY_NOT_FOUND,
                 DISH_NOT_FOUND,
                 GENERAL_RECORDS_NOT_FOUND,
                 ORDER_ONE_OR_MORE_DISHES_NOT_FOUND,
                 ORDER_NOT_FOUND,
                 USER_NOT_FOUND -> HttpStatus.NOT_FOUND;

            case NIT_ALREADY_REGISTERED,
                 ORDER_ALREADY_ASSIGNED_TO_EMPLOYEE ->
                    HttpStatus.CONFLICT;


            case GENERAL_UNEXPECTED_ERROR ->
                    HttpStatus.INTERNAL_SERVER_ERROR;


            case USER_SERVICE_ERROR,
                 ORDER_TRACE_SERVICE_ERROR ->
                    HttpStatus.SERVICE_UNAVAILABLE;
        };
    }
}
