package co.com.bancolombia.api.utils;

import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import reactor.core.publisher.Mono;

import java.math.BigInteger;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class Util {

    public Mono<BigInteger> parseId(ServerRequest request, String nameField) {
        return Mono.fromSupplier(() -> {
                    BigInteger id = new BigInteger(request.pathVariable(nameField));
                    if (id.signum() <= 0 || id.bitLength() > 63) {
                        throw new IllegalArgumentException();
                    }
                    return id;
                })
                .onErrorMap(IllegalArgumentException.class,
                        e -> new BusinessException(ExceptionCodeEnum.GENERAL_INVALID_FIELD_VALUE, nameField));
    }

    public Mono<BigInteger> parseQueryParamInt(ServerRequest request, String nameField) {
        return Mono.fromSupplier(() -> {
                    String raw = request.queryParam(nameField)
                            .orElseThrow(() -> new BusinessException(ExceptionCodeEnum.GENERAL_REQUIRED_PARAMETER, nameField));
                    BigInteger value = new BigInteger(raw);
                    if (value.signum() <= 0 || value.bitLength() > 63) {
                        throw new IllegalArgumentException();
                    }
                    return value;
                })
                .onErrorMap(IllegalArgumentException.class,
                        e -> new BusinessException(ExceptionCodeEnum.GENERAL_INVALID_FIELD_VALUE, nameField));
    }

    public Mono<String> parseQueryParamString(ServerRequest request, String nameField) {
        return Mono.fromSupplier(() -> request.queryParam(nameField)
                .map(String::strip)
                .filter(value -> !value.isEmpty())
                .orElseThrow(() -> new BusinessException(
                        ExceptionCodeEnum.GENERAL_REQUIRED_PARAMETER, nameField)));
    }

    public Mono<String> parseQueryParamString(ServerRequest request, String nameField, Pattern pattern) {
        return parseQueryParamString(request, nameField)
                .filter(value -> pattern.matcher(value).matches())
                .switchIfEmpty(Mono.error(() -> new BusinessException(
                        ExceptionCodeEnum.GENERAL_INVALID_FIELD_VALUE, nameField)));
    }

    public <E extends Enum<E>> Mono<E> parseQueryParamEnum(ServerRequest request, String nameField, Class<E> enumType) {
        return Mono.fromSupplier(() -> {
            String value = request.queryParam(nameField)
                    .map(String::trim)
                    .orElseThrow(() -> new BusinessException(ExceptionCodeEnum.GENERAL_REQUIRED_PARAMETER, nameField));

            if (value.isBlank()) {
                throw new BusinessException(ExceptionCodeEnum.GENERAL_INVALID_FIELD_VALUE, nameField);
            }

            try {
                return Enum.valueOf(enumType, value.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BusinessException(ExceptionCodeEnum.GENERAL_INVALID_FIELD_VALUE, nameField);
            }
        });
    }

    public Mono<Integer> intParam(ServerRequest request, String nameField, int defaultValue, int min, int max) {
        return Mono.fromSupplier(() -> {
                    int value = request.queryParam(nameField).map(Integer::parseInt).orElse(defaultValue);
                    if (value < min || value > max) {
                        throw new IllegalArgumentException();
                    }
                    return value;
                })
                .onErrorMap(IllegalArgumentException.class,
                    e -> new BusinessException(ExceptionCodeEnum.GENERAL_PARAMETER_OUT_OF_RANGE, nameField));
    }

}
