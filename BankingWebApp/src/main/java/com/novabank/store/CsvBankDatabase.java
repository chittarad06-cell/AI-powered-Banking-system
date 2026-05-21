package com.novabank.store;

import com.novabank.model.Account;
import com.novabank.model.Transaction;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CsvBankDatabase {
    private final Path dataDirectory;
    private final Path accountsFile;
    private final Path transactionsFile;
    private final Map<String, Account> accounts = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();

    public CsvBankDatabase(Path dataDirectory) throws IOException {
        this.dataDirectory = dataDirectory;
        this.accountsFile = dataDirectory.resolve("accounts.csv");
        this.transactionsFile = dataDirectory.resolve("transactions.csv");
        load();
    }

    public synchronized List<Account> findAccounts() {
        return new ArrayList<>(accounts.values());
    }

    public synchronized Account findAccount(String id) {
        return accounts.get(id);
    }

    public synchronized List<Transaction> findTransactions() {
        List<Transaction> copy = new ArrayList<>(transactions);
        Collections.reverse(copy);
        return copy;
    }

    public synchronized boolean isEmpty() {
        return accounts.isEmpty();
    }

    public synchronized void saveAccount(Account account) throws IOException {
        accounts.put(account.getId(), account);
        persistAccounts();
    }

    public synchronized void saveTransaction(Transaction transaction) throws IOException {
        transactions.add(transaction);
        persistTransactions();
    }

    public synchronized void persistAll() throws IOException {
        persistAccounts();
        persistTransactions();
    }

    private void load() throws IOException {
        Files.createDirectories(dataDirectory);
        if (Files.exists(accountsFile)) {
            try (BufferedReader reader = Files.newBufferedReader(accountsFile, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isBlank() || line.startsWith("id,")) {
                        continue;
                    }
                    List<String> cells = parseCsvLine(line);
                    accounts.put(cells.get(0), new Account(
                            cells.get(0),
                            cells.get(1),
                            cells.get(2),
                            cells.size() > 6 ? cells.get(3) : "1234",
                            new BigDecimal(cells.get(cells.size() > 6 ? 4 : 3)),
                            new BigDecimal(cells.get(cells.size() > 6 ? 5 : 4)),
                            cells.size() > 6 ? new BigDecimal(cells.get(6)) :
                                    cells.size() > 5 ? new BigDecimal(cells.get(5)) : BigDecimal.ZERO.setScale(2)
                    ));
                }
            }
        }
        if (Files.exists(transactionsFile)) {
            try (BufferedReader reader = Files.newBufferedReader(transactionsFile, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isBlank() || line.startsWith("id,")) {
                        continue;
                    }
                    List<String> cells = parseCsvLine(line);
                    transactions.add(new Transaction(
                            cells.get(0),
                            cells.get(1),
                            cells.get(2),
                            cells.get(3),
                            new BigDecimal(cells.get(4)),
                            cells.get(5),
                            cells.size() > 8 ? cells.get(6) : "General",
                            cells.size() > 8 ? new BigDecimal(cells.get(7)) : BigDecimal.ZERO.setScale(2),
                            cells.size() > 8 ? Integer.parseInt(cells.get(8)) : 0,
                            cells.size() > 8 ? Integer.parseInt(cells.get(9)) : 0,
                            cells.size() > 8 ? cells.get(10) : "Standard",
                            LocalDateTime.parse(cells.get(cells.size() > 8 ? 11 : 6)),
                            Boolean.parseBoolean(cells.get(cells.size() > 8 ? 12 : 7))
                    ));
                }
            }
        }
    }

    private void persistAccounts() throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(accountsFile, StandardCharsets.UTF_8)) {
            writer.write("id,holderName,type,pin,balance,roundUpSavings,emergencySavings");
            writer.newLine();
            for (Account account : accounts.values()) {
                writer.write(csv(account.getId(), account.getHolderName(), account.getType(),
                        account.getPin(),
                        account.getBalance().toPlainString(), account.getRoundUpSavings().toPlainString(),
                        account.getEmergencySavings().toPlainString()));
                writer.newLine();
            }
        }
    }

    private void persistTransactions() throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(transactionsFile, StandardCharsets.UTF_8)) {
            writer.write("id,fromAccountId,toAccountId,type,amount,note,category,emergencySaved,carbonScore,ecoPoints,sustainabilityBadge,createdAt,flagged");
            writer.newLine();
            for (Transaction transaction : transactions) {
                writer.write(csv(transaction.getId(), transaction.getFromAccountId(), transaction.getToAccountId(),
                        transaction.getType(), transaction.getAmount().toPlainString(), transaction.getNote(),
                        transaction.getCategory(), transaction.getEmergencySaved().toPlainString(),
                        String.valueOf(transaction.getCarbonScore()), String.valueOf(transaction.getEcoPoints()),
                        transaction.getSustainabilityBadge(),
                        transaction.getCreatedAt().toString(), String.valueOf(transaction.isFlagged())));
                writer.newLine();
            }
        }
    }

    private String csv(String... values) {
        List<String> escaped = new ArrayList<>();
        for (String value : values) {
            String safe = value == null ? "" : value;
            escaped.add("\"" + safe.replace("\"", "\"\"") + "\"");
        }
        return String.join(",", escaped);
    }

    private List<String> parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);
            if (current == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cell.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (current == ',' && !quoted) {
                result.add(cell.toString());
                cell.setLength(0);
            } else {
                cell.append(current);
            }
        }
        result.add(cell.toString());
        return result;
    }
}
