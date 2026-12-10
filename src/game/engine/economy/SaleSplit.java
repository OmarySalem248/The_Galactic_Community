package game.engine.economy;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * How a selling building divides each sale: a player share, a share for the colonist who sold
 * (barista, trader) and shares for any industries the player adds. Shares are whole percentages
 * summing to 100. Edited from the Swing thread, read on clock threads, hence synchronized.
 */
public class SaleSplit {

    /** One sale divided up, in whole credits. */
    public record Payout(int player, int seller, Map<Industry, Integer> industries) {}

    private int playerPct;
    private int sellerPct;
    private final EnumMap<Industry, Integer> industryPct = new EnumMap<>(Industry.class);

    public SaleSplit(int playerPct, int sellerPct, Map<Industry, Integer> industryPct) {
        if (!set(playerPct, sellerPct, industryPct)) throw new IllegalArgumentException("shares must be >= 0 and total 100");
    }

    /** Cafes: 20% player, 40% the serving barista, 40% farming. */
    public static SaleSplit cafeDefault() { return new SaleSplit(20, 40, Map.of(Industry.FARMING, 40)); }

    /** The Exomarket: 60% player, 10% the trader, 20% manufacturing, 10% mining. */
    public static SaleSplit marketDefault() {
        return new SaleSplit(60, 10, Map.of(Industry.MANUFACTURING, 20, Industry.MINING, 10));
    }

    /** Internal Markets: 20% player, 30% the trader, 30% manufacturing, 10% mining, 10% woodcutting. */
    public static SaleSplit internalMarketDefault() {
        return new SaleSplit(20, 30, Map.of(Industry.MANUFACTURING, 30, Industry.MINING, 10, Industry.WOODCUTTING, 10));
    }

    public synchronized int getPlayerPct() { return playerPct; }
    public synchronized int getSellerPct() { return sellerPct; }

    /** Industries with a share above 0. */
    public synchronized Map<Industry, Integer> getIndustryPcts() {
        return Collections.unmodifiableMap(new EnumMap<>(industryPct));
    }

    /** Replaces the shares; refused (false, nothing changed) unless all are >= 0 and they total 100. */
    public synchronized boolean set(int player, int seller, Map<Industry, Integer> industries) {
        if (player < 0 || seller < 0) return false;
        int total = player + seller;
        for (int pct : industries.values()) {
            if (pct < 0) return false;
            total += pct;
        }
        if (total != 100) return false;
        playerPct = player;
        sellerPct = seller;
        industryPct.clear();
        industries.forEach((industry, pct) -> { if (pct > 0) industryPct.put(industry, pct); });
        return true;
    }

    /** Divides {@code total} credits: seller and industry shares round down, the remainder goes to the player. */
    public synchronized Payout divide(int total) {
        int seller = total * sellerPct / 100;
        EnumMap<Industry, Integer> industries = new EnumMap<>(Industry.class);
        int given = seller;
        for (Map.Entry<Industry, Integer> e : industryPct.entrySet()) {
            int share = total * e.getValue() / 100;
            industries.put(e.getKey(), share);
            given += share;
        }
        return new Payout(total - given, seller, industries);
    }
}
