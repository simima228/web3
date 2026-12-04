package ru.itmo.web3;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "checks")
public class Attempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String owner;
    long shape;
    double x, y, r;
    boolean hit;
    Instant checked;

    public Long getId() { return id; }
    public long getShape() { return shape; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getR() { return r; }
    public boolean isHit() { return hit; }
    public String getTime() { return checked.toString(); }
}
