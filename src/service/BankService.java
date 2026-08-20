package service;

import database.DatabaseConnection;
import model.Transaction;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** Contains the application's banking rules and SQL operations. */
public class BankService {

    public int createCustomer(String name, String email) throws SQLException {
        if (name == null || name.isBlank() || email == null || email.isBlank()) {
            throw new IllegalArgumentException("Name and email are required.");
        }

        String sql = "INSERT INTO customer(name, email) VALUES (?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name.trim());
            statement.setString(2, email.trim());
            statement.executeUpdate();
            return generatedId(statement, "customer");
        }
    }

    public int createAccount(int customerId) throws SQLException {
        if (customerId <= 0) {
            throw new IllegalArgumentException("Customer ID must be positive.");
        }

        String sql = "INSERT INTO account(customer_id, balance) VALUES (?, 0.00)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, customerId);
            statement.executeUpdate();
            return generatedId(statement, "account");
        }
    }

    public void deposit(int accountId, BigDecimal amount) throws SQLException {
        amount = validAmount(amount);
        String updateSql = "UPDATE account SET balance = balance + ? WHERE account_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (updateBalance(connection, updateSql, accountId, amount) == 0) {
                    throw new IllegalArgumentException("Account not found.");
                }
                insertTransaction(connection, accountId, "DEPOSIT", amount, null);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public void withdraw(int accountId, BigDecimal amount) throws SQLException {
        amount = validAmount(amount);

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                BigDecimal balance = findBalance(connection, accountId, true);
                if (balance.compareTo(amount) < 0) {
                    throw new IllegalArgumentException("Insufficient balance.");
                }

                updateBalance(connection,
                        "UPDATE account SET balance = balance - ? WHERE account_id = ?",
                        accountId, amount);
                insertTransaction(connection, accountId, "WITHDRAW", amount, null);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public void transfer(int senderId, int receiverId, BigDecimal amount) throws SQLException {
        amount = validAmount(amount);
        if (senderId == receiverId) {
            throw new IllegalArgumentException("Sender and receiver cannot be the same.");
        }

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                // Always lock lower ID first so two opposite transfers cannot deadlock easily.
                int firstId = Math.min(senderId, receiverId);
                int secondId = Math.max(senderId, receiverId);
                BigDecimal firstBalance = findBalance(connection, firstId, true);
                BigDecimal secondBalance = findBalance(connection, secondId, true);
                BigDecimal senderBalance = senderId == firstId ? firstBalance : secondBalance;

                if (senderBalance.compareTo(amount) < 0) {
                    throw new IllegalArgumentException("Insufficient balance.");
                }

                updateBalance(connection,
                        "UPDATE account SET balance = balance - ? WHERE account_id = ?",
                        senderId, amount);
                updateBalance(connection,
                        "UPDATE account SET balance = balance + ? WHERE account_id = ?",
                        receiverId, amount);
                insertTransaction(connection, senderId, "TRANSFER_SENT", amount, receiverId);
                insertTransaction(connection, receiverId, "TRANSFER_RECEIVED", amount, senderId);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            }
        }
    }

    public BigDecimal getBalance(int accountId) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            return findBalance(connection, accountId, false);
        }
    }

    public List<Transaction> getTransactionHistory(int accountId) throws SQLException {
        // Check first so an invalid account is different from an account with no history.
        getBalance(accountId);

        String sql = """
                SELECT transaction_id, account_id, type, amount, related_account, transaction_date
                FROM transactions
                WHERE account_id = ?
                ORDER BY transaction_date DESC, transaction_id DESC
                """;
        List<Transaction> history = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, accountId);
            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    int relatedAccount = results.getInt("related_account");
                    Integer related = results.wasNull() ? null : relatedAccount;
                    Timestamp timestamp = results.getTimestamp("transaction_date");
                    history.add(new Transaction(
                            results.getInt("transaction_id"),
                            results.getInt("account_id"),
                            results.getString("type"),
                            results.getBigDecimal("amount"),
                            related,
                            timestamp.toLocalDateTime()));
                }
            }
        }
        return history;
    }

    private BigDecimal findBalance(Connection connection, int accountId, boolean lock) throws SQLException {
        String sql = "SELECT balance FROM account WHERE account_id = ?" + (lock ? " FOR UPDATE" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, accountId);
            try (ResultSet results = statement.executeQuery()) {
                if (!results.next()) {
                    throw new IllegalArgumentException("Account " + accountId + " not found.");
                }
                return results.getBigDecimal("balance");
            }
        }
    }

    private int updateBalance(Connection connection, String sql, int accountId, BigDecimal amount)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, amount);
            statement.setInt(2, accountId);
            return statement.executeUpdate();
        }
    }

    private void insertTransaction(Connection connection, int accountId, String type,
                                   BigDecimal amount, Integer relatedAccount) throws SQLException {
        String sql = "INSERT INTO transactions(account_id, type, amount, related_account) VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, accountId);
            statement.setString(2, type);
            statement.setBigDecimal(3, amount);
            if (relatedAccount == null) {
                statement.setNull(4, java.sql.Types.INTEGER);
            } else {
                statement.setInt(4, relatedAccount);
            }
            statement.executeUpdate();
        }
    }

    private BigDecimal validAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Amount can have at most two decimal places.");
        }
    }

    private int generatedId(PreparedStatement statement, String itemName) throws SQLException {
        try (ResultSet keys = statement.getGeneratedKeys()) {
            if (keys.next()) {
                return keys.getInt(1);
            }
        }
        throw new SQLException("The database did not return the new " + itemName + " ID.");
    }
}
