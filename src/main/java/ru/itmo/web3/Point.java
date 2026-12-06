package ru.itmo.web3;

import jakarta.validation.constraints.*;

public record Point(
    @DecimalMin("-2") @DecimalMax("2") double x,
    @DecimalMin(value = "-3")
    @DecimalMax(value = "3") double y,
    @DecimalMin(value = "2")
    @DecimalMax(value = "5") double r
) implements java.io.Serializable {
    @AssertTrue(message = "Выберите X от −2 до 2 с шагом 0.5")
    public boolean isAllowedX() { return x * 2 == Math.rint(x * 2); }
}
