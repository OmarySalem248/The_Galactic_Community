package game.windows;


import game.engine.buildings.workplaces.EngineeringHub;
import game.engine.buildings.workplaces.Farm;
import game.engine.buildings.workplaces.Workshop;
import game.engine.buildings.*;
import game.engine.buildings.misc.Utopilab;
import game.engine.buildings.projects.BuildingProject;
import game.engine.Game;
import game.engine.map.tiles.Tile;
import game.engine.modes.BuildMode;
import game.engine.time.TickListener;
import game.windows.buildingPanels.BuildingStatPanel;
import game.windows.buildingPanels.DefaultBuildingStatPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

public class TileWindow {

    public TileWindow(Game game, Tile tile, GameWindow parentWindow) {
        JFrame frame = new JFrame("Tile [" + tile.col + ", " + tile.row + "]");
        frame.setLayout(new BorderLayout(8, 8));

        // Escape cancels build mode
        frame.getRootPane().registerKeyboardAction(
                e -> {
                    game.getBuildMode().exit();
                    parentWindow.updateBuildModeIndicator();
                    frame.dispose();
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
        );

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));

        JLabel coordLabel = new JLabel("Location: " + tile.col + ", " + tile.row);
        coordLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));
        infoPanel.add(coordLabel);
        if (tile.hasEnviro()) {
            JLabel enviroLabel = new JLabel(tile.getEnviro().toString());
            enviroLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));
            infoPanel.add(enviroLabel);
        }
        infoPanel.add(Box.createVerticalStrut(6));
        frame.add(infoPanel, BorderLayout.NORTH);

        BuildMode buildMode = game.getBuildMode();

        if (buildMode.isActive() && !tile.hasBuilding() && !tile.hasEnviro()) {
            // --- Build mode: show building picker ---
            frame.add(buildBuildingPicker(game, tile, frame, parentWindow), BorderLayout.CENTER);

        } else if (tile.hasBuilding()) {
            Building building = tile.getBuilding();

            // Clicking an EngineeringHub enters build mode
            if (building instanceof EngineeringHub) {
                game.getBuildMode().enter((EngineeringHub) building);
                parentWindow.updateBuildModeIndicator();
            }

            // Show WIP label if tile has an active build project
            if (tile.getBuildProject() != null && !tile.getBuildProject().isCompleted()) {
                JLabel wipLabel = new JLabel("🔨 WIP: " + tile.getBuildProject().getName());
                wipLabel.setFont(new Font("Monospaced", Font.BOLD, 13));
                wipLabel.setForeground(new Color(0xFFA500));
                wipLabel.setHorizontalAlignment(SwingConstants.CENTER);
                infoPanel.add(wipLabel);
            }

            // Show building stat panel
            BuildingStatPanel statPanel = resolveStatPanel(building, game);

            TickListener refresher = time -> SwingUtilities.invokeLater(() -> statPanel.refresh(time));
            game.getClock().addTickListener(refresher);

            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosed(WindowEvent e) {
                    game.getClock().removeTickListener(refresher);
                }
            });
            statPanel.refresh(); // fill the live lists now, so the window is sized to them
            frame.add(new JScrollPane(statPanel), BorderLayout.CENTER);

        } else {
            // Empty tile, not in build mode
            JLabel emptyLabel = new JLabel("Empty tile", SwingConstants.CENTER);
            emptyLabel.setForeground(Color.GRAY);
            frame.add(emptyLabel, BorderLayout.CENTER);
        }

        fitToContent(frame);
        frame.setVisible(true);
    }

    private static final int MIN_WIDTH = 320;
    /** Room for a vertical scrollbar when the content is taller than the screen. */
    private static final int SCROLLBAR_ROOM = 20;

    /** Size the window to show everything in it, but no bigger than the screen. */
    private static void fitToContent(JFrame frame) {
        frame.pack();
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int height = Math.min(frame.getHeight(), screen.height);
        int width = Math.max(frame.getWidth(), MIN_WIDTH);
        if (height < frame.getHeight()) width += SCROLLBAR_ROOM;
        frame.setSize(Math.min(width, screen.width), height);
        frame.setLocation(Math.max(screen.x, Math.min(frame.getX(), screen.x + screen.width - frame.getWidth())),
                Math.max(screen.y, Math.min(frame.getY(), screen.y + screen.height - frame.getHeight())));
    }

    // -------------------------------------------------------------------------
    // Building picker panel shown in build mode
    // -------------------------------------------------------------------------
    private JPanel buildBuildingPicker(Game game, Tile tile, JFrame frame, GameWindow parentWindow) {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Select Building"));

        JLabel hubLabel = new JLabel("Hub: " + game.getBuildMode().getActiveHub().getName(),
                SwingConstants.CENTER);
        hubLabel.setFont(new Font("Monospaced", Font.ITALIC, 11));
        panel.add(hubLabel, BorderLayout.NORTH);

        // One card for the category menu, plus one card per category
        CardLayout cards = new CardLayout();
        JPanel cardPanel = new JPanel(cards);
        final String MENU = "menu";

        JPanel menu = new JPanel(new GridLayout(0, 1, 4, 4));
        menu.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        cardPanel.add(menu, MENU);
        for (BuildCategory category : BuildCategory.values()) {
            List<Building> buildings = BuildableBuilding.inCategory(category);

            JButton catBtn = new JButton(category.getLabel() + "  (" + buildings.size() + ")");
            catBtn.setFont(new Font("Monospaced", Font.BOLD, 12));
            catBtn.setEnabled(!buildings.isEmpty());
            catBtn.addActionListener(e -> cards.show(cardPanel, category.name()));
            menu.add(catBtn);

            cardPanel.add(buildCategoryPanel(category, buildings, game, tile, frame, parentWindow,
                    () -> cards.show(cardPanel, MENU)), category.name());
        }
        cards.show(cardPanel, MENU);
        panel.add(cardPanel, BorderLayout.CENTER);

        JButton cancelBtn = new JButton("Cancel Build Mode [Esc]");
        cancelBtn.addActionListener(e -> {
            game.getBuildMode().exit();
            parentWindow.updateBuildModeIndicator();
            frame.dispose();
        });
        panel.add(cancelBtn, BorderLayout.SOUTH);

        return panel;
    }

    /** The buildings in one category, with a button back to the category menu. */
    private JPanel buildCategoryPanel(BuildCategory category, List<Building> buildings, Game game, Tile tile,
                                      JFrame frame, GameWindow parentWindow, Runnable back) {
        JPanel panel = new JPanel(new BorderLayout(4, 4));

        JLabel title = new JLabel(category.getLabel(), SwingConstants.CENTER);
        title.setFont(new Font("Monospaced", Font.BOLD, 12));
        panel.add(title, BorderLayout.NORTH);

        JPanel btnPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        btnPanel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        for (Building prototype : buildings) {
            JButton btn = new JButton(prototype.getType() + "  (" + costText(prototype) + ")");
            btn.setFont(new Font("Monospaced", Font.PLAIN, 11));
            btn.addActionListener(e -> createProject(prototype, game, tile, frame, parentWindow));
            btnPanel.add(btn);
        }
        panel.add(new JScrollPane(btnPanel), BorderLayout.CENTER);

        JButton backBtn = new JButton("< Back");
        backBtn.addActionListener(e -> back.run());
        panel.add(backBtn, BorderLayout.SOUTH);
        return panel;
    }

    /** What a building costs, item by item, e.g. "Wood x3, Stone x3". */
    private static String costText(Building prototype) {
        StringBuilder sb = new StringBuilder();
        for (var stack : prototype.getNeededResources().getStacks()) {
            if (stack.isEmpty()) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(stack.getItem().getName()).append(" x").append(stack.getQuantity());
        }
        return sb.length() > 0 ? sb.toString() : "Free";
    }

    private void createProject(Building prototype, Game game, Tile tile, JFrame frame, GameWindow parentWindow) {
        // Always create the project — let the hub/colony handle affordability messaging
        BuildingProject project = new BuildingProject(prototype.getType(), prototype, tile);

        if (game.getColony().addProject(project, game.getBuildMode().getActiveHub())) {
            JOptionPane.showMessageDialog(frame,
                    prototype.getType() + " project created and assigned to "
                            + game.getBuildMode().getActiveHub().getName() + ".\n"
                            + "Builders will begin collecting resources.",
                    "Project Created",
                    JOptionPane.INFORMATION_MESSAGE);
            game.getBuildMode().exit();
            parentWindow.updateBuildModeIndicator();
        } else {
            JOptionPane.showMessageDialog(frame,
                    "Broke",
                    "Broke",
                    JOptionPane.INFORMATION_MESSAGE);
        }

        parentWindow.repaintMap();
        frame.dispose();
    }

    // -------------------------------------------------------------------------
    // Resolve which stat panel to show for a given building
    // -------------------------------------------------------------------------
    private BuildingStatPanel resolveStatPanel(Building building, Game game) {
        // Panels that need the game go here; the rest come from the building itself
        if (building instanceof Utopilab lab) return lab.getPanel(game);
        if (building instanceof Workshop workshop) return workshop.getPanel(game);
        return building.getPanel();
    }

}