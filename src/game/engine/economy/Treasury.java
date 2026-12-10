package game.engine.economy;

import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.Profession;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The colony's money: the player's pool, each industry's wage budget and the hourly wage per profession.
 * The player spends from the pool; industry credits only ever leave as wages for that industry's workers.
 * Paid into from the clock thread (wages) and colonists' threads (sales), so synchronized.
 */
public class Treasury {

    public static final int STARTING_CREDITS = 1000;
    public static final int DEFAULT_WAGE = 5;

    private int playerPool;
    private final EnumMap<Industry, Integer> budgets = new EnumMap<>(Industry.class);
    private final Map<String, Integer> wages = new HashMap<>(); // profession name -> credits per hour
    private final Ledger ledger = new Ledger();

    public Treasury() { this(STARTING_CREDITS); }

    public Treasury(int playerPool) {
        this.playerPool = playerPool;
        for (Industry i : Industry.values()) budgets.put(i, 0);
    }

    public synchronized int getPlayerPool() { return playerPool; }

    public synchronized int getBudget(Industry industry) { return budgets.get(industry); }

    /** Recent transactions, newest first. */
    public synchronized List<String> recent() { return ledger.newestFirst(); }

    // ----- Wages -----

    /** The base hourly wage for {@code profession}; Unemployed always 0. */
    public synchronized int getWage(Profession profession) {
        if (profession == null || profession.getWorkAction() == null) return 0;
        return wages.getOrDefault(profession.getName(), DEFAULT_WAGE);
    }

    public synchronized void setWage(Profession profession, int perHour) {
        wages.put(profession.getName(), Math.max(0, perHour));
    }

    /** What {@code c} earns per hour: the base wage times their career's pay multiplier (raises scale with the base). */
    public int hourlyPay(Colonist c) {
        return (int) Math.round(getWage(c.getProfession()) * c.getCareer().getPayMultiplier());
    }

    /** Whether the industry budget and player pool together can pay {@code c} for {@code hours} hours. */
    public synchronized boolean canCover(Colonist c, int hours) {
        return available(c.getProfession().getIndustry()) >= (long) hourlyPay(c) * hours;
    }

    /**
     * Pays {@code amount} into {@code c}'s wallet: from their industry's budget first, the player pool for the rest.
     * False (nothing paid) if the two together are short. Not logged one by one: {@link Payroll} logs each hour's total.
     */
    public synchronized boolean payWage(Colonist c, int amount) {
        Industry industry = c.getProfession().getIndustry();
        if (available(industry) < amount) return false;
        int fromIndustry = industry == null ? 0 : Math.min(amount, budgets.get(industry));
        if (industry != null) budgets.merge(industry, -fromIndustry, Integer::sum);
        playerPool -= amount - fromIndustry;
        c.getWallet().add(amount, "wage");
        return true;
    }

    private int available(Industry industry) {
        return playerPool + (industry == null ? 0 : budgets.get(industry));
    }

    /** Adds a line to the transaction log. */
    public synchronized void note(String line) { ledger.add(line); }

    // ----- Player pool -----

    /** One-way: moves player credits into an industry's budget. False if the pool is short. */
    public synchronized boolean transferToIndustry(Industry industry, int amount) {
        if (amount <= 0 || amount > playerPool) return false;
        playerPool -= amount;
        budgets.merge(industry, amount, Integer::sum);
        ledger.add("-" + amount + "  transfer to " + industry);
        return true;
    }

    /** The player spends {@code amount} from the pool on {@code what}. False (nothing taken) if the pool is short. */
    public synchronized boolean spend(int amount, String what) {
        if (amount < 0 || amount > playerPool) return false;
        playerPool -= amount;
        ledger.add("-" + amount + "  " + what);
        return true;
    }

    // ----- Sales -----

    /**
     * Divides a sale of {@code total} credits by {@code split}: the player's share to the pool, the
     * seller's to their wallet (to the pool if there's no seller), industry shares to their budgets.
     */
    public void applySale(int total, SaleSplit split, Colonist seller, String what) {
        if (total <= 0) return;
        SaleSplit.Payout payout = split.divide(total);
        int sellerShare = seller == null ? 0 : payout.seller();
        synchronized (this) {
            playerPool += payout.player() + (payout.seller() - sellerShare);
            payout.industries().forEach((industry, share) -> budgets.merge(industry, share, Integer::sum));
            StringBuilder line = new StringBuilder("+" + total + "  " + what + ": player " + (total - sellerShare
                    - payout.industries().values().stream().mapToInt(Integer::intValue).sum()));
            if (sellerShare > 0) line.append(", ").append(seller.getName()).append(" ").append(sellerShare);
            payout.industries().forEach((industry, share) -> line.append(", ").append(industry).append(" ").append(share));
            ledger.add(line.toString());
        }
        if (seller != null) seller.getWallet().add(sellerShare, "share of " + what);
    }
}
