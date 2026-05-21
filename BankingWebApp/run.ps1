$ErrorActionPreference = "Stop"

if (-not (Get-Command javac -ErrorAction SilentlyContinue)) {
    Write-Host "JDK not found. Install JDK 17 or newer, then reopen PowerShell/VS Code."
    exit 1
}

if (Test-Path out) {
    Remove-Item out -Recurse -Force
}

New-Item -ItemType Directory -Force -Path out | Out-Null
$sources = Get-ChildItem -Path src/main/java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -d out $sources
java -cp out com.novabank.App
