package com.dukaanx.common.util;

import java.security.SecureRandom;

public final class OtpGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    private OtpGenerator() {}

    public static String generate(int length) {
        int min = (int) Math.pow(10, length - 1);
        int max = (int) Math.pow(10, length) - 1;
        return String.valueOf(min + RANDOM.nextInt(max - min + 1));
    }

    public static String generate() {
        return generate(6);
    }
}
