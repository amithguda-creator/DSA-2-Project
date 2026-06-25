import java.util.*;
import java.sql.*;

// ACCOUNT CLASS
class Account {
    String accountNumber;
    String customerName;
    double balance;
    String pin;

    int failedAttempts;
    boolean fraudDetected;

    public Account(String accountNumber, String customerName,
                   double balance, String pin) {
        this.accountNumber = accountNumber;
        this.customerName = customerName;
        this.balance = balance;
        this.pin = pin;

        this.failedAttempts = 0;
        this.fraudDetected = false;
    }
}

// ACCOUNT REGISTRY
class AccountRegistry {

    private static final String DB_URL = "jdbc:postgresql://localhost:5432/dsa-2project";
    private static final String DB_USER = "postgres";
    private static final String DB_PASSWORD = "Amith123";

    public AccountRegistry() {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("⚠️ Warning: PostgreSQL JDBC Driver not found in classpath.");
        }

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            String createTableSQL = "CREATE TABLE IF NOT EXISTS accounts (" +
                    "account_number VARCHAR(50) PRIMARY KEY, " +
                    "customer_name VARCHAR(100) NOT NULL, " +
                    "balance DOUBLE PRECISION NOT NULL, " +
                    "pin VARCHAR(10) NOT NULL, " +
                    "failed_attempts INT DEFAULT 0, " +
                    "fraud_detected BOOLEAN DEFAULT FALSE" +
                    ")";
            stmt.execute(createTableSQL);
        } catch (SQLException e) {
            System.err.println("❌ Database Initialization Error: " + e.getMessage());
        }
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    public void addAccount(String accNo, String name,
                           double balance, String pin) {

        String checkSQL = "SELECT 1 FROM accounts WHERE account_number = ?";
        String insertSQL = "INSERT INTO accounts (account_number, customer_name, balance, pin, failed_attempts, fraud_detected) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection()) {
            try (PreparedStatement pstmt = conn.prepareStatement(checkSQL)) {
                pstmt.setString(1, accNo);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        System.out.println("❌ Account already exists!");
                        return;
                    }
                }
            }

            try (PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {
                pstmt.setString(1, accNo);
                pstmt.setString(2, name);
                pstmt.setDouble(3, balance);
                pstmt.setString(4, pin);
                pstmt.setInt(5, 0);
                pstmt.setBoolean(6, false);
                pstmt.executeUpdate();
                System.out.println("✅ Account added successfully.");
            }
        } catch (SQLException e) {
            System.err.println("❌ Error adding account: " + e.getMessage());
        }
    }

    public Account searchAccount(String accNo) {
        String selectSQL = "SELECT * FROM accounts WHERE account_number = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(selectSQL)) {
            pstmt.setString(1, accNo);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    Account acc = new Account(
                            rs.getString("account_number"),
                            rs.getString("customer_name"),
                            rs.getDouble("balance"),
                            rs.getString("pin")
                    );
                    acc.failedAttempts = rs.getInt("failed_attempts");
                    acc.fraudDetected = rs.getBoolean("fraud_detected");
                    return acc;
                }
            }
        } catch (SQLException e) {
            System.err.println("❌ Error searching account: " + e.getMessage());
        }
        return null;
    }

    public void displayAccounts() {
        String selectSQL = "SELECT * FROM accounts";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(selectSQL)) {

            boolean hasAccounts = false;
            while (rs.next()) {
                if (!hasAccounts) {
                    System.out.println("\n------ ACCOUNT DETAILS ------");
                    hasAccounts = true;
                }
                System.out.println(
                    "Account No: " + rs.getString("account_number") +
                    " | Name: " + rs.getString("customer_name") +
                    " | Balance: ₹" + rs.getDouble("balance") +
                    " | Fraud Status: " +
                    (rs.getBoolean("fraud_detected") ? "SUSPICIOUS" : "SAFE")
                );
            }

            if (!hasAccounts) {
                System.out.println("No accounts found.");
            }
        } catch (SQLException e) {
            System.err.println("❌ Error displaying accounts: " + e.getMessage());
        }
    }

    // FRAUD DETECTION LOGIN
    public void verifyLogin(String accNo, String enteredPin) {
        Account acc = searchAccount(accNo);

        if (acc == null) {
            System.out.println("❌ Account not found.");
            return;
        }

        if (acc.fraudDetected) {
            System.out.println(
                "⚠️ FRAUD ALERT: Account Locked Due To Multiple Wrong PIN Attempts!"
            );
            return;
        }

        if (acc.pin.equals(enteredPin)) {
            System.out.println("✅ Login Successful");
            acc.failedAttempts = 0;
            updateAttemptsAndFraudStatus(acc.accountNumber, acc.failedAttempts, acc.fraudDetected);
        } else {
            acc.failedAttempts++;
            System.out.println(
                "❌ Wrong PIN! Attempt " + acc.failedAttempts + "/3"
            );

            if (acc.failedAttempts >= 3) {
                acc.fraudDetected = true;
                System.out.println(
                    "⚠️ FRAUD DETECTED! Account Locked."
                );
            }
            updateAttemptsAndFraudStatus(acc.accountNumber, acc.failedAttempts, acc.fraudDetected);
        }
    }

    private void updateAttemptsAndFraudStatus(String accNo, int failedAttempts, boolean fraudDetected) {
        String updateSQL = "UPDATE accounts SET failed_attempts = ?, fraud_detected = ? WHERE account_number = ?";
        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(updateSQL)) {
            pstmt.setInt(1, failedAttempts);
            pstmt.setBoolean(2, fraudDetected);
            pstmt.setString(3, accNo);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("❌ Error updating login verification status: " + e.getMessage());
        }
    }
}

