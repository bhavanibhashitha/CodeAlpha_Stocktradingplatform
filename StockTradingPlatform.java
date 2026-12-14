import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.TreeMap;

/**
 * TASK 2: Stock Trading Platform (simulation)
 * - Market data display, buy / sell operations
 * - Portfolio performance tracked over time (one snapshot per simulated day)
 * - OOP: Stock, Market, Transaction, Holding, Portfolio
 * - File I/O: portfolio is saved to / loaded from "portfolio.dat"
 *
 * Compile: javac StockTradingPlatform.java
 * Run    : java StockTradingPlatform
 */
public class StockTradingPlatform {

    static final Path SAVE_FILE = Paths.get("portfolio.dat");
    static final double START_CASH = 10_000.00;
    static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    static double round2(double v) { return Math.round(v * 100.0) / 100.0; }

    // ---------------------------------------------------------------- Stock
    static class Stock {
        final String symbol, name;
        final double volatility;      // typical daily move (e.g. 0.02 = 2%)
        double price, prevPrice;

        Stock(String symbol, String name, double price, double volatility) {
            this.symbol = symbol; this.name = name;
            this.price = price; this.prevPrice = price;
            this.volatility = volatility;
        }

        void tick(Random rnd) {
            prevPrice = price;
            double change = rnd.nextGaussian() * volatility;
            change = Math.max(-0.15, Math.min(0.15, change));          // cap daily move at +/-15%
            price = Math.max(1.00, round2(price * (1 + change)));
        }

        double changePct() { return prevPrice == 0 ? 0 : (price - prevPrice) / prevPrice * 100; }
    }

    // ---------------------------------------------------------------- Market
    static class Market {
        final Map<String, Stock> stocks = new LinkedHashMap<>();
        final Random rnd = new Random();
        int day = 0;

        Market() {
            add(new Stock("AAPL", "Apple Inc.",        190.00, 0.015));
            add(new Stock("GOOG", "Alphabet Inc.",     140.00, 0.018));
            add(new Stock("MSFT", "Microsoft Corp.",   370.00, 0.014));
            add(new Stock("AMZN", "Amazon.com Inc.",   150.00, 0.020));
            add(new Stock("TSLA", "Tesla Inc.",        240.00, 0.035));
            add(new Stock("INFY", "Infosys Ltd.",       18.00, 0.017));
        }
        private void add(Stock s) { stocks.put(s.symbol, s); }
        Stock get(String symbol)  { return stocks.get(symbol.toUpperCase()); }

        void advanceDay() {
            day++;
            for (Stock s : stocks.values()) s.tick(rnd);
        }

        void display() {
            String line = "-".repeat(66);
            System.out.println("\nMARKET DATA - Day " + day);
            System.out.println(line);
            System.out.printf("%-7s %-20s %10s %10s %9s%n", "Symbol", "Company", "Price", "Prev", "Change");
            System.out.println(line);
            for (Stock s : stocks.values())
                System.out.printf("%-7s %-20s %10.2f %10.2f %+8.2f%%%n",
                        s.symbol, s.name, s.price, s.prevPrice, s.changePct());
            System.out.println(line);
        }
    }

    // ---------------------------------------------------------------- Transaction / Holding
    static class Transaction {
        final String time, type, symbol;
        final int qty;
        final double price;

        Transaction(String time, String type, String symbol, int qty, double price) {
            this.time = time; this.type = type; this.symbol = symbol; this.qty = qty; this.price = price;
        }
        double total() { return qty * price; }
    }

    static class Holding {
        int qty;
        double avgCost;
        Holding(int qty, double avgCost) { this.qty = qty; this.avgCost = avgCost; }
    }

    // ---------------------------------------------------------------- Portfolio (user account)
    static class Portfolio {
        String owner;
        double cash;
        final Map<String, Holding> holdings = new TreeMap<>();
        final List<Transaction> transactions = new ArrayList<>();
        final List<double[]> history = new ArrayList<>();      // {day, totalValue}

        Portfolio(String owner, double cash) { this.owner = owner; this.cash = cash; }

