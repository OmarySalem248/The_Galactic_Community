package Game.Windows;

import Game.Engine.Buildings.*;
import Game.Engine.Buildings.Projects.BuildingProject;
import Game.Engine.Game;
import Game.Engine.Map.Tiles.Tile;
import Game.Engine.Modes.BuildMode;
import Game.Engine.Time.TickListener;
import Game.Windows.BuildingPanels.BuildingStatPanel;
import Game.Windows.BuildingPanels.DefaultBuildingStatPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class TileWindow {

    public TileWindow(Game game, Tile tile, GameWindow parentWindow) {
        JFrame frame = new JFrame("Tile [" + tile.col + ", " + tile.row + "]");
        frame.setSize(400, 450);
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
        infoPanel.add(Box.createVerticalStrut(6));
        frame.add(infoPanel, BorderLayout.NORTH);

        BuildMode buildMode = game.getBuildMode();

        if (buildMode.isActive() && !tile.hasBuilding() && tile.getBuildProject() == null) {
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
            BuildingStatPanel statPanel = resolveStatPanel(building);

            TickListener refresher = time -> SwingUtilities.invokeLater(() -> statPanel.refresh(time));
            game.getClock().addTickListener(refresher);

            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosed(WindowEvent e) {
                    game.getClock().removeTickListener(refresher);
                }
            });
            frame.add(new JScrollPane(statPanel), BorderLayout.CENTER);

        } else if (tile.getBuildProject() != null) {
            // Construction site — live project status
            BuildingProject project = tile.getBuildProject();
            JLabel siteLabel = new JLabel(siteText(project), SwingConstants.CENTER);
            siteLabel.setFont(new Font("Monospaced", Font.BOLD, 12));
            siteLabel.setForeground(new Color(0xFFA500));
            TickListener refresher = time -> SwingUtilities.invokeLater(() -> siteLabel.setText(siteText(project)));
            game.getClock().addTickListener(refresher);
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosed(WindowEvent e) {
                    game.getClock().removeTickListener(refresher);
                }
            });
            frame.add(siteLabel, BorderLayout.CENTER);

        } else {
            // Empty tile, not in build mode
            JLabel emptyLabel = new JLabel("Empty tile", SwingConstants.CENTER);
            emptyLabel.setForeground(Color.GRAY);
            frame.add(emptyLabel, BorderLayout.CENTER);
        }

        frame.setVisible(true);
    }

    /** HTML summary of a construction site: stage, materials still missing, builders and progress. */
    private static String siteText(BuildingProject project) {
        StringBuilder sb = new StringBuilder("<html><center>🔨 ").append(project.getName())
                .append("<br>").append(project.getProgress());
        switch (project.getProgress()) {
            case COLLECTING -> {
                sb.append("<br>Delivered: ");
                for (var stack : project.getReqRes().getStacks()) {
                    int have = project.getPartition().getByClass(stack.getItem().getClass()).stream()
                            .mapToInt(s -> s.getQuantity()).sum();
                    sb.append(stack.getItem().getName()).append(' ').append(have)
                            .append('/').append(stack.getQuantity()).append("  ");
                }
            }
            case BUILDING, DONE -> sb.append("<br>").append(project.getWorkProgress()).append("% built");
            default -> { }
        }
        sb.append("<br>Builders: ").append(project.getBuilders().size()).append('/').append(project.getMaxBuilders());
        return sb.append("</center></html>").toString();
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

        JPanel btnPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        btnPanel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        // Add a button for each buildable building type
        for (Building prototype : getBuildableBuildings()) {
            float totalCost = prototype.getNeededResourcesWeight();
            String label = prototype.getType()
                    + "  (Resources: " + totalCost + ")";
            JButton btn = new JButton(label);
            btn.setFont(new Font("Monospaced", Font.PLAIN, 11));

            btn.addActionListener(e -> {
                // Always create the project — let the hub/colony handle affordability messaging
                BuildingProject project = new BuildingProject(prototype.getType(), prototype, tile);

                /*
                make add project a function of the colony with project and the enghub as a parameter
                 */
                if(game.getColony().addProject(project,game.getBuildMode().getActiveHub())) {

                    JOptionPane.showMessageDialog(frame,
                            prototype.getType() + " project created and assigned to "
                                    + game.getBuildMode().getActiveHub().getName() + ".\n"
                                    + "Builders will begin collecting resources.",
                            "Project Created",
                            JOptionPane.INFORMATION_MESSAGE);
                    game.getBuildMode().exit();
                    parentWindow.updateBuildModeIndicator();
                    frame.dispose();
                }else{
                    JOptionPane.showMessageDialog(frame,
                            "Broke",
                            "Broke",
                            JOptionPane.INFORMATION_MESSAGE);
                }

                parentWindow.repaintMap();
                frame.dispose();
            });

            btnPanel.add(btn);
        }

        JScrollPane scroll = new JScrollPane(btnPanel);
        panel.add(scroll, BorderLayout.CENTER);

        JButton cancelBtn = new JButton("Cancel Build Mode [Esc]");
        cancelBtn.addActionListener(e -> {
            game.getBuildMode().exit();
            parentWindow.updateBuildModeIndicator();
            frame.dispose();
        });
        panel.add(cancelBtn, BorderLayout.SOUTH);

        return panel;
    }

    // -------------------------------------------------------------------------
    // Resolve which stat panel to show for a given building
    // -------------------------------------------------------------------------
    private BuildingStatPanel resolveStatPanel(Building building) {
        // Add specific panel types here as you build them
        // e.g. if (building instanceof Farm f) return new FarmStatPanel(f);
        return building.getPanel();
    }

    // -------------------------------------------------------------------------
    // List of buildings available to build — add new types here
    // -------------------------------------------------------------------------
    private Building[] getBuildableBuildings() {
        return new Building[]{
                new Farm(),
                new LumberMill(),
                new Mine(),
                new House(),
                new EngineeringHub(),
                new Storage()
        };
    }
}