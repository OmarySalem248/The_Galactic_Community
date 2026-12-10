package game.windows.buildingPanels;

import game.engine.buildings.projects.BuildingProject;
import game.engine.buildings.projects.Progress;
import game.engine.buildings.workplaces.EngineeringHub;
import game.engine.colonist.Colonist;
import game.engine.engineering.Discipline;
import game.engine.engineering.WorkshopTask;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;

/** Engineering Hub panel: its engineers and its three queues (building projects, smelting, crafting). */
public class EngineeringHubPanel extends BuildingStatPanel {

    // Assigned in buildContent(), which runs inside the super constructor: no field initializers
    private EngineeringHub hub;
    private JPanel staffList;
    private JPanel buildList;
    private JPanel smeltList;
    private JPanel craftList;

    public EngineeringHubPanel(EngineeringHub hub) {
        super(hub);
        refresh();
    }

    @Override
    protected void buildContent() {
        hub = (EngineeringHub) building;
        add(makeHeader("Engineers"));
        add(Box.createVerticalStrut(4));
        staffList = makeList();
        add(staffList);

        buildList = section("Building projects");
        smeltList = section("Smelting orders");
        craftList = section("Crafting orders");
    }

    @Override
    public void refresh() {
        // Snapshot live lists: the clock threads mutate them while Swing reads
        List<Colonist> staff = new ArrayList<>(hub.getColonists());
        staffList.removeAll();
        if (staff.isEmpty()) staffList.add(makeRow("  (none: assign engineers here)"));
        for (Colonist c : staff) staffList.add(makeRow("  " + c.getName()));

        buildList.removeAll();
        boolean any = false;
        for (Progress p : List.of(Progress.COLLECTING, Progress.RECRUITING, Progress.BUILDING)) {
            for (BuildingProject project : hub.getProjects(p)) {
                String stage = p == Progress.BUILDING ? "building " + project.getWorkProgress() + "%" : p.name().toLowerCase();
                buildList.add(makeRow("  " + project.getName() + ": " + stage));
                any = true;
            }
        }
        if (!any) buildList.add(makeRow("  (none)"));

        fillTasks(smeltList, hub.getWorkshopTasks(Discipline.SMELT));
        fillTasks(craftList, hub.getWorkshopTasks(Discipline.CRAFT));

        revalidate();
        repaint();
    }

    private void fillTasks(JPanel list, List<WorkshopTask> tasks) {
        list.removeAll();
        if (tasks.isEmpty()) list.add(makeRow("  (none)"));
        for (WorkshopTask t : tasks) {
            Colonist on = t.getClaimedBy();
            list.add(makeRow("  " + t + (on != null ? " (" + on.getName() + ")" : "")));
        }
    }

    private JPanel section(String title) {
        add(Box.createVerticalStrut(8));
        add(makeSeparator());
        add(Box.createVerticalStrut(8));
        add(makeHeader(title));
        add(Box.createVerticalStrut(4));
        JPanel list = makeList();
        add(list);
        return list;
    }

    private JPanel makeList() {
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);
        list.setAlignmentX(LEFT_ALIGNMENT);
        return list;
    }
}
