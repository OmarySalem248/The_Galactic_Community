package game.windows;

import game.engine.actions.colonyActions.AssignAction;
import game.engine.buildings.Building;
import game.engine.buildings.EmployingBuilding;
import game.engine.colonist.Colonist;
import game.engine.colonist.career.profession.ProfessionRegistry;
import game.engine.Game;
import game.engine.government.ColonyLeadership;

import javax.swing.*;
import java.awt.*;

public class ColonistsWindow extends JPanel {

    private final Game game;
    private final ColonyLeadership leadership;
    private final RelationshipPanel relPanel;
    private final AdvancedStatsPanel statsPanel;

    private final JComboBox<Colonist> colonistDropdown;
    private final JComboBox<String>   buildingDropdown;
    private final JComboBox<String>   professionDropdown;

    private final JLabel occupationLabel;
    private JTextArea inventoryArea;
    private JTextArea deliveryArea;
    private final JLabel energyLabel;
    private final JLabel hungerLabel;
    private final JLabel hpLabel;
    private final JLabel ageLabel;
    private final JLabel creditsLabel;
    private final JLabel colonistUpdate;


    private final java.util.Set<Colonist> knownColonists = new java.util.HashSet<>();
    private boolean updatingDropdown           = false;
    private boolean updatingProfessionDropdown = false;

