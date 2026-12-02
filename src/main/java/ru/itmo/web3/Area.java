package ru.itmo.web3;

public final class Area {

    public static boolean isHit(double x, double y, double r) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(r) || r <= 0) {
            return false;
        }

        double u = Math.abs(x / r);
        double v = y / r;
        return u <= 1 && v >= lowerBoundary(u) && v <= upperBoundary(u);
    }

    static double upperBoundary(double u) {
        if (u <= 0.0625) {
            return 0.375;
        }
        if (u <= 0.1) {
            return 0.375 + 0.125 * ((u - 0.0625) / (0.1 - 0.0625));
        }
        if (u <= 0.1375) {
            return 0.5 - 0.3 * ((u - 0.1) / (0.1375 - 0.1));
        }
        if (u <= 0.2) {
            return 0.125 + 0.075 * square((0.2 - u) / 0.0625);
        }
        if (u < 0.425) {
            double wingTop = ellipseHeight(0.425);
            return wingTop - (wingTop - 0.125) * Math.sqrt(Math.max(0, 1 - square((u - 0.2) / 0.225)));
        }
        return ellipseHeight(u);
    }

    static double lowerBoundary(double u) {
        if (u <= 0.175) {
            return -0.25 - 0.25 * square((u - 0.175) / 0.175);
        }
        if (u <= 0.2875) {
            return -0.25 - 0.1375 * square((u - 0.175) / (0.2875 - 0.175));
        }
        if (u <= 0.425) {
            return -0.2 - 0.1875 * square((u - 0.425) / 0.1375);
        }
        if (u < 0.5625) {
            return -0.2 - (ellipseHeight(0.5625) - 0.2) * square((u - 0.425) / 0.1375);
        }
        return -ellipseHeight(u);
    }

    private static double ellipseHeight(double u) {
        return 0.5 * Math.sqrt(Math.max(0, 1 - square(u)));
    }

    private static double square(double value) {
        return value * value;
    }
}
