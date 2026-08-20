package model;

import java.math.BigDecimal;

public class Account {
    private final int accountId;
    private final int customerId;
    private final BigDecimal balance;

    public Account(int accountId, int customerId, BigDecimal balance) {
        this.accountId = accountId;
        this.customerId = customerId;
        this.balance = balance;
    }

    public int getAccountId() {
        return accountId;
    }

    public int getCustomerId() {
        return customerId;
    }

    public BigDecimal getBalance() {
        return balance;
    }
}
