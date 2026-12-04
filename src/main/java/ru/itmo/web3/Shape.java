package ru.itmo.web3;

import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "shapes")
public class Shape implements Serializable {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    double dx, dy, degrees;

    public Long getId() { return id; }
    public double getDx() { return dx; }
    public double getDy() { return dy; }
    public double getDegrees() { return degrees; }

    Transform transform() { return new Transform(dx, dy, degrees); }
}
