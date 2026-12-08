package game.windows.buildingPanels;

import game.engine.buildings.Building;
import game.engine.buildings.EmployingBuilding;
import game.engine.colonist.Colonist;
import game.engine.inventory.items.ItemStack;
import game.windows.buildingPanels.BuildingStatPanel;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Generic fallback stat panel for buildings without a dedicated subclass.
 * Shows inventory contents and assigned colonists, updated every tick.
 */
public class DefaultBuildingStatPanel extends BuildingStatPanel {

    // Assigned in buildContent(), which runs inside the super constructor —
    // so no field initialisers here, they would overwrite these afterwards.
    private JPanel invList;
    private JPanel colonistList;

    public DefaultBuildingStatPanel(Building building) {
        super(building);
        refresh(); // populate once with live data
    }

    @Override
    protected void buildContent() {
        add(makeHeader("Inventory"));
        add(Box.createVerticalStrut(4));
        invList = makeList();
        add(invList);

        if (!(building instanceof EmployingBuilding)) return; // nobody works here
        add(Box.createVerticalStrut(8));
        add(makeSeparator());
        add(Box.createVerticalStrut(8));

        add(makeHeader("Assigned Colonists"));
        add(Box.createVerticalStrut(4));
        colonistList = makeList();
        add(colonistList);
    }

    /** Rebuilds the rows from live data (previously they were only built once, when the window opened). */
    @Override
    public void refresh() {
        // Snapshot live lists — the clock threads mutate them while Swing reads
        List<ItemStack> stacks = new ArrayList<>(building.getInv().getStacks());

        invList.removeAll();
        if (stacks.isEmpty()) {
            invList.add(makeRow("  (empty)"));
        } else {
            for (ItemStack stack : stacks) invList.add(makeRow("  " + stack));
        }

        if (building instanceof EmployingBuilding employing) {
            List<Colonist> colonists = new ArrayList<>(employing.getColonists());
            colonistList.removeAll();
            if (colonists.isEmpty()) {
                colonistList.add(makeRow("  (none)"));
            } else {
                for (Colonist c : colonists) colonistList.add(makeRow("  " + c.getName()));
            }
        }

        revalidate(); // row count can change
        repaint();
    }

    private JPanel makeList() {
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);
        list.setAlignmentX(LEFT_ALIGNMENT);
        return list;
    }
}
