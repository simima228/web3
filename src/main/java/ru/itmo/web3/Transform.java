package ru.itmo.web3;

public record Transform(double dx, double dy, double degrees) {
    public boolean contains(double x, double y, double radius) {
        double angle = Math.toRadians(degrees % 360);
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double u = (x - dx) * cos + (y - dy) * sin;
        double v = (y - dy) * cos - (x - dx) * sin;
        return Area.isHit(u, v, radius);
    }
}
