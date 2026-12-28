package co.com.bancolombia.usecase.order;

import java.security.SecureRandom;

public final class PinGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    private PinGenerator() {
    }

    public static String generate() {
        String pinNumber = String.format("%06d", RANDOM.nextInt(1_000_000));
        System.out.println("::::::::::::::::::: pinNumber ::::::::::::::::::: " + pinNumber);
        return pinNumber;
    }
}