        void buy(Stock s, int qty) {
            if (qty <= 0) throw new IllegalArgumentException("Quantity must be positive.");
            double cost = round2(qty * s.price);
            if (cost > cash) throw new IllegalArgumentException(
                    String.format("Insufficient funds. Need %.2f but only %.2f available.", cost, cash));
            cash = round2(cash - cost);
            Holding h = holdings.get(s.symbol);
            if (h == null) holdings.put(s.symbol, new Holding(qty, s.price));
            else {
                h.avgCost = (h.avgCost * h.qty + s.price * qty) / (h.qty + qty);
                h.qty += qty;
            }
            transactions.add(new Transaction(LocalDateTime.now().format(TS), "BUY", s.symbol, qty, s.price));
        }

        void sell(Stock s, int qty) {
            if (qty <= 0) throw new IllegalArgumentException("Quantity must be positive.");
            Holding h = holdings.get(s.symbol);
            if (h == null || h.qty < qty) throw new IllegalArgumentException(
                    "You only own " + (h == null ? 0 : h.qty) + " share(s) of " + s.symbol + ".");
            cash = round2(cash + qty * s.price);
            h.qty -= qty;
            if (h.qty == 0) holdings.remove(s.symbol);
            transactions.add(new Transaction(LocalDateTime.now().format(TS), "SELL", s.symbol, qty, s.price));
        }

        double holdingsValue(Market m) {
            double v = 0;
            for (Map.Entry<String, Holding> e : holdings.entrySet())
                v += e.getValue().qty * m.get(e.getKey()).price;
            return v;
        }
        double totalValue(Market m) { return round2(cash + holdingsValue(m)); }

        void snapshot(Market m) { history.add(new double[]{m.day, totalValue(m)}); }

        void display(Market m) {
            String line = "-".repeat(74);
            System.out.println("\nPORTFOLIO of " + owner);
            System.out.println(line);
            System.out.printf("%-7s %6s %11s %11s %12s %12s%n", "Symbol", "Qty", "Avg cost", "Price", "Value", "P/L");
            System.out.println(line);
            if (holdings.isEmpty()) System.out.println("(no holdings)");
            for (Map.Entry<String, Holding> e : holdings.entrySet()) {
                Holding h = e.getValue();
                double price = m.get(e.getKey()).price;
                System.out.printf("%-7s %6d %11.2f %11.2f %12.2f %+12.2f%n",
                        e.getKey(), h.qty, h.avgCost, price, h.qty * price, (price - h.avgCost) * h.qty);
            }
            System.out.println(line);
            System.out.printf("Cash            : %12.2f%n", cash);
            System.out.printf("Holdings value  : %12.2f%n", holdingsValue(m));
            double total = totalValue(m);
            System.out.printf("Total value     : %12.2f%n", total);
            System.out.printf("Overall return  : %+11.2f%%  (%+.2f)%n",
                    (total - START_CASH) / START_CASH * 100, total - START_CASH);
            System.out.println(line);
        }

        void showHistory() {
            System.out.println("\nPORTFOLIO PERFORMANCE OVER TIME");
            System.out.println("-".repeat(64));
            System.out.printf("%-5s %12s %10s  %s%n", "Day", "Value", "Return", "Chart");
            for (double[] h : history) {
                double ret = (h[1] - START_CASH) / START_CASH * 100;
                int bar = (int) Math.max(1, Math.min(30, Math.round(h[1] / START_CASH * 20)));
                System.out.printf("%-5d %12.2f %+9.2f%%  %s%n", (int) h[0], h[1], ret, "#".repeat(bar));
            }
            System.out.println("-".repeat(64));
        }

        void showTransactions() {
            System.out.println("\nTRANSACTION HISTORY");
            System.out.println("-".repeat(72));
            if (transactions.isEmpty()) System.out.println("(no transactions yet)");
            for (Transaction t : transactions)
                System.out.printf("%s  %-4s %-6s x%-5d @ %9.2f = %11.2f%n",
                        t.time, t.type, t.symbol, t.qty, t.price, t.total());
            System.out.println("-".repeat(72));
        }
    }

