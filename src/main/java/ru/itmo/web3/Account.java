package ru.itmo.web3;

import jakarta.persistence.*;

@Entity
@Table(name = "accounts")
public class Account {
    @Id String login;
    String digest;
    boolean admin;
}
