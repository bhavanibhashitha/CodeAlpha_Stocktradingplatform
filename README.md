# Stock Trading Platform

> Developed as part of the **CodeAlpha Java Programming Internship** (Task 2)

## 📌 Description
A console-based stock trading simulation written in Java using Object-Oriented Programming. Users start with $10,000 of virtual cash, view market data, buy and sell stocks, and track their portfolio performance over simulated days. Portfolio data is saved to and loaded from a file, so progress is kept between sessions.

## ✨ Features
- Market data display for 6 stocks (AAPL, GOOG, MSFT, AMZN, TSLA, INFY) with price, previous price and % change
- Buy and sell operations with validation (insufficient funds, insufficient shares, invalid quantity)
- Portfolio view with average cost, current value and profit/loss per holding
- Transaction history with timestamps
- "Advance market by one day" simulates random price movements (capped at ±15% per day)
- Portfolio performance over time with a text-based bar chart
- File I/O: portfolio is saved to `portfolio.dat` on exit and loaded on the next run

## 🛠️ Technologies Used
- Java (JDK 8 or above)
- OOP concepts: `Stock`, `Market`, `Transaction`, `Holding`, `Portfolio` classes
- Collections (`LinkedHashMap`, `TreeMap`, `ArrayList`)
- File I/O (`java.nio.file`, `BufferedReader`, `BufferedWriter`)
- `java.time` for transaction timestamps

## ▶️ How to Run
```bash
git clone https://github.com/bhavanibhashitha/CodeAlpha_Stocktradingplatform.git
cd CodeAlpha_Stocktradingplatform
javac Stocktradingplatform.java
java Stocktradingplatform
```

## 📋 Menu Options
```
1. View market data
2. Buy stock
3. Sell stock
4. View portfolio
5. Transaction history
6. Advance market by one day
7. Portfolio performance over time
0. Save and exit
```

## 🙏 Acknowledgement
Thanks to **CodeAlpha** for the internship opportunity.