// MAIN CLASS
public class FinPulseEngine {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        AccountRegistry registry = new AccountRegistry();

        // SAMPLE ACCOUNTS
        registry.addAccount(
                "ACC1001",
                "Alice",
                50000,
                "1234"
        );

        registry.addAccount(
                "ACC1002",
                "Bob",
                25000,
                "5678"
        );

        int choice;

        do {

            System.out.println("\n=================================");
            System.out.println("      FINPULSE FRAUD SYSTEM");
            System.out.println("=================================");
            System.out.println("1. Add Account");
            System.out.println("2. Display Accounts");
            System.out.println("3. Search Account");
            System.out.println("4. Login Verification");
            System.out.println("5. Exit");
            System.out.print("Enter Choice: ");

            choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {

                case 1:

                    System.out.print("Enter Account Number: ");
                    String accNo = sc.nextLine();

                    System.out.print("Enter Customer Name: ");
                    String name = sc.nextLine();
                    System.out.print("Enter Initial Balance: ");
                    double balance = sc.nextDouble();
                    sc.nextLine();

                    System.out.print("Set 4-Digit PIN: ");
                    String pin = sc.nextLine();

                    registry.addAccount(
                            accNo,
                            name,
                            balance,
                            pin
                    );

                    break;

                case 2:

                    registry.displayAccounts();

                    break;

                case 3:

                    System.out.print("Enter Account Number: ");
                    String searchId = sc.nextLine();

                    Account acc =
                            registry.searchAccount(searchId);

                    if (acc != null) {

                        System.out.println("\nAccount Found");
                        System.out.println(
                                "Account No : " +
                                acc.accountNumber
                        );
                        System.out.println(
                                "Customer Name : " +
                                acc.customerName
                        );
                        System.out.println(
                                "Balance : ₹" +
                                acc.balance
                        );

                        System.out.println(
                                "Fraud Status : " +
                                (acc.fraudDetected ?
                                 "SUSPICIOUS" : "SAFE")
                        );

                    } else {

                        System.out.println(
                                "❌ Account not found."
                        );
                    }

                    break;

                case 4:

                    System.out.print(
                            "Enter Account Number: "
                    );
                    String loginAcc =
                            sc.nextLine();

                    System.out.print(
                            "Enter PIN: "
                    );
                    String enteredPin =
                            sc.nextLine();

                    registry.verifyLogin(
                            loginAcc,
                            enteredPin
                    );

                    break;

                case 5:

                    System.out.println(
                            "Thank You For Using FinPulse!"
                    );

                    break;

                default:

                    System.out.println(
                            "❌ Invalid Choice."
                    );
            }

        } while (choice != 5);

        sc.close();
    }
}