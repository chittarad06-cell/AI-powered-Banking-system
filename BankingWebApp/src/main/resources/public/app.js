const loginScreen = document.querySelector("#loginScreen");
const appScreen = document.querySelector("#appScreen");
const loginForm = document.querySelector("#loginForm");
const createAccountForm = document.querySelector("#createAccountForm");
const loginAccountId = document.querySelector("#loginAccountId");
const authMessage = document.querySelector("#authMessage");
const logoutButton = document.querySelector("#logoutButton");
const customerName = document.querySelector("#customerName");
const accountMeta = document.querySelector("#accountMeta");
const currentBalance = document.querySelector("#currentBalance");
const recipientList = document.querySelector("#recipientList");
const transactionsEl = document.querySelector("#transactions");
const fromAccountInput = document.querySelector("#fromAccountId");
const toSelect = document.querySelector("#toAccountId");
const typeInput = document.querySelector("#type");
const form = document.querySelector("#transactionForm");
const messageEl = document.querySelector("#message");
const riskCountEl = document.querySelector("#riskCount");
const emergencyTotalEl = document.querySelector("#emergencyTotal");
const roundUpTotalEl = document.querySelector("#roundUpTotal");
const ecoPointsTotalEl = document.querySelector("#ecoPointsTotal");
const averageCarbonEl = document.querySelector("#averageCarbon");
const toGroup = document.querySelector("#toGroup");
const roundUpGroup = document.querySelector("#roundUpGroup");
const emergencySaveGroup = document.querySelector("#emergencySaveGroup");
const categoryGroup = document.querySelector("#categoryGroup");
const submitButton = document.querySelector("#submitButton");

let state = {
    accounts: [],
    transactions: [],
    selectedAccountId: sessionStorage.getItem("novabankAccountId") || ""
};

function rupees(value) {
    return `Rs. ${Number(value).toLocaleString("en-IN", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    })}`;
}

function shortTime(value) {
    return new Date(value).toLocaleString("en-IN", {
        dateStyle: "medium",
        timeStyle: "short"
    });
}

function currentAccount() {
    return state.accounts.find(account => account.id === state.selectedAccountId);
}

function relatedTransactions() {
    return state.transactions.filter(transaction =>
        transaction.fromAccountId === state.selectedAccountId || transaction.toAccountId === state.selectedAccountId
    );
}

async function postForm(url, formData) {
    const response = await fetch(url, {
        method: "POST",
        headers: {"Content-Type": "application/x-www-form-urlencoded"},
        body: new URLSearchParams(formData)
    });
    const text = await response.text();
    let data;
    try {
        data = JSON.parse(text);
    } catch (error) {
        throw new Error("Backend endpoint not available. Stop the server, run run.bat again, then refresh this page.");
    }
    if (!response.ok) {
        throw new Error(data.error || "Request failed.");
    }
    return data;
}

async function loadSummary(showSignedInDashboard) {
    const response = await fetch("/api/summary");
    const data = await response.json();
    state.accounts = data.accounts;
    state.transactions = data.transactions;

    if (showSignedInDashboard && state.selectedAccountId && currentAccount()) {
        showDashboard();
    } else {
        showLogin();
    }
}

function showLogin() {
    loginScreen.classList.remove("hidden");
    appScreen.classList.add("hidden");
}

function showDashboard() {
    loginScreen.classList.add("hidden");
    appScreen.classList.remove("hidden");
    fromAccountInput.value = state.selectedAccountId;
    renderDashboard();
}

function renderDashboard() {
    const account = currentAccount();
    if (!account) {
        showLogin();
        return;
    }
    const transactions = relatedTransactions();
    const outgoing = transactions.filter(transaction => transaction.fromAccountId === account.id);

    customerName.textContent = account.holderName;
    accountMeta.textContent = `${account.id} | ${account.type} Account`;
    currentBalance.textContent = rupees(account.balance);
    emergencyTotalEl.textContent = rupees(account.emergencySavings);
    roundUpTotalEl.textContent = rupees(account.roundUpSavings);
    ecoPointsTotalEl.textContent = outgoing.reduce((sum, transaction) => sum + transaction.ecoPoints, 0);

    const carbonTransactions = outgoing.filter(transaction => transaction.type !== "DEPOSIT");
    averageCarbonEl.textContent = carbonTransactions.length
        ? Math.round(carbonTransactions.reduce((sum, transaction) => sum + transaction.carbonScore, 0) / carbonTransactions.length)
        : 0;

    renderRecipients(account);
    renderTransactions(transactions);
    updateFormMode();
}

