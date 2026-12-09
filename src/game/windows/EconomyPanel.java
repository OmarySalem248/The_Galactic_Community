package game.windows;

import game.engine.Game;
import game.engine.colonist.career.profession.Profession;
import game.engine.colonist.career.profession.ProfessionRegistry;
import game.engine.economy.Industry;
import game.engine.economy.Treasury;

import javax.swing.*;
import java.awt.*;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * "Economy" view: the player's credits, each industry's wage budget (with a one-way transfer from
 * the player's pool), the hourly wage per profession and the latest transactions.
 * Refreshed from a clock tick listener on the Swing thread.
 */
public class EconomyPanel extends JPanel {

    private static final Font ROW_FONT = new Font("Monospaced", Font.PLAIN, 12);
    private static final Font HEAD_FONT = new Font("Monospaced", Font.BOLD, 12);

    private final Treasury treasury;
    private final JLabel pool = new JLabel(" ");
    private final Map<Industry, JLabel> budgets = new EnumMap<>(Industry.class);
    private final JTextArea log = new JTextArea(12, 50);

    public EconomyPanel(Game game) {
        this.treasury = game.getColony().getTreasury();
        setLayout(new BorderLayout());

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        pool.setFont(new Font("Monospaced", Font.BOLD, 14));
        pool.setAlignmentX(LEFT_ALIGNMENT);
        content.add(pool);
        content.add(Box.createVerticalStrut(10));

        content.add(header("Industry budgets (only pay that industry's wages)"));
        for (Industry industry : Industry.values()) content.add(industryRow(industry));
        content.add(Box.createVerticalStrut(10));

        content.add(header("Hourly wage per profession (credits)"));
        List<Profession> professions = ProfessionRegistry.getAllProfessions().stream()
                .filter(p -> p.getWorkAction() != null)
                .sorted(Comparator.comparing(Profession::getName))
                .toList();
        for (Profession p : professions) content.add(wageRow(p));
        content.add(Box.createVerticalStrut(10));

        content.add(header("Recent transactions"));
        log.setEditable(false);
        log.setFont(ROW_FONT);
        JScrollPane scroll = new JScrollPane(log);
        scroll.setAlignmentX(LEFT_ALIGNMENT);
        content.add(scroll);

        add(new JScrollPane(content), BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        pool.setText("Player credits: " + treasury.getPlayerPool());
        budgets.forEach((industry, label) -> label.setText(String.format("%-12s %6d", industry, treasury.getBudget(industry))));
        String text = String.join("\n", treasury.recent());
        if (!text.equals(log.getText())) log.setText(text);
    }

    private JPanel industryRow(Industry industry) {
        JPanel row = row();
        JLabel budget = new JLabel(" ");
        budget.setFont(ROW_FONT);
        budgets.put(industry, budget);
        JSpinner amount = new JSpinner(new SpinnerNumberModel(50, 1, 1_000_000, 10));
        JButton transfer = new JButton("Transfer from player");
        transfer.addActionListener(e -> {
            if (!treasury.transferToIndustry(industry, (Integer) amount.getValue())) {
                JOptionPane.showMessageDialog(this, "Not enough player credits.", "Transfer", JOptionPane.WARNING_MESSAGE);
            }
            refresh();
        });
        row.add(budget);
        row.add(amount);
        row.add(transfer);
        return fit(row);
    }

    private JPanel wageRow(Profession profession) {
        JPanel row = row();
        JLabel name = new JLabel(String.format("%-12s", profession.getName()));
        name.setFont(ROW_FONT);
        JSpinner wage = new JSpinner(new SpinnerNumberModel(treasury.getWage(profession), 0, 10_000, 1));
        wage.addChangeListener(e -> treasury.setWage(profession, (Integer) wage.getValue()));
        Industry industry = profession.getIndustry();
        JLabel source = new JLabel(industry == null ? "paid by the player" : "paid by " + industry + ", then the player");
        source.setFont(ROW_FONT);
        row.add(name);
        row.add(wage);
        row.add(source);
        return fit(row);
    }

    private static JLabel header(String text) {
        JLabel h = new JLabel(text);
        h.setFont(HEAD_FONT);
        h.setAlignmentX(LEFT_ALIGNMENT);
        return h;
    }

    private static JPanel row() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        row.setAlignmentX(LEFT_ALIGNMENT);
        return row;
    }

    private static JPanel fit(JPanel row) {
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }
}
