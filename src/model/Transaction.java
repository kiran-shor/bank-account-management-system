package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Transaction {
    private final int transactionId;
    private final int accountId;
    private final String type;
    private final BigDecimal amount;
    private final Integer relatedAccount;
    private final LocalDateTime transactionDate;

    public Transaction(int transactionId, int accountId, String type, BigDecimal amount,
                       Integer relatedAccount, LocalDateTime transactionDate) {
        this.transactionId = transactionId;
        this.accountId = accountId;
        this.type = type;
        this.amount = amount;
        this.relatedAccount = relatedAccount;
        this.transactionDate = transactionDate;
    }

    public int getTransactionId() {
        return transactionId;
    }

    public int getAccountId() {
        return accountId;
    }

    public String getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Integer getRelatedAccount() {
        return relatedAccount;
    }

    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }
}
