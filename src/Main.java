import model.Transaction;
import service.BankService;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final Scanner INPUT = new Scanner(System.in);
    private static final BankService BANK = new BankService();
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    public static void main(String[] args) {
        while (true) {
            printMenu();
            String choice = INPUT.nextLine().trim();

            try {
                switch (choice) {
                    case "1" -> createCustomer();
                    case "2" -> createAccount();
                    case "3" -> deposit();
                    case "4" -> withdraw();
                    case "5" -> transfer();
                    case "6" -> checkBalance();
                    case "7" -> showHistory();
                    case "8" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Please choose a number from 1 to 8.");
                }
            } catch (IllegalArgumentException exception) {
                System.out.println("Could not complete the request: " + exception.getMessage());
            } catch (SQLException exception) {
                System.out.println("Database error: " + friendlyDatabaseMessage(exception));
            }
            System.out.println();
        }
    }

    private static void createCustomer() throws SQLException {
        System.out.print("Name: ");
        String name = INPUT.nextLine();
        System.out.print("Email: ");
        String email = INPUT.nextLine();
        int customerId = BANK.createCustomer(name, email);
        System.out.println("Customer created. Customer ID: " + customerId);
    }

    private static void createAccount() throws SQLException {
        int customerId = readId("Customer ID: ");
        int accountId = BANK.createAccount(customerId);
        System.out.println("Account created. Account ID: " + accountId + ", balance: ₹0.00");
    }

    private static void deposit() throws SQLException {
        int accountId = readId("Account ID: ");
        BigDecimal amount = readAmount("Amount: ₹");
        BANK.deposit(accountId, amount);
        System.out.println(rupees(amount) + " deposited successfully.");
    }

    private static void withdraw() throws SQLException {
        int accountId = readId("Account ID: ");
        BigDecimal amount = readAmount("Amount: ₹");
        BANK.withdraw(accountId, amount);
        System.out.println(rupees(amount) + " withdrawn successfully.");
    }

    private static void transfer() throws SQLException {
        int senderId = readId("Sender account ID: ");
        int receiverId = readId("Receiver account ID: ");
        BigDecimal amount = readAmount("Amount: ₹");
        BANK.transfer(senderId, receiverId, amount);
        System.out.println(rupees(amount) + " transferred successfully.");
    }

    private static void checkBalance() throws SQLException {
        int accountId = readId("Account ID: ");
        System.out.println("Balance: " + rupees(BANK.getBalance(accountId)));
    }

    private static void showHistory() throws SQLException {
        int accountId = readId("Account ID: ");
        List<Transaction> history = BANK.getTransactionHistory(accountId);
        if (history.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }

        System.out.printf("%-20s %-14s %-16s %s%n", "TYPE", "AMOUNT", "OTHER ACCOUNT", "DATE");
        for (Transaction transaction : history) {
            String related = transaction.getRelatedAccount() == null
                    ? "-" : transaction.getRelatedAccount().toString();
            System.out.printf("%-20s %-14s %-16s %s%n",
                    transaction.getType(), rupees(transaction.getAmount()), related,
                    transaction.getTransactionDate().format(DATE_FORMAT));
        }
    }

    private static int readId(String prompt) {
        System.out.print(prompt);
        try {
            int id = Integer.parseInt(INPUT.nextLine().trim());
            if (id <= 0) {
                throw new NumberFormatException();
            }
            return id;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("ID must be a positive whole number.");
        }
    }

    private static BigDecimal readAmount(String prompt) {
        System.out.print(prompt);
        try {
            return new BigDecimal(INPUT.nextLine().trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Amount must be a number.");
        }
    }

    private static String rupees(BigDecimal amount) {
        return "₹" + amount.setScale(2);
    }

    private static String friendlyDatabaseMessage(SQLException exception) {
        if (exception.getSQLState() != null && exception.getSQLState().startsWith("23")) {
            return "That email already exists or the referenced customer/account was not found.";
        }
        return exception.getMessage();
    }

    private static void printMenu() {
        System.out.println("================================");
        System.out.println("     BANK MANAGEMENT SYSTEM");
        System.out.println("================================");
        System.out.println("1. Create Customer");
        System.out.println("2. Create Account");
        System.out.println("3. Deposit");
        System.out.println("4. Withdraw");
        System.out.println("5. Transfer Money");
        System.out.println("6. Check Balance");
        System.out.println("7. Transaction History");
        System.out.println("8. Exit");
        System.out.print("Enter your choice: ");
    }
}
