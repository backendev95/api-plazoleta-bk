package co.com.bancolombia.usecase.validations;

import co.com.bancolombia.model.enums.ExceptionCodeEnum;
import co.com.bancolombia.model.exceptions.FieldError;
import co.com.bancolombia.model.exceptions.ValidationException;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

public class FieldValidatorTest {

    private static final Pattern DIGITS = Pattern.compile("^\\d+$");
    private static final ExceptionCodeEnum CUSTOM = ExceptionCodeEnum.USER_NOT_FOUND;

    @Test
    void validateCompletesWithoutErrors() {
        StepVerifier.create(new FieldValidator().validate())
                .verifyComplete();
    }

    @Test
    void requiredRejectsNullAndBlank() {
        List<FieldError> errors = errorsOf(new FieldValidator()
                .required("nullField", null)
                .required("blankField", "   ")
                .required("textField", "ok")
                .required("numberField", 5));

        assertEquals(List.of(
                new FieldError("nullField", ExceptionCodeEnum.GENERAL_FIELD_REQUIRED),
                new FieldError("blankField", ExceptionCodeEnum.GENERAL_FIELD_REQUIRED)), errors);
    }

    @Test
    void requiredUsesCustomCode() {
        List<FieldError> errors = errorsOf(new FieldValidator()
                .required("field", null, CUSTOM));

        assertEquals(List.of(new FieldError("field", CUSTOM)), errors);
    }

    @Test
    void maxLengthRejectsOnlyLongValues() {
        List<FieldError> errors = errorsOf(new FieldValidator()
                .maxLength("nullField", null, 3)
                .maxLength("blankField", "     ", 3)
                .maxLength("trimmedField", " abc ", 3)
                .maxLength("longField", "abcd", 3));

        assertEquals(List.of(new FieldError("longField",
                ExceptionCodeEnum.GENERAL_FIELD_EXCEEDS_MAX_LENGTH)), errors);
    }

    @Test
    void matchesRejectsOnlyInvalidValues() {
        List<FieldError> errors = errorsOf(new FieldValidator()
                .matches("nullField", null, DIGITS, CUSTOM)
                .matches("blankField", " ", DIGITS, CUSTOM)
                .matches("trimmedField", " 123 ", DIGITS, CUSTOM)
                .matches("badField", "12a", DIGITS, CUSTOM));

        assertEquals(List.of(new FieldError("badField", CUSTOM)), errors);
    }

    @Test
    void positiveRejectsZeroAndNegativeNumbers() {
        List<FieldError> errors = errorsOf(new FieldValidator()
                .positive("nullField", null)
                .positive("positiveField", 1)
                .positive("zeroField", 0)
                .positive("negativeField", -1));

        assertEquals(List.of(
                        new FieldError("zeroField", ExceptionCodeEnum.GENERAL_VALUE_MUST_BE_GREATER_THAN_ZERO),
                        new FieldError("negativeField", ExceptionCodeEnum.GENERAL_VALUE_MUST_BE_GREATER_THAN_ZERO)),
                errors);
    }

    @Test
    void isTrueRejectsFalseConditions() {
        List<FieldError> errors = errorsOf(new FieldValidator()
                .isTrue("okField", () -> true, CUSTOM)
                .isTrue("badField", () -> false, CUSTOM));

        assertEquals(List.of(new FieldError("badField", CUSTOM)), errors);
    }

    @Test
    void onlyTheFirstErrorOfAFieldIsKept() {
        List<FieldError> errors = errorsOf(new FieldValidator()
                .required("field", "")
                .required("field", null, CUSTOM)
                .maxLength("field", "abcd", 3)
                .matches("field", "abc", DIGITS, CUSTOM)
                .positive("field", -1)
                .isTrue("field", () -> fail("Condition must not be evaluated"), CUSTOM));

        assertEquals(List.of(
                new FieldError("field", ExceptionCodeEnum.GENERAL_FIELD_REQUIRED)), errors);
    }

    private List<FieldError> errorsOf(FieldValidator validator) {
        return assertThrows(ValidationException.class, () -> validator.validate().block())
                .getErrors();
    }
}
