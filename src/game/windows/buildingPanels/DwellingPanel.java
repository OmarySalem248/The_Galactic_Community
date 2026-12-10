package game.windows.buildingPanels;

import game.engine.buildings.Dwelling;
import game.engine.colonist.Colonist;
import game.engine.colonist.desires.FurnishHomeDesire;
import game.engine.inventory.items.ItemStack;
import game.engine.inventory.items.ItemType;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

/** House panel: residents, the furniture placed in it (against what the home wants) and anything else kept there. */
public class DwellingPanel extends BuildingStatPanel {

    // Assigned in buildContent(), which runs inside the super constructor: no field initializers
    private Dwelling home;
    private JPanel residentList;
    private JPanel furnitureList;
    private JPanel otherList;

    public DwellingPanel(Dwelling home) {
        super(home);
        refresh();
    }

    @Override
    protected void buildContent() {
        home = (Dwelling) building;
        add(makeHeader("Residents"));
        add(Box.createVerticalStrut(4));
        residentList = makeList();
        add(residentList);

        addSection("Furniture");
        furnitureList = makeList();
        add(furnitureList);

        addSection("Other belongings");
        otherList = makeList();
        add(otherList);
    }

    @Override
    public void refresh() {
        List<Colonist> residents = home.getResidents();
        residentList.removeAll();
        if (residents.isEmpty()) residentList.add(makeRow("  (nobody lives here)"));
        for (Colonist c : residents) residentList.add(makeRow("  " + c.getName()));

        // Snapshot: the clock threads add furniture while Swing reads
        List<ItemStack> stacks = home.getInv().stacksCopy();
        furnitureList.removeAll();
        for (FurnishHomeDesire.Want want : FurnishHomeDesire.HOME_WANTS) {
            int have = stacks.stream().filter(s -> s.getItem().getClass() == want.piece())
                    .mapToInt(ItemStack::getQuantity).sum();
            int wanted = want.wanted(residents.size());
            furnitureList.add(makeRow(String.format("  %-14s %d / %d wanted", want.make().get().getName(), have, wanted)));
        }
        for (ItemStack s : stacks) {
            boolean wantedKind = FurnishHomeDesire.HOME_WANTS.stream().anyMatch(w -> w.piece() == s.getItem().getClass());
            if (s.getItem().getType() == ItemType.FURNITURE && !wantedKind) furnitureList.add(makeRow("  " + s));
        }

        otherList.removeAll();
        List<ItemStack> other = new ArrayList<>();
        for (ItemStack s : stacks) if (s.getItem().getType() != ItemType.FURNITURE) other.add(s);
        if (other.isEmpty()) otherList.add(makeRow("  (none)"));
        for (ItemStack s : other) otherList.add(makeRow("  " + s));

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
