package Game.Windows.BuildingPanels;

import Game.Engine.Buildings.LumberMill;
import Game.Engine.Colonist.Colonist;
import Game.Engine.Inventory.Items.ItemStack;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

/** Lumber mill stats: the forest's standing trees and regrowth, the cut wood, and the woodcutters. */
public class LumberMillPanel extends BuildingStatPanel {

    // Assigned in buildContent(), which runs inside the super constructor —
    // so no field initialisers here, they would overwrite these afterwards.
    private JLabel treesRow;
    private JLabel regrowRow;
    private JPanel invList;
    private JPanel colonistList;

    public LumberMillPanel(LumberMill mill) {
        super(mill);
        refresh(); // populate once with live data
    }

    @Override
    protected void buildContent() {
        add(makeHeader("Forest"));
        add(Box.createVerticalStrut(4));
        treesRow = makeRow("  Trees: -");
        add(treesRow);
        regrowRow = makeRow("  Next tree: -");
        add(regrowRow);

        add(Box.createVerticalStrut(8));
        add(makeSeparator());
        add(Box.createVerticalStrut(8));

        add(makeHeader("Inventory"));
        add(Box.createVerticalStrut(4));
        invList = makeList();
        add(invList);

        add(Box.createVerticalStrut(8));
        add(makeSeparator());
        add(Box.createVerticalStrut(8));

        add(makeHeader("Woodcutters"));
        add(Box.createVerticalStrut(4));
        colonistList = makeList();
        add(colonistList);
    }

    @Override
    public void refresh() {
        LumberMill mill = (LumberMill) building;

        if (getGameTime() != null) {
            int now = getGameTime().tick();
            int free = mill.getFreeTrees(now);
            treesRow.setText("  Trees: " + mill.getTrees() + "/" + LumberMill.MAX_TREES
                    + " (" + (mill.getTrees() - free) + " being chopped)");
            int wait = mill.ticksUntilRegrow(now);
            regrowRow.setText(wait == 0 ? "  Forest fully grown" : "  Next tree in " + wait + " min");
        } else {
            treesRow.setText("  Trees: " + mill.getTrees() + "/" + LumberMill.MAX_TREES);
        }

        // Snapshot live lists — the clock threads mutate them while Swing reads
        List<ItemStack> stacks = new ArrayList<>(mill.getInv().getStacks());
        List<Colonist> colonists = new ArrayList<>(mill.getColonists());

        invList.removeAll();
        if (stacks.isEmpty()) {
            invList.add(makeRow("  (empty)"));
        } else {
            for (ItemStack stack : stacks) invList.add(makeRow("  " + stack));
        }

        colonistList.removeAll();
        if (colonists.isEmpty()) {
            colonistList.add(makeRow("  (none)"));
        } else {
            for (Colonist c : colonists) colonistList.add(makeRow("  " + c.getName()));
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
