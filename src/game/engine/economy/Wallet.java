package game.engine.economy;

import java.util.List;

/** A colonist's own credits. Paid into from the clock thread (wages) and other colonists' threads (sales), so synchronized. */
public class Wallet {

    public static final int STARTING_CREDITS = 100;

    private int balance;
    private final Ledger ledger = new Ledger();

    public Wallet() { this(STARTING_CREDITS); }

    public Wallet(int balance) { this.balance = balance; }

    public synchronized int getBalance() { return balance; }

    public synchronized void add(int amount, String reason) {
        if (amount <= 0) return;
        balance += amount;
        ledger.add("+" + amount + "  " + reason);
    }

    /** Takes {@code amount} if there's enough; false (and nothing taken) otherwise. */
    public synchronized boolean trySpend(int amount, String reason) {
        if (amount < 0 || amount > balance) return false;
        if (amount == 0) return true;
        balance -= amount;
        ledger.add("-" + amount + "  " + reason);
        return true;
    }

    /** Recent income and spending, newest first. */
    public synchronized List<String> recent() { return ledger.newestFirst(); }
}
