package com.novabank;

import com.novabank.http.BankingServer;
import com.novabank.service.BankService;
import com.novabank.store.CsvBankDatabase;

import java.nio.file.Path;

public class App {
    public static void main(String[] args) throws Exception {
        int port = resolvePort(args);
        Path dataDirectory = Path.of(System.getenv().getOrDefault("DATA_DIR", "data"));

        CsvBankDatabase database = new CsvBankDatabase(dataDirectory);
        BankService bankService = new BankService(database);

        BankingServer server = new BankingServer(port, bankService, Path.of("src", "main", "resources", "public"));
        server.start();

        System.out.println("NovaBank is running at http://localhost:" + port);
        System.out.println("Press Ctrl+C to stop the server.");
    }

    private static int resolvePort(String[] args) {
        if (args.length > 0) {
            return Integer.parseInt(args[0]);
        }
        String port = System.getenv("PORT");
        return port == null || port.isBlank() ? 8080 : Integer.parseInt(port);
    }
}
