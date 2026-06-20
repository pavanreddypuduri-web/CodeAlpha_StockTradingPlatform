import java.util.*;
import java.io.*;
import java.text.SimpleDateFormat;

// ─────────────────────────────────────────────
//  STOCK MODEL
// ─────────────────────────────────────────────
class Stock {
    private String symbol;
    private String name;
    private double price;

    public Stock(String symbol, String name, double price) {
        this.symbol = symbol;
        this.name   = name;
        this.price  = price;
    }

    public String getSymbol() { return symbol; }
    public String getName()   { return name;   }
    public double getPrice()  { return price;  }

    public void setPrice(double price) { this.price = price; }

    // Simulate a small random fluctuation each time
    public void fluctuate() {
        double change = (Math.random() * 10) - 5; // -5 to +5
        price = Math.max(1, price + change);
        price = Math.round(price * 100.0) / 100.0;
    }

    @Override
    public String toString() {
        return String.format("%-6s | %-20s | ₹%10.2f", symbol, name, price);
    }
}

// ─────────────────────────────────────────────
//  TRANSACTION MODEL
// ─────────────────────────────────────────────
class Transaction {
    private String type;        // BUY / SELL
    private String symbol;
    private int    quantity;
    private double pricePerUnit;
    private String date;

    public Transaction(String type, String symbol, int quantity, double pricePerUnit) {
        this.type         = type;
        this.symbol       = symbol;
        this.quantity     = quantity;
        this.pricePerUnit = pricePerUnit;
        this.date         = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss").format(new Date());
    }

    public double getTotal()    { return quantity * pricePerUnit; }
    public String getSymbol()   { return symbol; }
    public int    getQuantity() { return quantity; }
    public String getType()     { return type; }

    @Override
    public String toString() {
        return String.format("[%s] %-4s %-6s x%3d @ ₹%8.2f  Total: ₹%10.2f",
                date, type, symbol, quantity, pricePerUnit, getTotal());
    }
}

// ─────────────────────────────────────────────
//  PORTFOLIO MODEL
// ─────────────────────────────────────────────
class Portfolio {
    private Map<String, Integer> holdings = new HashMap<>();  // symbol -> qty

    public void addHolding(String symbol, int qty) {
        holdings.put(symbol, holdings.getOrDefault(symbol, 0) + qty);
    }

    public boolean removeHolding(String symbol, int qty) {
        int current = holdings.getOrDefault(symbol, 0);
        if (current < qty) return false;
        if (current == qty) holdings.remove(symbol);
        else holdings.put(symbol, current - qty);
        return true;
    }

    public int getQuantity(String symbol) {
        return holdings.getOrDefault(symbol, 0);
    }

    public Map<String, Integer> getHoldings() { return holdings; }

    public double getCurrentValue(Map<String, Stock> market) {
        double total = 0;
        for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
            Stock s = market.get(entry.getKey());
            if (s != null) total += s.getPrice() * entry.getValue();
        }
        return total;
    }
}

// ─────────────────────────────────────────────
//  USER MODEL
// ─────────────────────────────────────────────
class User {
    private String    name;
    private double    balance;
    private Portfolio portfolio;
    private List<Transaction> history;

    public User(String name, double initialBalance) {
        this.name      = name;
        this.balance   = initialBalance;
        this.portfolio = new Portfolio();
        this.history   = new ArrayList<>();
    }

    public String    getName()     { return name;      }
    public double    getBalance()  { return balance;   }
    public Portfolio getPortfolio(){ return portfolio; }
    public List<Transaction> getHistory() { return history; }

    public boolean buy(Stock stock, int qty) {
        double cost = stock.getPrice() * qty;
        if (cost > balance) return false;
        balance -= cost;
        portfolio.addHolding(stock.getSymbol(), qty);
        history.add(new Transaction("BUY", stock.getSymbol(), qty, stock.getPrice()));
        return true;
    }

    public boolean sell(Stock stock, int qty) {
        if (!portfolio.removeHolding(stock.getSymbol(), qty)) return false;
        double earned = stock.getPrice() * qty;
        balance += earned;
        history.add(new Transaction("SELL", stock.getSymbol(), qty, stock.getPrice()));
        return true;
    }

    public void saveToFile() {
        try (PrintWriter pw = new PrintWriter(new FileWriter("portfolio_" + name + ".txt"))) {
            pw.println("=== Portfolio Report for " + name + " ===");
            pw.println("Balance: ₹" + String.format("%.2f", balance));
            pw.println("\n--- Transaction History ---");
            for (Transaction t : history) pw.println(t);
        } catch (IOException e) {
            System.out.println("Could not save file: " + e.getMessage());
        }
    }
}

// ─────────────────────────────────────────────
//  MAIN APPLICATION
// ─────────────────────────────────────────────
public class StockTradingPlatform {

    private static Map<String, Stock> market = new LinkedHashMap<>();
    private static User user;
    private static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        initMarket();
        setup();