function renderRecipients(account) {
    const recipients = state.accounts.filter(item => item.id !== account.id);
    toSelect.innerHTML = recipients.map(item =>
        `<option value="${item.id}">${item.holderName} - ${item.id}</option>`
    ).join("");

    recipientList.innerHTML = recipients.length ? recipients.map(item => `
        <button class="recipient-card" data-account-id="${item.id}" type="button">
            <span class="avatar">${item.holderName.slice(0, 1)}</span>
            <span>
                <strong>${item.holderName}</strong>
                <small>${item.id} | ${item.type} | ${rupees(item.balance)}</small>
            </span>
        </button>
    `).join("") : `<p class="empty-state">Create another account to make transfers.</p>`;

    document.querySelectorAll(".recipient-card").forEach(card => {
        card.addEventListener("click", () => {
            toSelect.value = card.dataset.accountId;
            document.querySelector("#transfer").scrollIntoView({behavior: "smooth", block: "start"});
        });
    });
}

function renderTransactions(items) {
    const flagged = items.filter(transaction => transaction.flagged).length;
    riskCountEl.textContent = `${flagged} flagged`;

    transactionsEl.innerHTML = items.length ? items.map(transaction => `
        <tr>
            <td>${transaction.id}</td>
            <td>${transaction.type}</td>
            <td>${transaction.fromAccountId || "-"}</td>
            <td>${transaction.toAccountId || "-"}</td>
            <td>${rupees(transaction.amount)}</td>
            <td>${transaction.category}</td>
            <td>${rupees(transaction.emergencySaved)}</td>
            <td>${transaction.carbonScore}</td>
            <td>${transaction.ecoPoints} pts<br><span class="mini-badge">${transaction.sustainabilityBadge}</span></td>
            <td class="note">${transaction.note || "-"}</td>
            <td>${shortTime(transaction.createdAt)}</td>
            <td><span class="badge ${transaction.flagged ? "flagged" : "safe"}">${transaction.flagged ? "Review" : "Clear"}</span></td>
        </tr>
    `).join("") : `<tr><td colspan="12">No transactions for this account yet.</td></tr>`;
}

function updateFormMode() {
    const type = typeInput.value;
    toGroup.style.display = type === "WITHDRAW" ? "none" : "grid";
    roundUpGroup.style.display = type === "TRANSFER" ? "flex" : "none";
    categoryGroup.style.display = type === "DEPOSIT" ? "none" : "grid";
    emergencySaveGroup.style.display = type === "DEPOSIT" ? "none" : "flex";
    submitButton.textContent = type === "TRANSFER" ? "Send Money" : type === "DEPOSIT" ? "Add Money" : "Withdraw Money";
}

function setMode(type) {
    typeInput.value = type;
    document.querySelectorAll(".mode-tab").forEach(tab => {
        tab.classList.toggle("active", tab.dataset.type === type);
    });
    updateFormMode();
}

function setMessage(element, text, type) {
    element.textContent = text;
    element.className = `message ${type || ""}`;
}

function applySession(data) {
    state.accounts = data.summary.accounts;
    state.transactions = data.summary.transactions;
    state.selectedAccountId = data.account.id;
    sessionStorage.setItem("novabankAccountId", state.selectedAccountId);
    showDashboard();
}

document.querySelectorAll(".auth-tab").forEach(tab => {
    tab.addEventListener("click", () => {
        const loginMode = tab.dataset.authMode === "login";
        document.querySelectorAll(".auth-tab").forEach(item => item.classList.toggle("active", item === tab));
        loginForm.classList.toggle("hidden", !loginMode);
        createAccountForm.classList.toggle("hidden", loginMode);
        setMessage(authMessage, "", "");
    });
});

loginForm.addEventListener("submit", async event => {
    event.preventDefault();
    try {
        const data = await postForm("/api/login", new FormData(loginForm));
        applySession(data);
    } catch (error) {
        setMessage(authMessage, error.message, "error");
    }
});

createAccountForm.addEventListener("submit", async event => {
    event.preventDefault();
    try {
        const data = await postForm("/api/account", new FormData(createAccountForm));
        loginAccountId.value = data.account.id;
        applySession(data);
        setMessage(messageEl, `Account ${data.account.id} created and saved.`, "success");
    } catch (error) {
        setMessage(authMessage, error.message, "error");
    }
});

logoutButton.addEventListener("click", () => {
    state.selectedAccountId = "";
    sessionStorage.removeItem("novabankAccountId");
    showLogin();
});

document.querySelectorAll(".mode-tab").forEach(tab => {
    tab.addEventListener("click", () => setMode(tab.dataset.type));
});

form.addEventListener("submit", async event => {
    event.preventDefault();
    fromAccountInput.value = state.selectedAccountId;
    const body = new FormData(form);
    if (typeInput.value === "DEPOSIT") {
        body.set("toAccountId", state.selectedAccountId);
    }

    try {
        const data = await postForm("/api/transaction", body);
        state.accounts = data.accounts;
        state.transactions = data.transactions;
        setMessage(messageEl, "Transaction completed. Balances and CSV database updated.", "success");
        renderDashboard();
        form.amount.value = "";
        form.note.value = "";
    } catch (error) {
        setMessage(messageEl, error.message, "error");
    }
});

loadSummary(Boolean(state.selectedAccountId)).catch(error => setMessage(authMessage, error.message, "error"));