    // ---------------------------------------------------------------- persistence (file I/O)
    static void save(Market m, Portfolio p) {
        try (BufferedWriter w = Files.newBufferedWriter(SAVE_FILE)) {
            w.write("DAY|" + m.day); w.newLine();
            for (Stock s : m.stocks.values()) { w.write("PRICE|" + s.symbol + "|" + s.price + "|" + s.prevPrice); w.newLine(); }
            w.write("USER|" + p.owner + "|" + p.cash); w.newLine();
            for (Map.Entry<String, Holding> e : p.holdings.entrySet()) {
                w.write("HOLD|" + e.getKey() + "|" + e.getValue().qty + "|" + e.getValue().avgCost); w.newLine();
            }
            for (Transaction t : p.transactions) {
                w.write("TXN|" + t.time + "|" + t.type + "|" + t.symbol + "|" + t.qty + "|" + t.price); w.newLine();
            }
            for (double[] h : p.history) { w.write("HIST|" + (int) h[0] + "|" + h[1]); w.newLine(); }
            System.out.println("Portfolio saved to " + SAVE_FILE.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Could not save portfolio: " + e.getMessage());
        }
    }

    static Portfolio load(Market m) {
        if (!Files.exists(SAVE_FILE)) return null;
        Portfolio p = null;
        try (BufferedReader r = Files.newBufferedReader(SAVE_FILE)) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] f = line.split("\\|");
                switch (f[0]) {
                    case "DAY":   m.day = Integer.parseInt(f[1]); break;
                    case "PRICE": { Stock s = m.get(f[1]);
                                    if (s != null) { s.price = Double.parseDouble(f[2]); s.prevPrice = Double.parseDouble(f[3]); }
                                    break; }
                    case "USER":  p = new Portfolio(f[1], Double.parseDouble(f[2])); break;
                    case "HOLD":  if (p != null) p.holdings.put(f[1], new Holding(Integer.parseInt(f[2]), Double.parseDouble(f[3]))); break;
                    case "TXN":   if (p != null) p.transactions.add(new Transaction(f[1], f[2], f[3], Integer.parseInt(f[4]), Double.parseDouble(f[5]))); break;
                    case "HIST":  if (p != null) p.history.add(new double[]{Integer.parseInt(f[1]), Double.parseDouble(f[2])}); break;
                    default: break;
                }
            }
        } catch (IOException | RuntimeException e) {
            System.out.println("Save file unreadable (" + e.getMessage() + "). Starting fresh.");
            return null;
        }
        return p;
    }

    // ---------------------------------------------------------------- UI
    static final Scanner in = new Scanner(System.in);

    static String ask(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) return null;
        return in.nextLine().trim();
    }

    public static void main(String[] args) {
        Market market = new Market();
        Portfolio p = load(market);
        if (p != null) {
            System.out.println("Welcome back, " + p.owner + "! Loaded saved portfolio (Day " + market.day + ").");
        } else {
            String name = ask("Enter your name: ");
            if (name == null || name.isEmpty()) name = "Trader";
            p = new Portfolio(name, START_CASH);
            p.snapshot(market);
            System.out.printf("Welcome, %s! You start with $%.2f virtual cash.%n", name, START_CASH);
        }

        while (true) {
            System.out.println("\n===== STOCK TRADING PLATFORM =====");
            System.out.println("1. View market data");
            System.out.println("2. Buy stock");
            System.out.println("3. Sell stock");
            System.out.println("4. View portfolio");
            System.out.println("5. Transaction history");
            System.out.println("6. Advance market by one day");
            System.out.println("7. Portfolio performance over time");
            System.out.println("0. Save and exit");
            String choice = ask("Choose an option: ");
            if (choice == null) choice = "0";
            try {
                switch (choice) {
                    case "1": market.display(); break;
                    case "2":
                    case "3": {
                        boolean buying = choice.equals("2");
                        String sym = ask("Symbol: ");
                        Stock s = sym == null ? null : market.get(sym);
                        if (s == null) { System.out.println("Unknown symbol."); break; }
                        int qty = Integer.parseInt(ask("Quantity: "));
                        if (buying) p.buy(s, qty); else p.sell(s, qty);
                        System.out.printf("%s %d x %s @ %.2f. Cash left: %.2f%n",
                                buying ? "Bought" : "Sold", qty, s.symbol, s.price, p.cash);
                        break;
                    }
                    case "4": p.display(market); break;
                    case "5": p.showTransactions(); break;
                    case "6":
                        market.advanceDay();
                        p.snapshot(market);
                        market.display();
                        System.out.printf("Portfolio value is now %.2f%n", p.totalValue(market));
                        break;
                    case "7": p.showHistory(); break;
                    case "0":
                        save(market, p);
                        System.out.println("Goodbye!");
                        return;
                    default: System.out.println("Invalid option.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
}