        boolean running = true;
        while (running) {
            fluctuateMarket();
            printMenu();
            int choice = readInt("Enter choice: ");
            switch (choice) {
                case 1: viewMarket();    break;
                case 2: buyStock();      break;
                case 3: sellStock();     break;
                case 4: viewPortfolio(); break;
                case 5: viewHistory();   break;
                case 6:
                    user.saveToFile();
                    System.out.println("Portfolio saved to file. Goodbye, " + user.getName() + "!");
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Try again.");
            }
        }
    }

    // ── Initialise market with sample stocks ──
    private static void initMarket() {
        market.put("TCS",    new Stock("TCS",    "Tata Consultancy Svc", 3800.00));
        market.put("INFY",   new Stock("INFY",   "Infosys Ltd",          1550.00));
        market.put("RELIANCE",new Stock("RELIANCE","Reliance Industries",2950.00));
        market.put("WIPRO",  new Stock("WIPRO",  "Wipro Ltd",             450.00));
        market.put("HDFC",   new Stock("HDFC",   "HDFC Bank Ltd",        1680.00));
        market.put("SBIN",   new Stock("SBIN",   "State Bank of India",   830.00));
    }

    // ── Slight price fluctuation every menu cycle ──
    private static void fluctuateMarket() {
        for (Stock s : market.values()) s.fluctuate();
    }

    // ── Prompt user for their name ──
    private static void setup() {
        System.out.println("╔══════════════════════════════════╗");
        System.out.println("║    STOCK TRADING PLATFORM v1.0   ║");
        System.out.println("╚══════════════════════════════════╝");
        System.out.print("Enter your name: ");
        String name = sc.nextLine().trim();
        user = new User(name.isEmpty() ? "Trader" : name, 100000.00);
        System.out.println("\nWelcome, " + user.getName() + "! Starting balance: ₹1,00,000.00\n");
    }

    private static void printMenu() {
        System.out.println("\n══════════ MAIN MENU ══════════");
        System.out.println(" 1. View Market");
        System.out.println(" 2. Buy Stock");
        System.out.println(" 3. Sell Stock");
        System.out.println(" 4. View Portfolio");
        System.out.println(" 5. Transaction History");
        System.out.println(" 6. Save & Exit");
        System.out.println("═══════════════════════════════");
    }

    private static void viewMarket() {
        System.out.println("\n─────── LIVE MARKET ───────");
        System.out.printf("%-6s | %-20s | %s%n", "SYMBOL", "NAME", "PRICE");
        System.out.println("-".repeat(45));
        for (Stock s : market.values()) System.out.println(s);
    }

    private static void buyStock() {
        viewMarket();
        System.out.print("\nEnter stock symbol to BUY: ");
        String sym = sc.nextLine().toUpperCase().trim();
        Stock stock = market.get(sym);
        if (stock == null) { System.out.println("Invalid symbol."); return; }

        int qty = readInt("Enter quantity: ");
        if (qty <= 0) { System.out.println("Quantity must be positive."); return; }

        if (user.buy(stock, qty)) {
            System.out.printf("✔ Bought %d x %s @ ₹%.2f. Remaining balance: ₹%.2f%n",
                    qty, sym, stock.getPrice(), user.getBalance());
        } else {
            System.out.printf("✘ Insufficient balance! Need ₹%.2f, have ₹%.2f%n",
                    stock.getPrice() * qty, user.getBalance());
        }
    }

    private static void sellStock() {
        Portfolio p = user.getPortfolio();
        if (p.getHoldings().isEmpty()) {
            System.out.println("You have no stocks to sell.");
            return;
        }
        System.out.println("\n─── YOUR HOLDINGS ───");
        for (Map.Entry<String, Integer> e : p.getHoldings().entrySet()) {
            Stock s = market.get(e.getKey());
            System.out.printf("%-10s x%3d  Current Price: ₹%.2f%n",
                    e.getKey(), e.getValue(), s != null ? s.getPrice() : 0);
        }
        System.out.print("\nEnter stock symbol to SELL: ");
        String sym = sc.nextLine().toUpperCase().trim();
        Stock stock = market.get(sym);
        if (stock == null) { System.out.println("Invalid symbol."); return; }

        int qty = readInt("Enter quantity: ");
        if (qty <= 0) { System.out.println("Quantity must be positive."); return; }

        if (user.sell(stock, qty)) {
            System.out.printf("✔ Sold %d x %s @ ₹%.2f. New balance: ₹%.2f%n",
                    qty, sym, stock.getPrice(), user.getBalance());
        } else {
            System.out.printf("✘ You only hold %d units of %s.%n", p.getQuantity(sym), sym);
        }
    }

    private static void viewPortfolio() {
        Portfolio p = user.getPortfolio();
        System.out.println("\n═══ PORTFOLIO — " + user.getName() + " ═══");
        System.out.printf("Cash Balance : ₹%.2f%n", user.getBalance());

        if (p.getHoldings().isEmpty()) {
            System.out.println("No stock holdings.");
        } else {
            double stockValue = p.getCurrentValue(market);
            System.out.printf("Stock Value  : ₹%.2f%n", stockValue);
            System.out.printf("Total Net Worth: ₹%.2f%n", user.getBalance() + stockValue);
            System.out.println("\n─── Holdings ───");
            for (Map.Entry<String, Integer> e : p.getHoldings().entrySet()) {
                Stock s = market.get(e.getKey());
                double val = s != null ? s.getPrice() * e.getValue() : 0;
                System.out.printf("%-10s x%3d  @ ₹%.2f  =  ₹%.2f%n",
                        e.getKey(), e.getValue(), s != null ? s.getPrice() : 0, val);
            }
        }
    }

    private static void viewHistory() {
        List<Transaction> history = user.getHistory();
        if (history.isEmpty()) { System.out.println("No transactions yet."); return; }
        System.out.println("\n─── TRANSACTION HISTORY ───");
        for (Transaction t : history) System.out.println(t);
    }

    // ── Safe integer input ──
    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int val = Integer.parseInt(sc.nextLine().trim());
                return val;
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
}
