package ru.itmo.web3;

import jakarta.persistence.*;

@Entity
@Table(name = "draft")
public class Draft {
    @Id int id;
    @Version long revision;
    double dx, dy, degrees;
}