    public ColonistsWindow(Game game, RelationshipPanel relPanel, AdvancedStatsPanel statsPanel) {
        this.game       = game;
        this.leadership = game.getColony().getLeadership();
        this.relPanel   = relPanel;
        this.statsPanel = statsPanel;

        setLayout(new GridBagLayout());
        setPreferredSize(new Dimension(320, 0));
        setBorder(BorderFactory.createTitledBorder("Colonist Stats"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 10, 5, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0.5;
        int row = 0;

        // Colonist dropdown
        colonistDropdown = new JComboBox<>();
        for (Colonist c : game.getColony().getColonists()) {
            colonistDropdown.addItem(c);
            knownColonists.add(c);
        }
        colonistDropdown.addActionListener(e -> updateColonistStats());

        // Stat labels
        Font statFont = new Font("Monospaced", Font.PLAIN, 14);
        occupationLabel = new JLabel(); occupationLabel.setFont(statFont);
        energyLabel     = new JLabel(); energyLabel.setFont(statFont);
        hungerLabel     = new JLabel(); hungerLabel.setFont(statFont);
        hpLabel         = new JLabel(); hpLabel.setFont(statFont);
        ageLabel        = new JLabel(); ageLabel.setFont(statFont);
        creditsLabel    = new JLabel(); creditsLabel.setFont(statFont);
        colonistUpdate  = new JLabel(); colonistUpdate.setFont(statFont);



        // Building + profession dropdowns
        buildingDropdown = new JComboBox<>();
        buildingDropdown.addActionListener(e -> assignColonistToBuilding());

        professionDropdown = new JComboBox<>();
        for (String profName : ProfessionRegistry.getAllNames()) professionDropdown.addItem(profName);
        professionDropdown.addActionListener(e -> { if (!updatingProfessionDropdown) changeColonistProfession(); });

        // Layout
        gbc.gridx = 0; gbc.gridy = row; add(new JLabel("Select Colonist:"), gbc);
        gbc.gridx = 1; add(colonistDropdown, gbc); row++;

        gbc.gridx = 0; gbc.gridy = row; add(new JLabel("Age:"), gbc);
        gbc.gridx = 1; add(ageLabel, gbc); row++;

        gbc.gridx = 0; gbc.gridy = row; add(new JLabel("Occupation:"), gbc);
        gbc.gridx = 1; add(occupationLabel, gbc); row++;

        gbc.gridx = 0; gbc.gridy = row; add(new JLabel("Energy:"), gbc);
        gbc.gridx = 1; add(energyLabel, gbc); row++;

        gbc.gridx = 0; gbc.gridy = row; add(new JLabel("Hunger:"), gbc);
        gbc.gridx = 1; add(hungerLabel, gbc); row++;

        gbc.gridx = 0; gbc.gridy = row; add(new JLabel("HP:"), gbc);
        gbc.gridx = 1; add(hpLabel, gbc); row++;

        gbc.gridx = 0; gbc.gridy = row; add(new JLabel("Credits:"), gbc);
        gbc.gridx = 1; add(creditsLabel, gbc); row++;

        gbc.gridx = 0; gbc.gridy = row; add(new JLabel("Assigned Building:"), gbc);
        gbc.gridx = 1; add(buildingDropdown, gbc); row++;

        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2; add(colonistUpdate, gbc); row++;

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row; add(new JLabel("Profession:"), gbc);
        gbc.gridx = 1; add(professionDropdown, gbc); row++;
        // Inventory debug
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2;
        add(new JLabel("── Inventory ──"), gbc); row++;

        inventoryArea = new JTextArea(6, 20);
        inventoryArea.setEditable(false);
        inventoryArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2;
        add(new JScrollPane(inventoryArea), gbc); row++;

        // Deliveries debug
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2;
        add(new JLabel("── Deliveries ──"), gbc); row++;

        deliveryArea = new JTextArea(4, 20);
        deliveryArea.setEditable(false);
        deliveryArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2;
        add(new JScrollPane(deliveryArea), gbc);



        updateColonistStats();
    }

    /** The Utopian picked in the colonist dropdown, or null. */
    public Colonist getSelectedColonist() { return (Colonist) colonistDropdown.getSelectedItem(); }

    /** Run {@code action} whenever another Utopian is picked. */
    public void onSelectionChanged(Runnable action) { colonistDropdown.addActionListener(e -> action.run()); }

    public void updateColonistDropdown() {
        for (Colonist c : knownColonists)
            if (!c.isAlive()) colonistDropdown.removeItem(c);
        for (Colonist c : game.getColony().getColonists()) {
            if (!knownColonists.contains(c)) {
                colonistDropdown.addItem(c);
                knownColonists.add(c);
            }
        }
    }


    public void updateColonistStats() {
        updatingDropdown = true;
        Colonist selected = (Colonist) colonistDropdown.getSelectedItem();
        if (selected != null) {
            if (leadership.getCurrentLeader() == selected) {
                occupationLabel.setText("Tribe Leader");
                professionDropdown.setEnabled(false);
            } else {
                occupationLabel.setText(selected.getOccupation());
                professionDropdown.setEnabled(true);
                updatingProfessionDropdown = true;
                professionDropdown.setSelectedItem(selected.getProfession().getName());
                updatingProfessionDropdown = false;
            }
            energyLabel.setText(String.valueOf(selected.getEnergy()));
            hungerLabel.setText(selected.getHunger() + " (" + selected.getHungerLevel() + ")");
            hpLabel.setText(String.valueOf(selected.getHealth()));
            creditsLabel.setText(String.valueOf(selected.getWallet().getBalance()));
            ageLabel.setText(selected.getAge() + " Years " + selected.getAgeMonths() + " Months");
            colonistUpdate.setText(selected.getStatus());
            relPanel.updateTable(selected);
            statsPanel.showColonist(selected);
            // Inventory
            StringBuilder inv = new StringBuilder();
            if (selected.getInventory().isEmpty()) {
                inv.append("(empty)");
            } else {
                for (var stack : selected.getInventory().getStacks()) {
                    inv.append(stack.toString()).append("\n");
                }
            }
            inventoryArea.setText(inv.toString());

            // Deliveries
            StringBuilder del = new StringBuilder();
            if (!selected.getInventory().hasDeliveries()) {
                del.append("(none)");
            } else {
                for (var delivery : selected.getInventory().getDeliveries()) {
                    del.append("→ ").append(delivery.getDestination() != null ? "assigned" : "unassigned").append("\n");
                    for (var stack : delivery.getItems()) {
                        del.append("  ").append(stack.toString()).append("\n");
                    }
                }
            }
            deliveryArea.setText(del.toString());

            buildingDropdown.removeAllItems();
            buildingDropdown.addItem("Unassigned");
            for (Building b : game.getColony().getBuildings())
                if (b instanceof EmployingBuilding) buildingDropdown.addItem(b.getName());
            buildingDropdown.setSelectedItem(
                    selected.getAssignedBuilding() != null ? selected.getAssignedBuilding().getName() : "Unassigned"
            );
        }
        updatingDropdown = false;
    }

    private void changeColonistProfession() {
        Colonist selected = (Colonist) colonistDropdown.getSelectedItem();
        if (selected == null) return;
        if (leadership.getCurrentLeader() == selected) {
            JOptionPane.showMessageDialog(this, "The Tribe Leader's role cannot be changed!", "Leader Protected", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (selected.getAge() < 16) {
            JOptionPane.showMessageDialog(this, "Child Labour Laws bro", "Too young", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String newProfessionName = (String) professionDropdown.getSelectedItem();
        if (newProfessionName == null || newProfessionName.equals(selected.getProfession().getName())) return;

        selected.setProfession(ProfessionRegistry.get(newProfessionName));
        if (selected.getAssignedBuilding() != null && !selected.getAssignedBuilding().canAssign(selected))
            selected.unassignBuilding();

        updateColonistStats();
    }

    private void assignColonistToBuilding() {
        if (updatingDropdown) return;
        Colonist selected = (Colonist) colonistDropdown.getSelectedItem();
        if (selected == null) return;

        String chosen = (String) buildingDropdown.getSelectedItem();
        EmployingBuilding building = null;
        if (!"Unassigned".equals(chosen)) {
            for (Building b : game.getColony().getBuildings()) {
                if (b instanceof EmployingBuilding e && e.getName().equals(chosen)) { building = e; break; }
            }
        }

        AssignAction action = new AssignAction(selected, building);
        if (!game.getColony().performAction(action)) {
            JOptionPane.showMessageDialog(this, "Can't assign: wrong profession, no vacancy, or not enough credits for 24 hours of their pay.", "Error", JOptionPane.ERROR_MESSAGE);
            buildingDropdown.setSelectedItem("Unassigned");
        }
        updateColonistStats();
    }



}
