package co.com.bancolombia.usecase.order;

import org.junit.jupiter.api.RepeatedTest;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class PinGeneratorTest {

    @RepeatedTest(100)
    void generatesExactlySixDigits() {
        String pin = PinGenerator.generate();

        assertTrue(pin.matches("\\d{6}"), "Invalid PIN: " + pin);
    }
}
