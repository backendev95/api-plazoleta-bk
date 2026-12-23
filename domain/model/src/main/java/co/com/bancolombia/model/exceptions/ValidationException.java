package co.com.bancolombia.model.exceptions;

import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import lombok.Getter;

import java.util.List;

@Getter
public class ValidationException extends BusinessException {

    private final List<FieldError> errors;

    public ValidationException(List<FieldError> errors) {
        super(ExceptionCodeEnum.GENERAL_INVALID_REQUEST);
        this.errors = errors;
    }
}
