package ru.itmo.web2;

import java.util.ArrayList;
import java.util.List;

public final class Validator {

    private static final int[] X_VALUES = {-5, -4, -3, -2, -1, 0, 1, 2, 3};
    private static final double Y_MIN = -3;
    private static final double Y_MAX = 5;
    private static final int[] R_VALUES = {1, 2, 3, 4, 5};

    private Validator() {
    }

    public static List<String> check(Request request) {
        List<String> errors = new ArrayList<>();

        if (request.x() == null || !Double.isFinite(request.x())) {
            errors.add("Параметр X отсутствует или не является числом");
        } else if (request.fromCanvas()) {
            if (request.x() < X_VALUES[0] || request.x() > X_VALUES[X_VALUES.length - 1]) {
                errors.add("X должен быть от -5 до 3");
            }
        } else if (notContains(request.x(), X_VALUES)) {
            errors.add("X должен быть целым числом от -5 до 3");
        }

        if (request.y() == null || !Double.isFinite(request.y())) {
            errors.add("Параметр Y отсутствует или не является числом");
        } else if (request.y() <= Y_MIN || request.y() >= Y_MAX) {
            errors.add("Y должен быть больше -3 и меньше 5");
        }

        if (request.r() == null || !Double.isFinite(request.r())) {
            errors.add("Параметр R отсутствует или не является числом");
        } else if (notContains(request.r(), R_VALUES)) {
            errors.add("R должен быть целым числом от 1 до 5");
        }

        return errors;
    }

    private static boolean notContains(double value, int[] allowed) {
        for (int candidate : allowed) {
            if (value == candidate) {
                return false;
            }
        }
        return true;
    }
}
