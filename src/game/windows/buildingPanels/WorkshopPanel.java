package game.windows.buildingPanels;

import game.engine.buildings.workplaces.Workshop;
import game.engine.colonist.Colonist;
import game.engine.crafting.CraftOrder;
import game.engine.crafting.Recipe;
import game.engine.event.GameEventBus;
import game.engine.inventory.items.ItemStack;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Workshop panel (Factory, Crafts Area): place work orders (each asks the nearest Engineering Hub for
 * an engineer), see open orders, the engineers working here, stock and recipes.
 */
public class WorkshopPanel extends BuildingStatPanel {

    // Assigned in buildContent(), which runs inside the super constructor: no field initializers
    private Workshop workshop;
    private JPanel orderList;
    private JPanel staffList;
    private JPanel invList;

    private GameEventBus bus; // set after buildContent(); only read when an order is placed

    public WorkshopPanel(Workshop workshop, GameEventBus bus) {
        super(workshop);
        this.bus = bus;
        refresh();
    }

    @Override
    protected void buildContent() {
        workshop = (Workshop) building;

        add(makeHeader("Make"));
        add(Box.createVerticalStrut(4));
        add(orderRow());

        addSection("Open work orders");
        orderList = makeList();
        add(orderList);

        addSection("Engineers here");
        staffList = makeList();
        add(staffList);

        addSection("In the workshop");
        invList = makeList();
        add(invList);

        addSection("Recipes (one unit each)");
        for (Recipe r : workshop.getRecipes()) {
            add(makeRow("  " + r.getName() + ": " + inputsText(r) + ", " + workshop.craftTicks(r) + " ticks"));
        }
    }

    private static String inputsText(Recipe r) {
        StringBuilder sb = new StringBuilder();
        r.inputs().forEach((cls, n) -> sb.append(sb.isEmpty() ? "" : ", ").append(n).append(' ').append(cls.getSimpleName()));
        return sb.toString();
    }

    private JPanel orderRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        List<Recipe> recipes = workshop.getRecipes();
        JComboBox<String> recipe = new JComboBox<>(recipes.stream().map(Recipe::getName).toArray(String[]::new));
        JSpinner quantity = new JSpinner(new SpinnerNumberModel(10, 1, 999, 1));
        JButton make = new JButton("Place order");
        make.addActionListener(e -> {
            workshop.addOrder(recipes.get(recipe.getSelectedIndex()), (Integer) quantity.getValue(), bus);
            refresh();
        });
        row.add(recipe);
        row.add(quantity);
        row.add(make);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    @Override
    public void refresh() {
        orderList.removeAll();
        List<CraftOrder> orders = workshop.getOrders();
        if (orders.isEmpty()) orderList.add(makeRow("  (none)"));
        for (CraftOrder o : orders) {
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

        List<Colonist> staff = workshop.getEngineers(); // a snapshot
        staffList.removeAll();
        if (staff.isEmpty()) {
            staffList.add(makeRow(orders.isEmpty() ? "  (none)" : "  (none yet: an engineer from the nearest hub will come)"));
        }
        for (Colonist c : staff) staffList.add(makeRow("  " + c.getName()));

        List<ItemStack> stacks = workshop.getInv().stacksCopy();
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
