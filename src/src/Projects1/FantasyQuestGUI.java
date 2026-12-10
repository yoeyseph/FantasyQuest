package Projects1;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class FantasyQuestGUI extends JPanel {

    //defining colors ----------------------------------------------------
    private static final Color WINDOW_BACKGROUND = new Color(246, 243, 235);
    private static final Color PANEL_BACKGROUND = new Color(174, 163, 128);
    private static final Color TEXT_COLOR = new Color(48, 43, 37);
    private static final Color BORDER_COLOR = new Color(194, 183, 162);
    private static final Color FIGHT_RED = new Color(205, 112, 107);
    private static final Color FIGHT_RED_HOVER = new Color(216, 128, 122);
    private static final Color FIGHT_RED_PRESSED = new Color(184, 91, 87);
    private static final Color PARCHMENT = new Color(239, 232, 216);
    private static final Color UNKNOWN_ROOM = new Color(223, 216, 201);
    private static final Color TRAIL_GOLD = new Color(178, 136, 58);

    // minimap geometry ------------------------------------------------
    private static final int CELL = 52;
    private static final int PAD = 26;
    private static final int ROOM_SIZE = 26;

    private final GameAI gameAI;
    private final Player player;

    private DungeonGraph dungeon;
    private Room currentRoom;
    private List<Room> trail = new ArrayList<>();

    private final JLabel roomBanner = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel currencyStatusLabel = new JLabel();
    private final JLabel itemStatusLabel = new JLabel();
    private final JTextArea resultArea = new JTextArea(5, 34);
    private final JTextArea historyArea = new JTextArea(8, 34);
    private final JButton fightButton = new JButton("Fight");
    private final JButton huntButton = new JButton("Follow Trail");
    private final JPanel doorsPanel = new JPanel(new GridLayout(0, 2, 8, 8));
    private final MinimapPanel minimap = new MinimapPanel();

    public FantasyQuestGUI(GameAI gameAI, Player player) {
        this.gameAI = gameAI;
        this.player = player;

        startAdventure();

        buildGui();
        bindKeys();
        updateAll();
        showMessage("Your adventure begins at the Village. Press Follow Trail to find the nearest monster, "
                + "or walk with W A S D / arrow keys.");
    }

    // ---- world setup -------------------------------------------------

    private void startAdventure() {
        dungeon = DungeonGraph.demoMap();
        populate();
        currentRoom = dungeon.get("village");
        currentRoom.setVisited(true);
        trail = new ArrayList<>();
    }

    private void populate() {
        for (Room room : dungeon.allRooms()) {
            if (room.getId().equals("village")) continue;
            if (room.isBoss()) {
                room.getMonsters().add(new Orc());
                room.getMonsters().add(new Boss());
            } else {
                gameAI.addRandom(room.getMonsters());
            }
        }
    }

    // ---- GUI ---------------------------------------------------------

    /**
     Builds and arranges all GUI components including:
     - Header with the current room
     - Dungeon minimap and door buttons
     - Player status panel
     - Battle result area
     - Battle history area
     */
    private void buildGui() {
        setLayout(new BorderLayout(14, 12));
        setBorder(new EmptyBorder(14, 16, 14, 16));
        setBackground(WINDOW_BACKGROUND);

        // header
        JPanel headerPanel = new JPanel(new BorderLayout(0, 8));
        headerPanel.setOpaque(false);
        JLabel titleLabel = new JLabel("FANTASY QUEST", SwingConstants.CENTER);
        titleLabel.setFont(new Font(Font.SERIF, Font.BOLD, 25));
        titleLabel.setForeground(new Color(79, 63, 44));

        roomBanner.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        roomBanner.setForeground(TEXT_COLOR);
        roomBanner.setHorizontalAlignment(SwingConstants.CENTER);
        roomBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                new EmptyBorder(7, 12, 7, 12)));
        roomBanner.setOpaque(true);
        roomBanner.setBackground(PARCHMENT);

        headerPanel.add(titleLabel, BorderLayout.NORTH);
        headerPanel.add(roomBanner, BorderLayout.CENTER);

        // left: minimap + doors
        minimap.setPreferredSize(new Dimension(
                (dungeon.maxX() - dungeon.minX()) * CELL + 2 * PAD,
                (dungeon.maxY() - dungeon.minY()) * CELL + 2 * PAD));

        JPanel mapWrapper = new JPanel(new BorderLayout(0, 2));
        mapWrapper.setBackground(PARCHMENT);
        mapWrapper.setBorder(createPanelBorder("Dungeon Map"));
        mapWrapper.add(minimap, BorderLayout.CENTER);

        JLabel legend = new JLabel("<html><span style='color:#cd706b'>●</span> monsters&nbsp;&nbsp;"
                + "<span style='color:#b2883a'>—</span> trail&nbsp;&nbsp;"
                + "<span style='color:#9d937f'>◌</span> unexplored</html>");
        legend.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        legend.setForeground(TEXT_COLOR);
        legend.setBorder(new EmptyBorder(1, 4, 4, 4));
        mapWrapper.add(legend, BorderLayout.SOUTH);

        doorsPanel.setOpaque(false);
        JPanel doorsWrapper = new JPanel(new BorderLayout());
        doorsWrapper.setOpaque(false);
        doorsWrapper.setBorder(createPanelBorder("Doors"));
        doorsWrapper.add(doorsPanel, BorderLayout.NORTH);

        JTextArea hints = new JTextArea("Walk with W A S D or the arrow keys.\n\n"
                + "Follow Trail moves one room along the shortest path to the closest monster."
                + "\n\nRed dot: monsters. Gold line: trail.");
        hints.setEditable(false);
        hints.setLineWrap(true);
        hints.setWrapStyleWord(true);
        hints.setOpaque(false);
        hints.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        hints.setForeground(TEXT_COLOR);
        hints.setBorder(new EmptyBorder(4, 4, 4, 4));

        JPanel hintsWrapper = new JPanel(new BorderLayout());
        hintsWrapper.setOpaque(false);
        hintsWrapper.setBorder(createPanelBorder("How to Play"));
        hintsWrapper.add(hints, BorderLayout.NORTH);

        JPanel leftStack = new JPanel(new BorderLayout());
        leftStack.setOpaque(false);
        leftStack.add(doorsWrapper, BorderLayout.NORTH);
        leftStack.add(hintsWrapper, BorderLayout.CENTER);

        JPanel leftPanel = new JPanel(new BorderLayout(0, 10));
        leftPanel.setOpaque(false);
        leftPanel.add(mapWrapper, BorderLayout.NORTH);
        leftPanel.add(leftStack, BorderLayout.CENTER);

        // right: status, latest update, history
        JPanel statusPanel = new JPanel(new GridLayout(2, 1, 4, 4));
        statusPanel.setBackground(PANEL_BACKGROUND);
        statusPanel.setBorder(createPanelBorder("Adventurer Status"));
        currencyStatusLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        itemStatusLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        currencyStatusLabel.setForeground(TEXT_COLOR);
        itemStatusLabel.setForeground(TEXT_COLOR);
        statusPanel.add(currencyStatusLabel);
        statusPanel.add(itemStatusLabel);

        resultArea.setEditable(false);
        resultArea.setLineWrap(true);
        resultArea.setWrapStyleWord(true);
        resultArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        resultArea.setForeground(TEXT_COLOR);
        resultArea.setBackground(PANEL_BACKGROUND);
        resultArea.setMargin(new Insets(10, 11, 10, 11));
        JScrollPane resultScroll = new JScrollPane(resultArea);
        resultScroll.setBorder(createPanelBorder("Latest Update"));
        resultScroll.setPreferredSize(new Dimension(400, 190));

        historyArea.setEditable(false);
        historyArea.setLineWrap(true);
        historyArea.setWrapStyleWord(true);
        historyArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        historyArea.setForeground(TEXT_COLOR);
        historyArea.setBackground(PANEL_BACKGROUND);
        historyArea.setMargin(new Insets(9, 10, 9, 10));
        JScrollPane historyScroll = new JScrollPane(historyArea);
        historyScroll.setBorder(createPanelBorder("Adventure Log"));

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, resultScroll, historyScroll);
        splitPane.setResizeWeight(0.45);
        splitPane.setBorder(null);
        splitPane.setOpaque(false);
        splitPane.setDividerSize(8);

        JPanel rightPanel = new JPanel(new BorderLayout(0, 10));
        rightPanel.setOpaque(false);
        rightPanel.add(statusPanel, BorderLayout.NORTH);
        rightPanel.add(splitPane, BorderLayout.CENTER);

        JPanel centerPanel = new JPanel(new BorderLayout(14, 0));
        centerPanel.setOpaque(false);
        centerPanel.add(leftPanel, BorderLayout.WEST);
        centerPanel.add(rightPanel, BorderLayout.CENTER);

        // bottom: actions
        JPanel buttonPanel = new JPanel(new GridLayout(1, 5, 9, 9));
        buttonPanel.setOpaque(false);
        JButton itemsButton = new JButton("Check Items");
        JButton addMonstersButton = new JButton("Add Monsters");
        JButton newGameButton = new JButton("New Game");
        styleButton(fightButton, true);
        styleButton(huntButton, true);
        styleButton(itemsButton, false);
        styleButton(addMonstersButton, false);
        styleButton(newGameButton, false);

        fightButton.addActionListener(e -> fightBattle());
        huntButton.addActionListener(e -> hunt());
        itemsButton.addActionListener(e -> showMessage(player.displayItems()));
        addMonstersButton.addActionListener(e -> addMonsters());
        newGameButton.addActionListener(e -> startNewGame());

        buttonPanel.add(fightButton);
        buttonPanel.add(huntButton);
        buttonPanel.add(itemsButton);
        buttonPanel.add(addMonstersButton);
        buttonPanel.add(newGameButton);

        add(headerPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void styleButton(JButton button, boolean strong) {
        Color normal = strong ? FIGHT_RED : new Color(232, 226, 213);
        Color hover = strong ? FIGHT_RED_HOVER : new Color(241, 236, 226);
        Color pressed = strong ? FIGHT_RED_PRESSED : new Color(218, 209, 192);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        button.setForeground(strong ? new Color(50, 28, 27) : TEXT_COLOR);
        button.setBackground(normal);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                new EmptyBorder(8, 8, 8, 8)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                if (button.isEnabled()) button.setBackground(hover);
            }
            @Override public void mouseExited(MouseEvent e) {
                button.setBackground(normal);
            }
            @Override public void mousePressed(MouseEvent e) {
                if (button.isEnabled()) button.setBackground(pressed);
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (button.isEnabled()) button.setBackground(hover);
            }
        });
    }

    private javax.swing.border.Border createPanelBorder(String title) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(BORDER_COLOR), title),
                new EmptyBorder(5, 5, 5, 5));
    }

    // ---- actions -----------------------------------------------------

    private void fightBattle() {
        Monster next = currentRoom.getMonsters().peek();
        if (next == null) {
            showMessage("No monsters in " + currentRoom.getName() + ".\n\nThe way is clear.");
            addHistory("No battle: " + currentRoom.getName() + " is empty.");
            return;
        }

        boolean won = gameAI.fightBattle(currentRoom.getMonsters(), player.getCurrency(), player.getItems());
        if (won) {
            showMessage(next.getName() + " defeated!\n\n"
                    + "Rewards\n"
                    + "Currency (gold, silver, copper): " + next.getCurrency() + "\n"
                    + "Item: " + next.getItem());
            addHistory("Victory in " + currentRoom.getName() + ": " + next.getName()
                    + " | Currency: " + next.getCurrency() + " | Item: " + next.getItem());
        } else {
            showMessage("There are no enemies nearby.");
            addHistory("No battle: no monsters in " + currentRoom.getName() + ".");
        }

        updateAll();

        if (!dungeon.hasAnyMonster()) {
            showMessage("The realm is safe. Every monster is defeated.\n\n"
                    + "Start a new game to play again.");
            addHistory("VICTORY: the realm is safe.");
        }
    }

    /** Moves one room along the shortest path to the closest monster. */
    private void hunt() {
        if (currentRoom.hasMonster()) {
            showMessage("Monsters are here. Press Fight first.");
            addHistory("Trail: monsters already in " + currentRoom.getName() + ".");
            return;
        }

        Room target = dungeon.nearestMonster(currentRoom);
        if (target == null) {
            showMessage("No monsters remain. The realm is safe.");
            return;
        }

        List<Room> path = dungeon.findPath(currentRoom, target);
        if (path.size() < 2) return;

        Room next = path.get(1);
        addHistory("Trail: " + (path.size() - 1) + " room(s) to "
                + target.getName() + ". Moving to " + next.getName() + ".");
        trail = path;
        moveTo(next, false);
        trail = dungeon.findPath(currentRoom, target);
        minimap.repaint();
    }

    private void addMonsters() {
        List<Room> candidates = new ArrayList<>();
        for (Room room : dungeon.allRooms()) {
            if (!room.getId().equals("village")) candidates.add(room);
        }
        if (candidates.isEmpty()) return;

        Room target = candidates.get(ThreadLocalRandom.current().nextInt(candidates.size()));
        gameAI.addRandom(target.getMonsters(), 2);
        showMessage("Reinforcements arrive in " + target.getName() + ".");
        addHistory("Added 2 monsters to " + target.getName() + ".");
        updateAll();
    }

    private void startNewGame() {
        player.getCurrency().replaceAll(amount -> 0);
        player.getItems().clear();
        historyArea.setText("");
        startAdventure();
        updateAll();
        showMessage("A new adventure begins. The map is hidden again.");
    }

    private void moveTo(Room target) {
        moveTo(target, true);
    }

    private void moveTo(Room target, boolean clearTrail) {
        if (!currentRoom.getNeighbors().contains(target)) return;
        if (clearTrail) trail.clear();
        currentRoom = target;
        target.setVisited(true);
        showMessage(describeRoom());
        addHistory("Moved to " + target.getName() + ".");
        updateAll();
    }

    private String describeRoom() {
        StringBuilder sb = new StringBuilder("You are in " + currentRoom.getName() + ".");
        int count = currentRoom.getMonsters().size();
        if (count == 0) {
            sb.append("\n\nThe way is clear.");
        } else {
            sb.append("\n\n").append(count)
              .append(count == 1 ? " monster waits here:" : " monsters wait here:");
            for (Monster monster : currentRoom.getMonsters()) {
                sb.append("\n  · ").append(monster.getName());
            }
            sb.append("\n\nPress Fight to attack the first one.");
        }
        return sb.toString();
    }

    private Room neighborAt(int dx, int dy) {
        Room best = null;
        int bestScore = 0;
        int bestDistance = Integer.MAX_VALUE;
        for (Room neighbor : currentRoom.getNeighbors()) {
            int roomDx = neighbor.getGridX() - currentRoom.getGridX();
            int roomDy = neighbor.getGridY() - currentRoom.getGridY();
            int score = roomDx * dx + roomDy * dy;
            int distance = Math.abs(roomDx) + Math.abs(roomDy);
            if (score > bestScore || (score > 0 && score == bestScore && distance < bestDistance)) {
                best = neighbor;
                bestScore = score;
                bestDistance = distance;
            }
        }
        return best;
    }

    private void bindKeys() {
        bindMove("W", 0, -1);
        bindMove("A", -1, 0);
        bindMove("S", 0, 1);
        bindMove("D", 1, 0);
        bindMove("UP", 0, -1);
        bindMove("LEFT", -1, 0);
        bindMove("DOWN", 0, 1);
        bindMove("RIGHT", 1, 0);
    }

    private void bindMove(String key, int dx, int dy) {
        String name = "move-" + key;
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                Room target = neighborAt(dx, dy);
                if (target == null) {
                    showMessage("No door leads that way from " + currentRoom.getName() + ".");
                } else {
                    moveTo(target);
                }
            }
        });
    }

    // ---- view updates ------------------------------------------------

    private void updateAll() {
        updateRoomBanner();
        rebuildDoors();
        updatePlayerStatus();
        minimap.repaint();
    }

    private void updateRoomBanner() {
        int count = currentRoom.getMonsters().size();
        String state = count == 0
                ? "the way is clear"
                : count + (count == 1 ? " monster here" : " monsters here");
        String bossTag = currentRoom.isBoss() ? " · guardian lair" : "";
        roomBanner.setText("<html><div style='text-align:center'>You are in <b>"
                + currentRoom.getName() + "</b>" + bossTag
                + "<br><span style='font-size:10px'>" + state + "</span></div></html>");
    }

    private void rebuildDoors() {
        doorsPanel.removeAll();
        for (Room neighbor : currentRoom.getNeighbors()) {
            String extra = neighbor.hasMonster() ? "  (" + neighbor.getMonsters().size() + ")" : "";
            JButton button = new JButton("→ " + neighbor.getName() + extra);
            styleButton(button, false);
            button.addActionListener(e -> moveTo(neighbor));
            doorsPanel.add(button);
        }
        doorsPanel.revalidate();
        doorsPanel.repaint();
    }

    private void showMessage(String message) {
        resultArea.setText(message);
        resultArea.setCaretPosition(0);
    }

    private void addHistory(String entry) {
        if (!historyArea.getText().isEmpty()) historyArea.append("\n\n");
        historyArea.append(entry);
        historyArea.setCaretPosition(historyArea.getDocument().getLength());
    }

    private void updatePlayerStatus() {
        currencyStatusLabel.setText("Currency   " + player.displayCurrency().replace(" -- ", "     |     "));
        int itemCount = player.getItems().size();
        itemStatusLabel.setText("Items carried   " + itemCount
                + (itemCount == 1 ? " item" : " items"));
    }

    static Image createWindowIcon() {
        BufferedImage icon = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(78, 62, 44));
        g.fillRoundRect(2, 2, 60, 60, 14, 14);
        g.setColor(new Color(232, 216, 184));
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(20, 46, 45, 17);
        g.drawLine(16, 41, 27, 50);
        g.drawLine(39, 15, 48, 23);
        g.dispose();
        return icon;
    }

    // ---- minimap -----------------------------------------------------

    private class MinimapPanel extends JPanel {

        MinimapPanel() {
            setBackground(PARCHMENT);
            setOpaque(true);
            ToolTipManager.sharedInstance().registerComponent(this);
        }

        private Point centerOf(Room room) {
            int x = PAD + (room.getGridX() - dungeon.minX()) * CELL;
            int y = PAD + (room.getGridY() - dungeon.minY()) * CELL;
            return new Point(x, y);
        }

        private Rectangle boundsOf(Room room) {
            Point p = centerOf(room);
            return new Rectangle(p.x - ROOM_SIZE / 2, p.y - ROOM_SIZE / 2, ROOM_SIZE, ROOM_SIZE);
        }

        @Override
        public String getToolTipText(MouseEvent event) {
            if (dungeon == null) return null;
            for (Room room : dungeon.allRooms()) {
                if (!room.isVisited() && !trail.contains(room)) continue;
                if (boundsOf(room).contains(event.getPoint())) {
                    int count = room.getMonsters().size();
                    String detail = count == 0 ? "cleared" : count + (count == 1 ? " monster" : " monsters");
                    return room.getName() + " — " + detail;
                }
            }
            return null;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (dungeon == null) return;

            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // doors between known rooms (each door drawn once)
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(BORDER_COLOR);
            for (Room room : dungeon.allRooms()) {
                for (Room neighbor : room.getNeighbors()) {
                    if (room.getId().compareTo(neighbor.getId()) >= 0) continue;
                    if (!room.isVisited() || !neighbor.isVisited()) continue;
                    Point a = centerOf(room);
                    Point b = centerOf(neighbor);
                    g2.drawLine(a.x, a.y, b.x, b.y);
                }
            }

            // shortest path from the hunt button
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(TRAIL_GOLD);
            for (int i = 0; i + 1 < trail.size(); i++) {
                Point a = centerOf(trail.get(i));
                Point b = centerOf(trail.get(i + 1));
                g2.drawLine(a.x, a.y, b.x, b.y);
            }

            // rooms
            for (Room room : dungeon.allRooms()) {
                Rectangle bounds = boundsOf(room);

                if (!room.isVisited()) {
                    g2.setColor(UNKNOWN_ROOM);
                    g2.fillOval(bounds.x + bounds.width / 2 - 4, bounds.y + bounds.height / 2 - 4, 8, 8);
                    if (trail.contains(room)) {
                        g2.setColor(TRAIL_GOLD);
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawOval(bounds.x + bounds.width / 2 - 9, bounds.y + bounds.height / 2 - 9, 18, 18);
                    }
                    continue;
                }

                boolean here = room == currentRoom;
                g2.setColor(here ? new Color(247, 233, 197) : PARCHMENT);
                g2.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 8, 8);
                g2.setColor(here ? new Color(79, 63, 44) : BORDER_COLOR);
                g2.setStroke(new BasicStroke(here ? 3f : 1.4f));
                g2.drawRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 8, 8);

                if (room.hasMonster()) {
                    g2.setColor(FIGHT_RED);
                    g2.fillOval(bounds.x + bounds.width - 10, bounds.y - 3, 10, 10);
                    if (room.isBoss()) {
                        g2.setColor(new Color(120, 45, 40));
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawOval(bounds.x + bounds.width - 11, bounds.y - 4, 12, 12);
                    }
                }
            }

            g2.setColor(new Color(150, 138, 116));
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            g2.drawString("N ▲", 6, 14);
            g2.dispose();
        }
    }

    //main driver -----------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Fantasy Quest — Dungeon Map");
            frame.setIconImage(createWindowIcon());
            frame.setContentPane(new FantasyQuestGUI(new GameAI(), new Player()));
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setMinimumSize(new Dimension(980, 720));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
