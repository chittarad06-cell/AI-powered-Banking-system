package com.novabank.service;

import com.novabank.model.Account;
import com.novabank.model.Transaction;
import com.novabank.store.CsvBankDatabase;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class BankService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal RISK_LIMIT = new BigDecimal("50000.00");
    private static final BigDecimal EMERGENCY_AUTO_SAVE = new BigDecimal("20.00");

    private final CsvBankDatabase database;

    public BankService(CsvBankDatabase database) {
        this.database = database;
    }

    public List<Account> getAccounts() {
        return database.findAccounts();
    }

    public List<Transaction> getTransactions() {
        return database.findTransactions();
    }

    public synchronized Account createAccount(String holderName, String type, String pin, BigDecimal openingBalance)
            throws IOException {
        if (holderName == null || holderName.isBlank()) {
            throw new IllegalArgumentException("Account holder name is required.");
        }
        if (pin == null || !pin.matches("\\d{4}")) {
            throw new IllegalArgumentException("PIN must be exactly 4 digits.");
        }
        BigDecimal balance = openingBalance == null ? ZERO : money(openingBalance);
        if (balance.compareTo(ZERO) < 0) {
            throw new IllegalArgumentException("Opening balance cannot be negative.");
        }

        Account account = new Account(nextAccountId(), holderName.trim(), cleanAccountType(type), pin, balance, ZERO, ZERO);
        database.saveAccount(account);
        if (balance.compareTo(ZERO) > 0) {
            database.saveTransaction(createTransaction("", account.getId(), "DEPOSIT", balance, "Opening balance", "Income", ZERO));
        }
        return account;
    }

    public Account login(String accountId, String pin) {
        Account account = requireAccount(accountId);
        if (!account.getPin().equals(pin)) {
            throw new IllegalArgumentException("Invalid account number or PIN.");
        }
        return account;
    }

    public synchronized Transaction deposit(String accountId, BigDecimal amount, String note) throws IOException {
        Account account = requireAccount(accountId);
        validatePositive(amount);
        account.setBalance(money(account.getBalance().add(amount)));
        Transaction transaction = createTransaction("", accountId, "DEPOSIT", amount, note, "Income", ZERO);
        database.saveAccount(account);
        database.saveTransaction(transaction);
        return transaction;
    }

    public synchronized Transaction withdraw(String accountId, BigDecimal amount, String note, String category,
                                             boolean emergencySaveEnabled) throws IOException {
        Account account = requireAccount(accountId);
        validatePositive(amount);
        BigDecimal emergencySave = emergencySaveEnabled ? calculateEmergencySavings(category, amount) : ZERO;
        BigDecimal totalDebit = money(amount.add(emergencySave));
        requireEnoughBalance(account, totalDebit);
        account.setBalance(money(account.getBalance().subtract(totalDebit)));
        account.setEmergencySavings(money(account.getEmergencySavings().add(emergencySave)));
        String finalNote = appendSavingsNote(note, emergencySave, "Emergency auto-save");
        Transaction transaction = createTransaction(accountId, "", "WITHDRAW", amount, finalNote, category, emergencySave);
        database.saveAccount(account);
        database.saveTransaction(transaction);
        return transaction;
    }

    public synchronized Transaction transfer(String fromAccountId, String toAccountId, BigDecimal amount, String note,
                                             boolean roundUpEnabled, String category, boolean emergencySaveEnabled) throws IOException {
        if (fromAccountId.equals(toAccountId)) {
            throw new IllegalArgumentException("Choose two different accounts for a transfer.");
        }
        Account from = requireAccount(fromAccountId);
        Account to = requireAccount(toAccountId);
        validatePositive(amount);

        BigDecimal roundUp = roundUpEnabled ? calculateRoundUp(amount) : ZERO;
        BigDecimal emergencySave = emergencySaveEnabled ? calculateEmergencySavings(category, amount) : ZERO;
        BigDecimal totalDebit = money(amount.add(roundUp).add(emergencySave));
        requireEnoughBalance(from, totalDebit);

        from.setBalance(money(from.getBalance().subtract(totalDebit)));
        from.setRoundUpSavings(money(from.getRoundUpSavings().add(roundUp)));
        from.setEmergencySavings(money(from.getEmergencySavings().add(emergencySave)));
        to.setBalance(money(to.getBalance().add(amount)));

        String finalNote = note == null ? "" : note;
        if (roundUp.compareTo(ZERO) > 0) {
            finalNote = finalNote + " | Round-up saved: Rs. " + roundUp.toPlainString();
        }
        finalNote = appendSavingsNote(finalNote, emergencySave, "Emergency auto-save");

        Transaction transaction = createTransaction(fromAccountId, toAccountId, "TRANSFER", amount, finalNote.trim(),
                category, emergencySave);
        database.saveAccount(from);
        database.saveAccount(to);
        database.saveTransaction(transaction);
        return transaction;
    }

    private Transaction createTransaction(String fromAccountId, String toAccountId, String type, BigDecimal amount,
                                          String note, String category, BigDecimal emergencySaved) {
        BigDecimal cleanedAmount = money(amount);
        String cleanedCategory = category == null || category.isBlank() ? "General" : category;
        boolean deposit = "DEPOSIT".equals(type);
        return new Transaction(
                UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                fromAccountId,
                toAccountId,
                type,
                cleanedAmount,
                note == null ? "" : note,
                cleanedCategory,
                money(emergencySaved),
                deposit ? 0 : carbonScore(cleanedCategory),
                deposit ? 0 : ecoPoints(cleanedCategory),
                deposit ? "Standard" : sustainabilityBadge(cleanedCategory),
                LocalDateTime.now(),
                isRisky(type, cleanedAmount)
        );
    }

    private boolean isRisky(String type, BigDecimal amount) {
        return ("TRANSFER".equals(type) || "WITHDRAW".equals(type)) && amount.compareTo(RISK_LIMIT) >= 0;
    }

    private BigDecimal calculateRoundUp(BigDecimal amount) {
        BigDecimal roundedNextHundred = amount.divide(new BigDecimal("100"), 0, RoundingMode.CEILING)
                .multiply(new BigDecimal("100"));
        BigDecimal roundUp = roundedNextHundred.subtract(amount);
        return money(roundUp);
    }

    private BigDecimal calculateEmergencySavings(String category, BigDecimal amount) {
        if (!isUnnecessarySpend(category)) {
            return ZERO;
        }
        BigDecimal percentSave = amount.multiply(new BigDecimal("0.05"));
        BigDecimal save = percentSave.max(EMERGENCY_AUTO_SAVE).min(new BigDecimal("100.00"));
        return money(save);
    }

    private boolean isUnnecessarySpend(String category) {
        return "Coffee".equals(category) || "Entertainment".equals(category) || "Shopping".equals(category)
                || "Food Delivery".equals(category);
    }

    private int carbonScore(String category) {
        if ("Fuel".equals(category)) {
            return 85;
        }
        if ("Flight".equals(category)) {
            return 95;
        }
        if ("Public Transport".equals(category)) {
            return 12;
        }
        if ("Groceries".equals(category)) {
            return 25;
        }
        if ("Coffee".equals(category) || "Food Delivery".equals(category)) {
            return 45;
        }
        return 30;
    }

    private int ecoPoints(String category) {
        if ("Public Transport".equals(category)) {
            return 30;
        }
        if ("Groceries".equals(category)) {
            return 12;
        }
        if ("Fuel".equals(category) || "Flight".equals(category)) {
            return 0;
        }
        return 5;
    }

    private String sustainabilityBadge(String category) {
        int score = carbonScore(category);
        if (score >= 80) {
            return "High Carbon";
        }
        if (ecoPoints(category) >= 25) {
            return "Eco Hero";
        }
        if (score <= 30) {
            return "Green Choice";
        }
        return "Standard";
    }

    private String appendSavingsNote(String note, BigDecimal savings, String label) {
        String finalNote = note == null ? "" : note;
        if (savings.compareTo(ZERO) > 0) {
            finalNote = finalNote + " | " + label + ": Rs. " + savings.toPlainString();
        }
        return finalNote.trim();
    }

    private String nextAccountId() {
        int max = 1000;
        for (Account account : database.findAccounts()) {
            if (account.getId().startsWith("A")) {
                try {
                    max = Math.max(max, Integer.parseInt(account.getId().substring(1)));
                } catch (NumberFormatException ignored) {
                    // Ignore custom account ids and continue from the numeric sequence.
                }
            }
        }
        return "A" + (max + 1);
    }

    private String cleanAccountType(String type) {
        if ("Current".equals(type) || "Salary".equals(type)) {
            return type;
        }
        return "Savings";
    }

    private Account requireAccount(String accountId) {
        Account account = database.findAccount(accountId);
        if (account == null) {
            throw new IllegalArgumentException("Account not found: " + accountId);
        }
        return account;
    }

    private void validatePositive(BigDecimal amount) {
        if (amount == null || amount.compareTo(ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
    }

    private void requireEnoughBalance(Account account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new IllegalArgumentException("Insufficient balance in " + account.getHolderName() + "'s account.");
        }
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
