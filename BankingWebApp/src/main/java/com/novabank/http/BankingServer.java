package com.novabank.http;

import com.novabank.model.Account;
import com.novabank.model.Transaction;
import com.novabank.service.BankService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BankingServer {
    private final int port;
    private final BankService bankService;
    private final Path publicDirectory;

    public BankingServer(int port, BankService bankService, Path publicDirectory) {
        this.port = port;
        this.bankService = bankService;
        this.publicDirectory = publicDirectory;
    }

    public void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/summary", this::handleSummary);
        server.createContext("/api/login", this::handleLogin);
        server.createContext("/api/account", this::handleCreateAccount);
        server.createContext("/api/transaction", this::handleTransaction);
        server.createContext("/", this::handleStaticFile);
        server.setExecutor(null);
        server.start();
    }

    private void handleSummary(HttpExchange exchange) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod())) {
            send(exchange, 405, jsonError("Method not allowed"));
            return;
        }
        send(exchange, 200, buildSummaryJson());
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            send(exchange, 405, jsonError("Method not allowed"));
            return;
        }
        try {
            Map<String, String> form = parseForm(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            Account account = bankService.login(form.getOrDefault("accountId", ""), form.getOrDefault("pin", ""));
            send(exchange, 200, buildAccountSessionJson(account));
        } catch (RuntimeException exception) {
            send(exchange, 400, jsonError(exception.getMessage()));
        }
    }

    private void handleCreateAccount(HttpExchange exchange) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            send(exchange, 405, jsonError("Method not allowed"));
            return;
        }
        try {
            Map<String, String> form = parseForm(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            BigDecimal openingBalance = new BigDecimal(form.getOrDefault("openingBalance", "0"));
            Account account = bankService.createAccount(
                    form.getOrDefault("holderName", ""),
                    form.getOrDefault("type", "Savings"),
                    form.getOrDefault("pin", ""),
                    openingBalance
            );
            send(exchange, 200, buildAccountSessionJson(account));
        } catch (RuntimeException exception) {
            send(exchange, 400, jsonError(exception.getMessage()));
        }
    }

    private void handleTransaction(HttpExchange exchange) throws IOException {
        if (!"POST".equals(exchange.getRequestMethod())) {
            send(exchange, 405, jsonError("Method not allowed"));
            return;
        }

        try {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> form = parseForm(body);
            String type = form.getOrDefault("type", "");
            BigDecimal amount = new BigDecimal(form.getOrDefault("amount", "0"));
            String note = form.getOrDefault("note", "");
            String category = form.getOrDefault("category", "General");
            boolean roundUp = "on".equals(form.get("roundUp"));
            boolean emergencySave = "on".equals(form.get("emergencySave"));

            if ("DEPOSIT".equals(type)) {
                bankService.deposit(form.get("toAccountId"), amount, note);
            } else if ("WITHDRAW".equals(type)) {
                bankService.withdraw(form.get("fromAccountId"), amount, note, category, emergencySave);
            } else if ("TRANSFER".equals(type)) {
                bankService.transfer(form.get("fromAccountId"), form.get("toAccountId"), amount, note, roundUp, category, emergencySave);
            } else {
                throw new IllegalArgumentException("Unknown transaction type.");
            }
            send(exchange, 200, buildSummaryJson());
        } catch (RuntimeException exception) {
            send(exchange, 400, jsonError(exception.getMessage()));
        }
    }

    private void handleStaticFile(HttpExchange exchange) throws IOException {
        URI uri = exchange.getRequestURI();
        String requestedPath = uri.getPath().equals("/") ? "/index.html" : uri.getPath();
        Path resolved = publicDirectory.resolve(requestedPath.substring(1)).normalize();

        if (!resolved.startsWith(publicDirectory.normalize()) || !Files.exists(resolved) || Files.isDirectory(resolved)) {
            send(exchange, 404, "Not found", "text/plain; charset=utf-8");
            return;
        }

        String contentType = contentType(resolved);
        byte[] bytes = Files.readAllBytes(resolved);
        exchange.getResponseHeaders().add("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private String buildSummaryJson() {
        List<Account> accounts = bankService.getAccounts();
        List<Transaction> transactions = bankService.getTransactions();
        StringBuilder json = new StringBuilder();
        json.append("{\"accounts\":[");
        for (int i = 0; i < accounts.size(); i++) {
            Account account = accounts.get(i);
            if (i > 0) {
                json.append(",");
            }
            json.append("{")
                    .append("\"id\":\"").append(escape(account.getId())).append("\",")
                    .append("\"holderName\":\"").append(escape(account.getHolderName())).append("\",")
                    .append("\"type\":\"").append(escape(account.getType())).append("\",")
                    .append("\"balance\":").append(account.getBalance().toPlainString()).append(",")
                    .append("\"roundUpSavings\":").append(account.getRoundUpSavings().toPlainString()).append(",")
                    .append("\"emergencySavings\":").append(account.getEmergencySavings().toPlainString())
                    .append("}");
        }
        json.append("],\"customers\":[");
        for (int i = 0; i < accounts.size(); i++) {
            Account account = accounts.get(i);
            if (i > 0) {
                json.append(",");
            }
            json.append("{")
                    .append("\"id\":\"").append(escape(account.getId())).append("\",")
                    .append("\"name\":\"").append(escape(account.getHolderName())).append("\",")
                    .append("\"type\":\"").append(escape(account.getType())).append("\"")
                    .append("}");
        }
        json.append("],\"transactions\":[");
        for (int i = 0; i < transactions.size(); i++) {
            Transaction transaction = transactions.get(i);
            if (i > 0) {
                json.append(",");
            }
            json.append("{")
                    .append("\"id\":\"").append(escape(transaction.getId())).append("\",")
                    .append("\"fromAccountId\":\"").append(escape(transaction.getFromAccountId())).append("\",")
                    .append("\"toAccountId\":\"").append(escape(transaction.getToAccountId())).append("\",")
                    .append("\"type\":\"").append(escape(transaction.getType())).append("\",")
                    .append("\"amount\":").append(transaction.getAmount().toPlainString()).append(",")
                    .append("\"note\":\"").append(escape(transaction.getNote())).append("\",")
                    .append("\"category\":\"").append(escape(transaction.getCategory())).append("\",")
                    .append("\"emergencySaved\":").append(transaction.getEmergencySaved().toPlainString()).append(",")
                    .append("\"carbonScore\":").append(transaction.getCarbonScore()).append(",")
                    .append("\"ecoPoints\":").append(transaction.getEcoPoints()).append(",")
                    .append("\"sustainabilityBadge\":\"").append(escape(transaction.getSustainabilityBadge())).append("\",")
                    .append("\"createdAt\":\"").append(escape(transaction.getCreatedAt().toString())).append("\",")
                    .append("\"flagged\":").append(transaction.isFlagged())
                    .append("}");
        }
        json.append("]}");
        return json.toString();
    }

    private String buildAccountSessionJson(Account signedInAccount) {
        return "{\"account\":" + accountJson(signedInAccount) + ",\"summary\":" + buildSummaryJson() + "}";
    }

    private String accountJson(Account account) {
        return "{"
                + "\"id\":\"" + escape(account.getId()) + "\","
                + "\"holderName\":\"" + escape(account.getHolderName()) + "\","
                + "\"type\":\"" + escape(account.getType()) + "\","
                + "\"balance\":" + account.getBalance().toPlainString() + ","
                + "\"roundUpSavings\":" + account.getRoundUpSavings().toPlainString() + ","
                + "\"emergencySavings\":" + account.getEmergencySavings().toPlainString()
                + "}";
    }

    private Map<String, String> parseForm(String body) {
        Map<String, String> form = new LinkedHashMap<>();
        if (body.isBlank()) {
            return form;
        }
        for (String pair : body.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = decode(parts[0]);
            String value = parts.length > 1 ? decode(parts[1]) : "";
            form.put(key, value);
        }
        return form;
    }

    private String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private void send(HttpExchange exchange, int status, String body) throws IOException {
        send(exchange, status, body, "application/json; charset=utf-8");
    }

    private void send(HttpExchange exchange, int status, String body, String contentType) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private String contentType(Path path) {
        String fileName = path.getFileName().toString();
        if (fileName.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (fileName.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (fileName.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        return "application/octet-stream";
    }

    private String jsonError(String message) {
        return "{\"error\":\"" + escape(message == null ? "Something went wrong." : message) + "\"}";
    }

    private String escape(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }
}
