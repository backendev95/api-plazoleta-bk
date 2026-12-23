package co.com.bancolombia.usecase.validations;

import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.FieldError;
import co.com.bancolombia.model.exceptions.ValidationException;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;

public class FieldValidator {

    private final List<FieldError> errors = new ArrayList<>();

    public FieldValidator required(String field, Object value) {
        return required(field, value, ExceptionCodeEnum.GENERAL_FIELD_REQUIRED);
    }

    public FieldValidator required(String field, Object value, ExceptionCodeEnum code) {
        boolean missing = value == null || (value instanceof String s && s.isBlank());
        if (!hasError(field) && missing) {
            add(field, code);
        }
        return this;
    }

    public FieldValidator maxLength(String field, String value, int max) {
        return maxLength(field, value, max, ExceptionCodeEnum.GENERAL_FIELD_EXCEEDS_MAX_LENGTH);
    }

    public FieldValidator maxLength(String field, String value, int max, ExceptionCodeEnum code) {
        if (canCheck(field, value) && value.trim().length() > max) {
            add(field, code);
        }
        return this;
    }

    public FieldValidator matches(String field, String value, Pattern pattern, ExceptionCodeEnum code) {
        if (canCheck(field, value) && !pattern.matcher(value.trim()).matches()) {
            add(field, code);
        }
        return this;
    }

    public FieldValidator positive(String field, Number value) {
        if (value != null && !hasError(field) && value.doubleValue() <= 0) {
            add(field, ExceptionCodeEnum.GENERAL_VALUE_MUST_BE_GREATER_THAN_ZERO);
        }
        return this;
    }

    public FieldValidator isTrue(String field, BooleanSupplier condition, ExceptionCodeEnum code) {
        if (!hasError(field) && !condition.getAsBoolean()) {
            add(field, code);
        }
        return this;
    }

    public Mono<Void> validate() {
        return errors.isEmpty()
                ? Mono.empty()
                : Mono.error(new ValidationException(List.copyOf(errors)));
    }

    private boolean canCheck(String field, String value) {
        return value != null && !value.isBlank() && !hasError(field);
    }

    private boolean hasError(String field) {
        return errors.stream().anyMatch(error -> error.field().equals(field));
    }

    private void add(String field, ExceptionCodeEnum code) {
        errors.add(new FieldError(field, code));
    }
}
