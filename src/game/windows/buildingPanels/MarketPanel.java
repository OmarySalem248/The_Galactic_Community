package game.windows.buildingPanels;

import game.engine.buildings.SellOrder;
import game.engine.buildings.workplaces.Exomarket;
import game.engine.buildings.workplaces.Market;
import game.engine.colonist.Colonist;
import game.engine.economy.PriceList;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Market panel (Exomarket and Internal Markets): put goods up for sale, see open sell orders, traders, stock, prices and the sale split. */
public class MarketPanel extends BuildingStatPanel {

    // Assigned in buildContent(), which runs inside the super constructor: no field initializers
    private Market market;
    private JPanel orderList;
    private JPanel traderList;
    private JPanel invList;

    public MarketPanel(Market market) {
        super(market);
        refresh();
    }

    @Override
    protected void buildContent() {
        market = (Market) building;
        boolean exo = market instanceof Exomarket;

        add(makeHeader("Sell"));
        add(Box.createVerticalStrut(4));
        add(sellRow());

        addSection("Open sell orders");
        orderList = makeList();
        add(orderList);

        addSection("Traders");
        traderList = makeList();
        add(traderList);

        addSection("In the market");
        invList = makeList();
        add(invList);

        if (exo) {
            addSection("Prices (credits each; buyers pay +" + Exomarket.EXPORT_TAX_PCT + "% export tax)");
            add(makeRow(String.format("  %-12s %5s %6s", "", "list", "buyer")));
        } else {
            addSection("Prices (credits each, paid by Utopians)");
        }
        for (Map.Entry<Class<? extends Item>, Integer> e : PriceList.all().entrySet()) {
            String name = e.getKey().getSimpleName();
            add(makeRow(exo
                    ? String.format("  %-12s %5d %6d", name, e.getValue(), market.buyerPrice(e.getKey()))
                    : String.format("  %-12s %5d", name, e.getValue())));
        }

        addSection("Split of each sale");
        add(new SplitEditor(market.getSplit(), "Trader"));
    }

    private JPanel sellRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        List<Class<? extends Item>> items = new ArrayList<>(PriceList.all().keySet());
        JComboBox<String> item = new JComboBox<>(items.stream().map(Class::getSimpleName).toArray(String[]::new));
        JSpinner quantity = new JSpinner(new SpinnerNumberModel(10, 1, 999, 1));
        JButton sell = new JButton("Put up for sale");
        sell.addActionListener(e -> {
            market.addSellOrder(items.get(item.getSelectedIndex()), (Integer) quantity.getValue());
            refresh();
        });
        row.add(item);
        row.add(quantity);
        row.add(sell);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    @Override
    public void refresh() {
        orderList.removeAll();
        List<SellOrder> orders = market.getOrders();
        if (orders.isEmpty()) orderList.add(makeRow("  (none)"));
        for (SellOrder o : orders) {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            row.setOpaque(false);
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.add(makeRow("  " + o));
            JButton cancel = new JButton("Cancel");
            cancel.addActionListener(e -> {
                o.cancel();
                refresh();
            });
            row.add(cancel);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            orderList.add(row);
        }

        // Snapshot live lists: the clock threads mutate them while Swing reads
        List<Colonist> traders = new ArrayList<>(market.getColonists());
        traderList.removeAll();
        if (traders.isEmpty()) traderList.add(makeRow("  (none: assign a Trader to sell)"));
        for (Colonist c : traders) traderList.add(makeRow("  " + c.getName()));

        List<ItemStack> stacks = market.getInv().stacksCopy();
        invList.removeAll();
        if (stacks.isEmpty()) invList.add(makeRow("  (empty)"));
        for (ItemStack s : stacks) invList.add(makeRow("  " + s));

        revalidate();
        repaint();
    }

    private void addSection(String title) {
        add(Box.createVerticalStrut(8));
        add(makeSeparator());
        add(Box.createVerticalStrut(8));
        add(makeHeader(title));
        add(Box.createVerticalStrut(4));
    }

    private JPanel makeList() {
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);
        list.setAlignmentX(LEFT_ALIGNMENT);
        return list;
    }
}
