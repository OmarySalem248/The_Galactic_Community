package game.windows.buildingPanels;

import game.engine.buildings.Menu;
import game.engine.buildings.Order;
import game.engine.buildings.Restaurant;
import game.engine.colonist.Colonist;
import game.engine.inventory.items.Item;
import game.engine.inventory.items.ItemStack;
import game.engine.inventory.items.consumable.food.FoodRegistry;
import game.engine.inventory.items.consumable.food.Preparable;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Restaurant panel: inventory, staff, the editable menu (item dropdown, servings to stock for,
 * remove) and ingredient stock against its target.
 */
public class RestaurantPanel extends BuildingStatPanel {

    // Assigned in buildContent(), which runs inside the super constructor: no field initializers
    private Restaurant restaurant;
    private JPanel invList;
    private JPanel colonistList;
    private JPanel menuList;
    private JButton addButton;
    private JPanel stockList;
    private JPanel orderList;
    private List<Menu.Entry> shownEntries; // menu as the rows show it; rows are only rebuilt when it changes

    public RestaurantPanel(Restaurant restaurant) {
        super(restaurant);
        refresh();
    }

    @Override
    protected void buildContent() {
        restaurant = (Restaurant) building;

        add(makeHeader("Inventory"));
        add(Box.createVerticalStrut(4));
        invList = makeList();
        add(invList);
        addSection("Assigned Colonists");
        colonistList = makeList();
        add(colonistList);

        addSection("Menu (servings to stock for, min " + Menu.MIN_SERVINGS + "; price in credits)");
        menuList = makeList();
        add(menuList);
        addButton = new JButton("Add item");
        addButton.setAlignmentX(LEFT_ALIGNMENT);
        addButton.addActionListener(e -> {
            for (Preparable p : options()) {
                if (restaurant.getMenu().add(p)) break;
            }
            rebuildMenu();
        });
        add(addButton);

        addSection("Ingredient stock");
        stockList = makeList();
        add(stockList);

        addSection("Orders");
        orderList = makeList();
        add(orderList);

        addSection("Split of each sale");
        add(new SplitEditor(restaurant.getSplit(), "Serving barista"));
        rebuildMenu();
    }

    @Override
    public void refresh() {
        // Snapshot live lists: the clock threads mutate them while Swing reads
        List<ItemStack> stacks = new ArrayList<>(building.getInv().getStacks());
        invList.removeAll();
        if (stacks.isEmpty()) invList.add(makeRow("  (empty)"));
        for (ItemStack s : stacks) invList.add(makeRow("  " + s));

        List<Colonist> staff = new ArrayList<>(restaurant.getColonists());
        colonistList.removeAll();
        if (staff.isEmpty()) colonistList.add(makeRow("  (none)"));
        for (Colonist c : staff) colonistList.add(makeRow("  " + c.getName()));

        if (!restaurant.getMenu().entries().equals(shownEntries)) rebuildMenu();

        stockList.removeAll();
        Map<Class<? extends Item>, Integer> targets = restaurant.getMenu().ingredientTargets();
        if (targets.isEmpty()) stockList.add(makeRow("  (nothing on the menu)"));
        targets.forEach((ingredient, target) -> {
            int have = building.getInv().getByClass(ingredient).stream().mapToInt(ItemStack::getQuantity).sum();
            stockList.add(makeRow("  " + ingredient.getSimpleName() + "  " + have + " / " + target));
        });

        orderList.removeAll();
        List<Order> orders = restaurant.getOrders();
        if (orders.isEmpty()) orderList.add(makeRow("  (none)"));
        for (Order o : orders) orderList.add(makeRow("  " + o));

        revalidate();
        repaint();
    }

    private void rebuildMenu() {
        Menu menu = restaurant.getMenu();
        shownEntries = menu.entries();
        menuList.removeAll();
        if (shownEntries.isEmpty()) menuList.add(makeRow("  (empty: nothing will be served)"));
        for (Menu.Entry entry : shownEntries) menuList.add(menuRow(menu, entry));
        addButton.setEnabled(options().stream().anyMatch(p -> !menu.contains(p)));
        menuList.revalidate();
        menuList.repaint();
    }

    private JPanel menuRow(Menu menu, Menu.Entry entry) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);

        JComboBox<Preparable> item = new JComboBox<>(options().toArray(new Preparable[0]));
        for (Preparable p : options()) {
            if (p.getClass() == entry.item().getClass()) item.setSelectedItem(p);
        }
        item.addActionListener(e -> {
            menu.replace(entry.item(), (Preparable) item.getSelectedItem()); // refused if already on the menu
            rebuildMenu();
        });

        JSpinner servings = new JSpinner(new SpinnerNumberModel(entry.servings(), Menu.MIN_SERVINGS, 999, 1));
        servings.addChangeListener(e -> {
            menu.setServings(entry.item(), (Integer) servings.getValue());
            shownEntries = menu.entries(); // keep this spinner, don't rebuild under the player
        });

        JButton remove = new JButton("Remove");
        remove.addActionListener(e -> {
            menu.remove(entry.item());
            rebuildMenu();
        });

        row.add(item);
        row.add(new JLabel(entry.item().getPrice() + " cr"));
        row.add(servings);
        row.add(remove);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private List<Preparable> options() {
        return FoodRegistry.allOf(restaurant.getMenu().getKind());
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
