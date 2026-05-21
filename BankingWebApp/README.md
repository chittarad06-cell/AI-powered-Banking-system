# NovaBank Java Banking Website

NovaBank is a plain Java banking application with a small website frontend, an HTTP API, and a CSV-backed database.

## Features

- Real account creation screen backed by Java CSV storage
- Account number and PIN login through the Java backend
- Personalized dashboard for the logged-in account
- Customer account records
- Deposit, withdraw, and transfer transactions
- Transfers reflect immediately in both accounts: sender balance decreases and receiver balance increases
- Persistent CSV database in the `data` folder
- Transaction audit history
- Smart Risk Guard that flags large withdrawals and transfers
- Round-up savings on transfers as the novelty feature
- Emergency Auto-Saving System that moves small amounts into an emergency fund for unnecessary spending categories
- Carbon Footprint Banking with carbon score, eco points, green rewards, and sustainability badges
- Runs as a local website at `http://localhost:8080`

## Project Structure

```text
src/main/java/com/novabank      Java backend
src/main/resources/public       Website HTML, CSS, and JavaScript
data                            Auto-created CSV database files
.vscode                         VS Code run configuration
```

## Run in VS Code

1. Install JDK 17 or newer.
2. Open the `BankingWebApp` folder in VS Code.
3. Install the Extension Pack for Java if VS Code asks.
4. Run the launch profile named `Run NovaBank Website`.
5. Open `http://localhost:8080` in a browser.

## Run in IntelliJ IDEA

1. Install JDK 17 or newer.
2. Open the `BankingWebApp` folder as a project.
3. Mark `src/main/java` as Sources Root if IntelliJ does not detect it automatically.
4. Run `com.novabank.App`.
5. Open `http://localhost:8080` in a browser.

## Run from Terminal

PowerShell:

```powershell
.\run.ps1
```

Command Prompt:

```bat
run.bat
```

Manual commands:

```powershell
mkdir out
javac -d out (Get-ChildItem -Path src/main/java -Recurse -Filter *.java).FullName
java -cp out com.novabank.App
```

The first created account writes `data/accounts.csv`; the first transaction writes `data/transactions.csv`.

Demo idea: create a withdrawal or transfer with category `Coffee`, `Shopping`, `Entertainment`, or `Food Delivery` to show emergency auto-saving. Use `Fuel` to show high carbon impact, or `Public Transport` to earn eco points and a green badge.

## Deploy As A Website

This project is already a website because the Java backend serves the HTML/CSS/JS frontend. The easiest deployment path is Docker.

Build locally:

```powershell
docker build -t novabank .
docker run -p 8080:8080 novabank
```

Then open:

```text
http://localhost:8080
```

Cloud deployment options:

- Render, Railway, Fly.io, or any VPS that supports Docker
- Use the included `Dockerfile`
- Set `PORT` only if the platform requires it
- Set `DATA_DIR` if the platform provides a persistent disk path

Important storage note: this project uses CSV files as its database. On many free cloud hosts, files written by the app can disappear after redeploy/restart unless you attach persistent storage. For a real public deployment, move the database to MySQL/PostgreSQL/SQLite on a persistent volume.

WordPress note: WordPress is not the best fit for this Java backend. You could use WordPress as a frontend and call this Java app's API, but converting the whole backend into WordPress would mean rewriting it in PHP/MySQL.

## Presentation Flow

1. Create a new account with name, account type, opening balance, and 4-digit PIN.
2. Logout and sign in again using the generated account number and PIN.
3. Create or use another account as the transfer receiver.
4. Transfer Rs. 250 from one account to another.
5. Show that the sender balance reduced immediately.
6. Logout and sign in as the receiver to show that their balance increased by Rs. 250.
7. Open `data/accounts.csv` and `data/transactions.csv` to prove the account and transaction were saved.

No demo accounts are seeded automatically. Create accounts from the website, then sign in using the generated account number and PIN.
