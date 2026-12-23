package co.com.bancolombia.api.validations;

import co.com.bancolombia.model.enums.ExceptionCodeEnum;

import java.util.List;

public class RequestValidationException extends RuntimeException {

    private final List<FieldErrorDetail> errors;

    public RequestValidationException(List<FieldErrorDetail> errors) {
        super(ExceptionCodeEnum.GENERAL_INVALID_REQUEST.getDescription());
        this.errors = errors;
    }
}
