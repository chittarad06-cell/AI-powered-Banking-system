@echo off
where javac >nul 2>nul
if errorlevel 1 (
  echo JDK not found. Install JDK 17 or newer, then reopen Command Prompt or VS Code.
  exit /b 1
)

if exist out rmdir /s /q out
mkdir out
for /r src\main\java %%f in (*.java) do echo %%f>>sources.txt
javac -d out @sources.txt
del sources.txt
java -cp out com.novabank.App
