package game.windows.buildingPanels;

import game.engine.economy.Industry;
import game.engine.economy.SaleSplit;

import javax.swing.*;
import java.awt.*;
import java.util.EnumMap;
import java.util.Map;

/**
 * Edits a selling building's {@link SaleSplit}: player, seller and per-industry percentages.
 * An industry at 0% isn't in the split; raise it to add that industry. Saved only when they total 100.
 */
public class SplitEditor extends JPanel {

    private static final Font FONT = new Font("Monospaced", Font.PLAIN, 11);

    private final SaleSplit split;
    private final JSpinner player;
    private final JSpinner seller;
    private final Map<Industry, JSpinner> industries = new EnumMap<>(Industry.class);
    private final JLabel status = new JLabel(" ");

    /** @param sellerLabel who the seller is here, e.g. "Barista" */
    public SplitEditor(SaleSplit split, String sellerLabel) {
        this.split = split;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);
        setAlignmentX(LEFT_ALIGNMENT);

        player = spinner(split.getPlayerPct());
        seller = spinner(split.getSellerPct());
        add(row("Player", player));
        add(row(sellerLabel, seller));
        Map<Industry, Integer> current = split.getIndustryPcts();
        for (Industry industry : Industry.values()) {
            JSpinner s = spinner(current.getOrDefault(industry, 0));
            industries.put(industry, s);
            add(row(industry + " industry", s));
        }

        JButton save = new JButton("Save split");
        save.addActionListener(e -> save());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        buttons.add(save);
        status.setFont(FONT);
        buttons.add(status);
        buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, buttons.getPreferredSize().height));
        add(buttons);
        updateTotal();
    }

    private void save() {
        Map<Industry, Integer> pcts = new EnumMap<>(Industry.class);
        industries.forEach((industry, s) -> pcts.put(industry, (Integer) s.getValue()));
        boolean ok = split.set((Integer) player.getValue(), (Integer) seller.getValue(), pcts);
        status.setText(ok ? "Saved" : "Shares must total 100%");
    }

    private int total() {
        int t = (Integer) player.getValue() + (Integer) seller.getValue();
        for (JSpinner s : industries.values()) t += (Integer) s.getValue();
        return t;
    }

    private void updateTotal() {
        status.setText("Total " + total() + "%");
    }

    private JSpinner spinner(int value) {
        JSpinner s = new JSpinner(new SpinnerNumberModel(value, 0, 100, 5));
        s.addChangeListener(e -> { if (industries.size() == Industry.values().length) updateTotal(); });
        return s;
    }

    private static JPanel row(String label, JSpinner spinner) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        JLabel l = new JLabel(String.format("%-22s", label));
        l.setFont(FONT);
        row.add(l);
        row.add(spinner);
        row.add(new JLabel("%"));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }
}
