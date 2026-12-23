package co.com.bancolombia.model.exceptions;

import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import lombok.Getter;
import reactor.core.publisher.Mono;

@Getter
public class BusinessException extends RuntimeException {

    private final ExceptionCodeEnum  code;
    private final String field;

    public BusinessException(ExceptionCodeEnum code, String field) {
        super(field == null ? code.getDescription() : code.formatMessage(field));
        this.code = code;
        this.field = field;
    }

    public BusinessException(ExceptionCodeEnum code) {
        this(code, null);
    }

    public static <T> Mono<T> error(ExceptionCodeEnum code) {
        return Mono.error(() -> new BusinessException(code));
    }

    public static <T> Mono<T> error(ExceptionCodeEnum code, String field) {
        return Mono.error(() -> new BusinessException(code, field));
    }
}
