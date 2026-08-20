import model.Transaction;
import service.BankService;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;

/** A small framework-free test. Run it only against the bank_test database. */
public class BankServiceIntegrationTest {
    public static void main(String[] args) throws Exception {
        String url = System.getenv("BANK_DB_URL");
        if (url == null || !url.contains("bank_test")) {
            throw new IllegalStateException("BANK_DB_URL must point to a bank_test database.");
        }

        clearTestData(url);
        BankService bank = new BankService();
        int customer1 = bank.createCustomer("Asha", "asha@example.com");
        int customer2 = bank.createCustomer("Ravi", "ravi@example.com");
        int account1 = bank.createAccount(customer1);
        int account2 = bank.createAccount(customer2);

        bank.deposit(account1, new BigDecimal("1000.00"));
        bank.withdraw(account1, new BigDecimal("250.00"));
        assertMoney("750.00", bank.getBalance(account1), "deposit and withdrawal");

        bank.transfer(account1, account2, new BigDecimal("500.00"));
        assertMoney("250.00", bank.getBalance(account1), "sender balance");
        assertMoney("500.00", bank.getBalance(account2), "receiver balance");

        expectFailure(() -> bank.withdraw(account1, new BigDecimal("999.00")), "Insufficient balance");
        assertMoney("250.00", bank.getBalance(account1), "failed withdrawal leaves balance unchanged");

        expectFailure(() -> bank.transfer(account1, 999999, new BigDecimal("100.00")), "not found");
        assertMoney("250.00", bank.getBalance(account1), "failed transfer is rolled back");

        expectFailure(() -> bank.deposit(account1, new BigDecimal("-1.00")), "greater than zero");
        expectFailure(() -> bank.transfer(account1, account1, BigDecimal.ONE), "cannot be the same");

        List<Transaction> senderHistory = bank.getTransactionHistory(account1);
        List<Transaction> receiverHistory = bank.getTransactionHistory(account2);
        assertEquals(3, senderHistory.size(), "sender history size");
        assertEquals(1, receiverHistory.size(), "receiver history size");
        assertEquals("TRANSFER_RECEIVED", receiverHistory.get(0).getType(), "receiver history type");

        System.out.println("All BankService integration tests passed.");
    }

    private static void clearTestData(String url) throws Exception {
        String user = System.getenv("BANK_DB_USER");
        String password = System.getenv("BANK_DB_PASSWORD");
        try (Connection connection = DriverManager.getConnection(url, user, password);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("DELETE FROM transactions");
            statement.executeUpdate("DELETE FROM account");
            statement.executeUpdate("DELETE FROM customer");
        }
    }

    private static void assertMoney(String expected, BigDecimal actual, String message) {
        if (new BigDecimal(expected).compareTo(actual) != 0) {
            throw new AssertionError(message + ": expected " + expected + ", got " + actual);
        }
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + ": expected " + expected + ", got " + actual);
        }
    }

    private static void expectFailure(ThrowingAction action, String expectedMessage) throws Exception {
        try {
            action.run();
            throw new AssertionError("Expected failure containing: " + expectedMessage);
        } catch (IllegalArgumentException exception) {
            if (!exception.getMessage().contains(expectedMessage)) {
                throw new AssertionError("Unexpected error: " + exception.getMessage());
            }
        }
    }

    private interface ThrowingAction {
        void run() throws Exception;
    }
}
