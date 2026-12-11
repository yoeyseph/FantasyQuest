package Projects1;

import Projects1.Monsters.Monster;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * The game window. All art (sky, moon, ridges, emblems and icons)
 * is drawn with Java2D, so the screen needs no image files.
 */
public class FantasyQuestGUI extends JFrame {

    // ---------------------------------------------------------------- palette
    private static final Color GOLD = new Color(226, 190, 116);
    private static final Color PARCHMENT = new Color(238, 231, 214);
    private static final Color MUTED = new Color(160, 168, 181);
    private static final Color INK = new Color(8, 10, 16);

    private static final String SERIF_FAMILY = pickFamily(
            "Cinzel", "Trajan Pro", "Palatino Linotype", "Book Antiqua", "Georgia", Font.SERIF);
    private static final String SANS_FAMILY = pickFamily(
            "Segoe UI", "Trebuchet MS", "Verdana", Font.SANS_SERIF);

    private static Font serif(int style, int size) {
        return new Font(SERIF_FAMILY, style, size);
    }

    private static Font sans(int style, int size) {
        return new Font(SANS_FAMILY, style, size);
    }

    private static String pickFamily(String... candidates) {
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        for (String candidate : candidates) {
            if (available.contains(candidate)) return candidate;
        }
        return candidates[candidates.length - 1];
    }

    // ------------------------------------------------------------------ state
    private final GameAI gameAI;
    private final Player player;

    private final BackdropPanel backdrop = new BackdropPanel();
    private final JTextArea resultArea = new JTextArea();
    private final JTextArea historyArea = new JTextArea();

    private final GlowButton fightButton = new GlowButton("Fight Battle", GlowButton.Glyph.SWORD, true);
    private final MonsterEmblem monsterEmblem = new MonsterEmblem();
    private final JLabel encounterName = new JLabel(" ");
    private final JLabel encounterMeta = new JLabel(" ");
    private final JLabel queueLabel = new JLabel(" ");

    private final CoinStrip coinStrip = new CoinStrip();
    private final ItemBadge itemBadge = new ItemBadge();

    public FantasyQuestGUI(GameAI gameAI, Player player) {
        super("Fantasy Quest — Monster Encounters");
        this.gameAI = gameAI;
        this.player = player;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setBackground(INK);
        buildGui();
        updateNextBattleLabel();
        updatePlayerStatus();
        showMessage("Your adventure awaits. Choose an action to begin.");

        setMinimumSize(new Dimension(820, 800));
        pack();
        // keep the window inside the screen, also on displays with a scale factor
        double scale = getGraphicsConfiguration().getDefaultTransform().getScaleX();
        if (scale <= 0) scale = 1;
        int screenWidth = (int) (Toolkit.getDefaultToolkit().getScreenSize().width / scale);
        int screenHeight = (int) (Toolkit.getDefaultToolkit().getScreenSize().height / scale);
        setSize(Math.min(getWidth(), screenWidth - 60), Math.min(getHeight(), screenHeight - 90));
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------- the layout
    private void buildGui() {
        setIconImage(createWindowIcon());

        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setBorder(new EmptyBorder(20, 26, 20, 26));

        column.add(stretch(new TitleBlock(), 100));
        column.add(Box.createRigidArea(new Dimension(0, 16)));
        column.add(stretch(buildEncounterCard(), 158));
        column.add(Box.createRigidArea(new Dimension(0, 14)));
        column.add(stretch(buildButtonRow(), 46));
        column.add(Box.createRigidArea(new Dimension(0, 14)));
        column.add(stretch(buildStatusRow(), 104));
        column.add(Box.createRigidArea(new Dimension(0, 14)));
        column.add(stretch(buildUpdateCard(), 150));

        CardPanel historyCard = new CardPanel("BATTLE HISTORY", new BorderLayout());
        historyCard.add(scrollFor(historyArea), BorderLayout.CENTER);
        historyCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        historyCard.setPreferredSize(new Dimension(700, 200));
        historyCard.setMinimumSize(new Dimension(400, 110));
        historyCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        column.add(Box.createRigidArea(new Dimension(0, 14)));
        column.add(historyCard);

        backdrop.setLayout(new BorderLayout());
        backdrop.add(column, BorderLayout.CENTER);
        backdrop.setPreferredSize(new Dimension(950, 900));
        setContentPane(backdrop);
    }

    private JComponent buildEncounterCard() {
        CardPanel card = new CardPanel("NEXT ENCOUNTER", new BorderLayout(18, 0));

        monsterEmblem.setPreferredSize(new Dimension(104, 104));

        encounterName.setFont(serif(Font.BOLD, 27));
        encounterName.setForeground(PARCHMENT);

        encounterMeta.setFont(sans(Font.PLAIN, 13));
        encounterMeta.setForeground(MUTED);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        encounterName.setAlignmentX(Component.LEFT_ALIGNMENT);
        encounterMeta.setAlignmentX(Component.LEFT_ALIGNMENT);
        info.add(Box.createVerticalGlue());
        info.add(encounterName);
        info.add(Box.createRigidArea(new Dimension(0, 6)));
        info.add(encounterMeta);
        info.add(Box.createVerticalGlue());

        queueLabel.setFont(sans(Font.BOLD, 11));
        queueLabel.setForeground(GOLD);
        queueLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        JPanel queueBox = new JPanel(new BorderLayout());
        queueBox.setOpaque(false);
        queueBox.add(queueLabel, BorderLayout.NORTH);

        card.add(monsterEmblem, BorderLayout.WEST);
        card.add(info, BorderLayout.CENTER);
        card.add(queueBox, BorderLayout.EAST);
        return card;
    }

    private JComponent buildButtonRow() {
        JPanel row = new JPanel(new GridLayout(1, 4, 12, 12));
        row.setOpaque(false);
        GlowButton itemsButton = new GlowButton("Check Items", GlowButton.Glyph.BAG, false);
        GlowButton addMonstersButton = new GlowButton("Add Monsters", GlowButton.Glyph.PLUS, false);
        GlowButton newGameButton = new GlowButton("New Game", GlowButton.Glyph.REFRESH, false);

        fightButton.addActionListener(e -> fightBattle());
        itemsButton.addActionListener(e -> showMessage(player.displayItems()));
        addMonstersButton.addActionListener(e -> addMonsters());
        newGameButton.addActionListener(e -> startNewGame());

        row.add(fightButton);
        row.add(itemsButton);
        row.add(addMonstersButton);
        row.add(newGameButton);
        return row;
    }

    private JComponent buildStatusRow() {
        JPanel row = new JPanel(new GridLayout(1, 2, 14, 0));
        row.setOpaque(false);

        CardPanel purse = new CardPanel("PURSE", new BorderLayout());
        purse.add(coinStrip, BorderLayout.CENTER);

        CardPanel satchel = new CardPanel("SATCHEL", new BorderLayout());
        satchel.add(itemBadge, BorderLayout.CENTER);

        row.add(purse);
        row.add(satchel);
        return row;
    }

    private JComponent buildUpdateCard() {
        CardPanel card = new CardPanel("LATEST UPDATE", new BorderLayout());
        card.add(scrollFor(resultArea), BorderLayout.CENTER);
        return card;
    }

    private JScrollPane scrollFor(JTextArea area) {
        area.setEditable(false);
        area.setOpaque(false);
        area.setForeground(PARCHMENT);
        area.setFont(sans(Font.PLAIN, 13));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setMargin(new Insets(0, 0, 4, 0));
        area.setSelectionColor(new Color(226, 190, 116, 90));
        area.setSelectedTextColor(PARCHMENT);
        area.setCaretColor(GOLD);
        return styleScrollPane(new JScrollPane(area));
    }

    private static JScrollPane styleScrollPane(JScrollPane pane) {
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setViewportBorder(BorderFactory.createEmptyBorder());
        pane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pane.getVerticalScrollBar().setUI(new ThinScrollBarUI());
        pane.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        pane.getVerticalScrollBar().setOpaque(false);
        return pane;
    }

    private static <T extends JComponent> T stretch(T component, int height) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        component.setPreferredSize(new Dimension(700, height));
        component.setMinimumSize(new Dimension(400, height));
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        return component;
    }

    // ---------------------------------------------------------------- actions
    private void fightBattle() {
        Monster next = gameAI.getMonsterEncounters().peek();
        if (next == null) {
            showMessage("No monsters remain. Add more monsters or start a new game.");
            addHistory("No battle: the encounter queue is empty.");
            updateNextBattleLabel();
            return;
        }

        boolean won = gameAI.fightBattle(player.getCurrency(), player.getItems());
        if (won) {
            String message = next.getName() + " defeated!\n\n"
                    + "Rewards\n"
                    + "Currency   " + rewardSummary(next) + "\n"
                    + "Item   " + describeDrop(next);
            showMessage(message);
            addHistory("Victory: " + next.getName() + " | Currency: "
                    + rewardSummary(next) + " | Item: " + describeDrop(next));
        }
        updateNextBattleLabel();
        updatePlayerStatus();
    }

    private void addMonsters() {
        int previousCount = gameAI.getMonsterEncounters().size();
        gameAI.addRandom();
        int addedCount = gameAI.getMonsterEncounters().size() - previousCount;
        showMessage(addedCount + " new monsters have entered the encounter queue.");
        addHistory("Added " + addedCount + " monsters to the encounter queue.");
        updateNextBattleLabel();
    }

    private void startNewGame() {
        gameAI.getMonsterEncounters().clear();
        player.getCurrency().replaceAll(amount -> 0);
        player.getItems().clear();
        gameAI.addRandom();
        historyArea.setText("");
        showMessage("A new adventure begins. Your status and battle history have been reset.");
        updateNextBattleLabel();
        updatePlayerStatus();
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
        coinStrip.repaint();
        itemBadge.repaint();
    }

    private void updateNextBattleLabel() {
        Monster next = gameAI.getMonsterEncounters().peek();
        monsterEmblem.setMonster(next);
        queueLabel.setText("QUEUE  ·  " + gameAI.getMonsterEncounters().size());
        if (next == null) {
            encounterName.setText("No enemies detected");
            encounterMeta.setText("Add monsters to continue your quest");
        } else {
            encounterName.setText(next.getName());
            encounterMeta.setText("Drops " + describeDrop(next) + "   ·   " + rewardSummary(next));
        }
    }

    private String rewardSummary(Monster monster) {
        ArrayList<Integer> currency = monster.getCurrency();
        if (currency.size() < 3) return "no reward";
        return currency.get(0) + " gold  /  " + currency.get(1) + " silver  /  "
                + currency.get(2) + " copper";
    }

    private String describeDrop(Monster monster) {
        String item = monster.getItem();
        return "None".equalsIgnoreCase(item) ? "no item" : item;
    }

    private static Color tintFor(Monster monster) {
        if (monster == null) return GOLD;
        String name = monster.getName().toLowerCase();
        if (name.contains("skeleton")) return new Color(150, 200, 235);
        if (name.contains("goblin")) return new Color(126, 190, 118);
        if (name.contains("orc")) return new Color(215, 108, 84);
        return GOLD;
    }

    // ------------------------------------------------------------------ input
    private Image createWindowIcon() {
        BufferedImage icon = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = icon.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(4, 4, new Color(36, 41, 55), 60, 60, new Color(14, 16, 24)));
        g.fill(new RoundRectangle2D.Float(2, 2, 60, 60, 18, 18));
        g.setPaint(new GradientPaint(0, 0, new Color(250, 232, 180), 0, 64, new Color(184, 132, 62)));
        g.setStroke(new BasicStroke(4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(44, 20, 25, 44));
        g.draw(new Line2D.Float(20, 30, 34, 44));
        g.dispose();
        return icon;
    }

    // ---------------------------------------------------------------- drawing
    private static void drawSpaced(Graphics2D g2, String text, float x, float y,
                                   float tracking, Font font, Paint paint) {
        g2.setFont(font);
        g2.setPaint(paint);
        FontMetrics metrics = g2.getFontMetrics();
        float cursor = x;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            g2.drawString(String.valueOf(ch), cursor, y);
            cursor += metrics.charWidth(ch) + tracking;
        }
    }

    private static float spacedWidth(FontMetrics metrics, String text, float tracking) {
        float width = 0;
        for (int i = 0; i < text.length(); i++) {
            width += metrics.charWidth(text.charAt(i)) + tracking;
        }
        return text.isEmpty() ? 0 : width - tracking;
    }

    // ============================================================ components
    /** Painted night scene with a moon, ridges and rising embers. */
    private final class BackdropPanel extends JPanel {
        private final ArrayList<float[]> stars = new ArrayList<>();
        private final ArrayList<Ember> embers = new ArrayList<>();
        private final Random random = new Random(11);
        private final Timer timer;
        private float time;

        BackdropPanel() {
            setLayout(new BorderLayout());
            setOpaque(true);
            for (int i = 0; i < 120; i++) {
                stars.add(new float[]{
                        random.nextFloat(),
                        random.nextFloat() * 0.62f,
                        0.6f + random.nextFloat() * 1.5f,
                        random.nextFloat() * (float) Math.PI * 2f});
            }
            for (int i = 0; i < 28; i++) {
                embers.add(new Ember(random));
            }
            timer = new Timer(90, e -> {
                time += 0.07f;
                for (Ember ember : embers) ember.advance();
                repaint();
            });
            timer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            g2.setPaint(new GradientPaint(0, 0, new Color(9, 12, 22), 0, h, new Color(25, 28, 39)));
            g2.fillRect(0, 0, w, h);

            // moon, kept inside the header strip so the cards do not cut it
            float moonX = w * 0.865f;
            float moonY = 74f;
            float moonRadius = 38f;
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(moonX, moonY), 200f,
                    new float[]{0f, 1f}, new Color[]{new Color(246, 232, 196, 46), new Color(246, 232, 196, 0)}));
            g2.fillRect(0, 0, w, h);
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(moonX - 10f, moonY - 8f), moonRadius,
                    new float[]{0f, 1f}, new Color[]{new Color(250, 243, 222), new Color(203, 196, 178)}));
            g2.fill(new Ellipse2D.Float(moonX - moonRadius, moonY - moonRadius,
                    moonRadius * 2f, moonRadius * 2f));
            g2.setColor(new Color(160, 152, 138, 60));
            g2.fill(new Ellipse2D.Float(moonX - 22f, moonY - 20f, 17f, 15f));
            g2.fill(new Ellipse2D.Float(moonX + 4f, moonY + 5f, 22f, 18f));

            // stars
            for (float[] star : stars) {
                float alpha = 0.35f + 0.65f * (float) Math.abs(Math.sin(time * 0.8f + star[3]));
                int a = (int) (alpha * 170);
                g2.setColor(new Color(255, 250, 235, a));
                float sx = star[0] * w;
                float sy = star[1] * h;
                float size = star[2];
                g2.fill(new Ellipse2D.Float(sx, sy, size, size));
                if (size > 1.8f) {
                    g2.setColor(new Color(255, 250, 235, a / 4));
                    g2.fill(new Ellipse2D.Float(sx - size, sy + size * 0.3f, size * 3, size * 0.6f));
                    g2.fill(new Ellipse2D.Float(sx + size * 0.3f, sy - size, size * 0.6f, size * 3));
                }
            }

            // ridges
            drawRidge(g2, w, h, h * 0.56f, h * 0.05f, 0.0075f, 0.4f,
                    new Color(34, 42, 61), new Color(18, 23, 34));
            drawRidge(g2, w, h, h * 0.68f, h * 0.06f, 0.0055f, 2.1f,
                    new Color(24, 30, 45), new Color(13, 16, 25));
            drawRidge(g2, w, h, h * 0.82f, h * 0.05f, 0.0042f, 4.3f,
                    new Color(14, 18, 27), new Color(8, 10, 16));

            // low mist
            g2.setPaint(new GradientPaint(0, h * 0.66f, new Color(190, 202, 220, 0),
                    0, h * 0.80f, new Color(190, 202, 220, 24)));
            g2.fillRect(0, (int) (h * 0.66f), w, (int) (h * 0.16f));

            // embers
            for (Ember ember : embers) {
                float x = ember.x * w;
                float y = ember.y * h;
                float fade = (float) Math.sin(Math.min(1f, Math.max(0f, ember.y)) * Math.PI);
                int alpha = (int) (90 * fade);
                if (alpha <= 2) continue;
                g2.setPaint(new RadialGradientPaint(new Point2D.Float(x, y), ember.size * 4f,
                        new float[]{0f, 1f},
                        new Color[]{new Color(238, 176, 98, alpha / 3), new Color(238, 176, 98, 0)}));
                g2.fill(new Ellipse2D.Float(x - ember.size * 4f, y - ember.size * 4f,
                        ember.size * 8f, ember.size * 8f));
                g2.setColor(new Color(255, 214, 150, alpha));
                g2.fill(new Ellipse2D.Float(x, y, ember.size, ember.size));
            }

            // vignette
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(w / 2f, h * 0.46f),
                    Math.max(w, h) * 0.80f, new float[]{0f, 0.5f, 1f},
                    new Color[]{new Color(4, 6, 10, 0), new Color(4, 6, 10, 40), new Color(4, 6, 10, 200)}));
            g2.fillRect(0, 0, w, h);

            // gold frame
            g2.setColor(new Color(226, 190, 116, 55));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new RoundRectangle2D.Float(11, 11, w - 22, h - 22, 20, 20));
            g2.setColor(new Color(226, 190, 116, 90));
            for (int[] corner : new int[][]{{11, 11}, {w - 11, 11}, {11, h - 11}, {w - 11, h - 11}}) {
                Path2D diamond = new Path2D.Float();
                diamond.moveTo(corner[0], corner[1] - 1);
                diamond.lineTo(corner[0] + 5, corner[1]);
                diamond.lineTo(corner[0], corner[1] + 5);
                diamond.lineTo(corner[0] - 5, corner[1]);
                diamond.closePath();
                g2.fill(diamond);
            }

            g2.dispose();
        }

        private void drawRidge(Graphics2D g2, int w, int h, float baseY, float amplitude,
                               float frequency, float phase, Color top, Color bottom) {
            Path2D ridge = new Path2D.Float();
            for (int x = 0; x <= w; x += 6) {
                double y = baseY + Math.sin(x * frequency + phase) * amplitude
                        + Math.sin(x * frequency * 2.7f + phase * 1.7f) * amplitude * 0.35;
                if (x == 0) ridge.moveTo(x, y);
                else ridge.lineTo(x, y);
            }
            ridge.lineTo(w, h);
            ridge.lineTo(0, h);
            ridge.closePath();
            g2.setPaint(new GradientPaint(0, baseY - amplitude, top, 0, h, bottom));
            g2.fill(ridge);
        }

    }

    /** A drifting ember particle. */
    private static final class Ember {
        private final Random random;
        float x;
        float y;
        float speed;
        float size;
        float drift;
        float phase;

        Ember(Random random) {
            this.random = random;
            x = random.nextFloat();
            y = random.nextFloat();
            speed = 0.0009f + random.nextFloat() * 0.0016f;
            size = 1.2f + random.nextFloat() * 1.8f;
            drift = 0.0004f + random.nextFloat() * 0.0008f;
            phase = random.nextFloat() * (float) Math.PI * 2f;
        }

        void advance() {
            y -= speed;
            x += drift * (float) Math.sin(phase + y * 12f);
            if (y < -0.05f) {
                y = 1.05f;
                x = random.nextFloat();
            }
        }
    }

    /** Headline with a gold gradient and a flanked subtitle. */
    private final class TitleBlock extends JComponent {
        TitleBlock() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            Font titleFont = serif(Font.BOLD, 40);
            g2.setFont(titleFont);
            FontMetrics titleMetrics = g2.getFontMetrics();
            String title = "FANTASY QUEST";
            float tracking = 6f;
            float titleWidth = spacedWidth(titleMetrics, title, tracking);
            float titleX = (w - titleWidth) / 2f;
            float titleY = 56f;

            drawSpaced(g2, title, titleX + 1.5f, titleY + 3f, tracking, titleFont, new Color(0, 0, 0, 160));
            g2.setPaint(new GradientPaint(0, titleY - titleMetrics.getAscent(),
                    new Color(252, 236, 194), 0, titleY + 6f, new Color(190, 139, 66)));
            drawSpaced(g2, title, titleX, titleY, tracking, titleFont,
                    new GradientPaint(0, titleY - titleMetrics.getAscent(),
                            new Color(252, 236, 194), 0, titleY + 6f, new Color(190, 139, 66)));

            Font subtitleFont = sans(Font.BOLD, 11);
            g2.setFont(subtitleFont);
            FontMetrics subtitleMetrics = g2.getFontMetrics();
            String subtitle = "MONSTER ENCOUNTERS";
            float subtitleTracking = 4.5f;
            float subtitleWidth = spacedWidth(subtitleMetrics, subtitle, subtitleTracking);
            float subtitleX = (w - subtitleWidth) / 2f;
            float subtitleY = 82f;

            drawSpaced(g2, subtitle, subtitleX, subtitleY, subtitleTracking, subtitleFont,
                    new Color(178, 186, 200, 200));

            float lineY = subtitleY - 4f;
            g2.setStroke(new BasicStroke(1f));
            g2.setPaint(new GradientPaint(16, 0, new Color(226, 190, 116, 0),
                    subtitleX - 26f, 0, new Color(226, 190, 116, 80)));
            g2.draw(new Line2D.Float(16, lineY, subtitleX - 26f, lineY));
            g2.setPaint(new GradientPaint(subtitleX + subtitleWidth + 26f, 0, new Color(226, 190, 116, 80),
                    w - 16f, 0, new Color(226, 190, 116, 0)));
            g2.draw(new Line2D.Float(subtitleX + subtitleWidth + 26f, lineY, w - 16f, lineY));

            g2.setColor(new Color(226, 190, 116, 120));
            for (float dotX : new float[]{subtitleX - 16f, subtitleX + subtitleWidth + 16f}) {
                Path2D diamond = new Path2D.Float();
                diamond.moveTo(dotX, lineY - 3f);
                diamond.lineTo(dotX + 3f, lineY);
                diamond.lineTo(dotX, lineY + 3f);
                diamond.lineTo(dotX - 3f, lineY);
                diamond.closePath();
                g2.fill(diamond);
            }

            g2.dispose();
        }
    }

    /** Translucent rounded panel with a small gold caption. */
    private final class CardPanel extends JPanel {
        private final String caption;

        CardPanel(String caption, LayoutManager layout) {
            super(layout);
            this.caption = caption;
            setOpaque(false);
            setBorder(new EmptyBorder(38, 18, 16, 18));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 18, 18);

            g2.setPaint(new GradientPaint(0, 0, new Color(32, 37, 50, 206),
                    0, h, new Color(15, 18, 26, 222)));
            g2.fill(shape);

            g2.setPaint(new GradientPaint(0, 0, new Color(255, 255, 255, 22),
                    0, h * 0.7f, new Color(255, 255, 255, 0)));
            g2.fill(shape);

            g2.setStroke(new BasicStroke(1f));
            g2.setColor(new Color(226, 190, 116, 58));
            g2.draw(shape);

            if (caption != null) {
                Font captionFont = sans(Font.BOLD, 11);
                drawSpaced(g2, caption, 18f, 26f, 2.2f, captionFont, new Color(226, 190, 116, 205));
                g2.setPaint(new GradientPaint(18, 0, new Color(226, 190, 116, 60),
                        w - 18f, 0, new Color(226, 190, 116, 0)));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new Line2D.Float(18, 33, w - 18, 33));
            }
            g2.dispose();
        }
    }

    /** Rounded button with gradient, hover sheen and a small drawn icon. */
    private final class GlowButton extends JButton {
        enum Glyph { SWORD, BAG, PLUS, REFRESH }

        private final boolean primary;
        private final Glyph glyph;
        private final Timer glowTimer;
        private float phase;
        private boolean hovered;

        GlowButton(String text, Glyph glyph, boolean primary) {
            super(text);
            this.glyph = glyph;
            this.primary = primary;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(sans(Font.BOLD, 13));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
            glowTimer = new Timer(60, e -> {
                phase += 0.13f;
                if (primary || hovered) repaint();
            });
            glowTimer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int arc = 14;
            boolean pressed = getModel().isPressed() && getModel().isArmed();

            Color top;
            Color bottom;
            if (primary) {
                top = hovered ? new Color(234, 140, 86) : new Color(214, 106, 66);
                bottom = hovered ? new Color(176, 60, 45) : new Color(144, 43, 35);
            } else {
                top = hovered ? new Color(54, 61, 77) : new Color(38, 43, 56);
                bottom = hovered ? new Color(34, 39, 51) : new Color(23, 27, 37);
            }
            if (pressed) {
                top = top.darker();
                bottom = bottom.darker();
            }

            RoundRectangle2D shape = new RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, arc, arc);
            g2.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
            g2.fill(shape);

            if (primary) {
                float glow = 0.5f + 0.5f * (float) Math.sin(phase);
                int alpha = (int) (14 + 18 * glow + (hovered ? 18 : 0));
                g2.setPaint(new RadialGradientPaint(new Point2D.Float(w * 0.5f, h * 0.95f),
                        w * 0.62f, new float[]{0f, 1f},
                        new Color[]{new Color(255, 178, 118, alpha), new Color(255, 178, 118, 0)}));
                g2.fill(shape);
            }

            g2.setPaint(new GradientPaint(0, 1, new Color(255, 255, 255, primary ? 62 : 34),
                    0, h * 0.6f, new Color(255, 255, 255, 0)));
            g2.fill(shape);

            g2.setStroke(new BasicStroke(1.2f));
            g2.setColor(primary ? new Color(255, 199, 152, 130) : new Color(226, 190, 116, 65));
            g2.draw(shape);

            Font font = getFont();
            g2.setFont(font);
            FontMetrics metrics = g2.getFontMetrics();
            String text = getText();
            Color textColor = primary ? new Color(255, 244, 232) : new Color(224, 208, 178);
            int glyphSize = 15;
            int gap = 9;
            int contentWidth = glyphSize + gap + metrics.stringWidth(text);
            float startX = (w - contentWidth) / 2f;
            float baseline = (h - metrics.getHeight()) / 2f + metrics.getAscent();

            drawGlyph(g2, startX, baseline - 12f, glyphSize, textColor);
            g2.setColor(textColor);
            g2.drawString(text, startX + glyphSize + gap, baseline);

            g2.dispose();
        }

        private void drawGlyph(Graphics2D g2, float x, float y, float size, Color color) {
            Graphics2D g = (Graphics2D) g2.create();
            g.translate(x, y);
            g.scale(size / 16f, size / 16f);
            g.setColor(color);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (glyph) {
                case SWORD -> {
                    g.draw(new Line2D.Float(14f, 1.5f, 5.5f, 10f));
                    g.draw(new Line2D.Float(2.5f, 7.5f, 8.5f, 13.5f));
                    g.draw(new Line2D.Float(4.5f, 11.5f, 2f, 14.5f));
                }
                case BAG -> {
                    g.draw(new RoundRectangle2D.Float(2.5f, 6.5f, 11f, 8.5f, 4f, 4f));
                    g.draw(new RoundRectangle2D.Float(2.5f, 6.5f, 11f, 4f, 3f, 3f));
                    g.draw(new Arc2D.Float(5f, 1.5f, 6f, 6f, 0, 180, Arc2D.OPEN));
                }
                case PLUS -> {
                    g.draw(new Line2D.Float(8f, 2.5f, 8f, 13.5f));
                    g.draw(new Line2D.Float(2.5f, 8f, 13.5f, 8f));
                }
                case REFRESH -> {
                    g.draw(new Arc2D.Float(2.5f, 2.5f, 11f, 11f, 55, 265, Arc2D.OPEN));
                    Path2D arrow = new Path2D.Float();
                    arrow.moveTo(13.2f, 1.6f);
                    arrow.lineTo(15.2f, 6.2f);
                    arrow.lineTo(10.4f, 6.2f);
                    arrow.closePath();
                    g.fill(arrow);
                }
            }
            g.dispose();
        }
    }

    /** Three coins with the current purse values. */
    private final class CoinStrip extends JComponent {
        CoinStrip() {
            setOpaque(false);
            setPreferredSize(new Dimension(320, 44));
            setMinimumSize(new Dimension(200, 40));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            ArrayList<Integer> currency = player.getCurrency();
            String[] tags = {"G", "S", "C"};
            Color[] colors = {
                    new Color(233, 199, 112),
                    new Color(202, 212, 224),
                    new Color(204, 128, 84)};

            int diameter = 26;
            int y = (getHeight() - diameter) / 2;
            float x = 2f;

            Font tagFont = sans(Font.BOLD, 10);
            Font valueFont = sans(Font.BOLD, 19);

            for (int i = 0; i < 3 && i < currency.size(); i++) {
                g2.setPaint(new RadialGradientPaint(
                        new Point2D.Float(x + diameter * 0.36f, y + diameter * 0.3f), diameter,
                        new float[]{0f, 1f},
                        new Color[]{colors[i].brighter(), colors[i].darker()}));
                g2.fill(new Ellipse2D.Float(x, y, diameter, diameter));
                g2.setColor(new Color(24, 18, 10, 110));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new Ellipse2D.Float(x + 0.6f, y + 0.6f, diameter - 1.2f, diameter - 1.2f));

                g2.setFont(tagFont);
                FontMetrics tagMetrics = g2.getFontMetrics();
                g2.setColor(new Color(54, 38, 16, 220));
                g2.drawString(tags[i], x + (diameter - tagMetrics.stringWidth(tags[i])) / 2f,
                        y + diameter / 2f + tagMetrics.getAscent() / 2f - 1f);

                g2.setFont(valueFont);
                FontMetrics valueMetrics = g2.getFontMetrics();
                String value = String.valueOf(currency.get(i));
                g2.setColor(PARCHMENT);
                g2.drawString(value, x + diameter + 9f,
                        y + diameter / 2f + valueMetrics.getAscent() / 2f - 2f);
                x += diameter + 9f + valueMetrics.stringWidth(value) + 22f;
            }
            g2.dispose();
        }
    }

    /** A leather satchel and the total number of items carried. */
    private final class ItemBadge extends JComponent {
        ItemBadge() {
            setOpaque(false);
            setPreferredSize(new Dimension(240, 44));
            setMinimumSize(new Dimension(160, 40));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int total = 0;
            for (int amount : player.getItems().values()) {
                total += amount;
            }

            int size = 30;
            float x = 2f;
            float y = (getHeight() - size) / 2f;

            g2.setPaint(new RadialGradientPaint(new Point2D.Float(x + size * 0.35f, y + size * 0.3f),
                    size, new float[]{0f, 1f},
                    new Color[]{new Color(146, 102, 60), new Color(76, 50, 30)}));
            g2.fill(new RoundRectangle2D.Float(x, y + 9f, 26f, 19f, 8f, 8f));
            g2.setPaint(new GradientPaint(0, y + 8f, new Color(178, 128, 76), 0, y + 16f,
                    new Color(96, 64, 38)));
            g2.fill(new RoundRectangle2D.Float(x, y + 8f, 26f, 9f, 6f, 6f));
            g2.setColor(new Color(226, 190, 116, 150));
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Arc2D.Float(x + 6f, y + 1f, 14f, 14f, 0, 180, Arc2D.OPEN));
            g2.setColor(new Color(233, 199, 112));
            g2.fill(new RoundRectangle2D.Float(x + 11f, y + 13f, 4f, 6f, 2f, 2f));

            Font valueFont = sans(Font.BOLD, 19);
            g2.setFont(valueFont);
            FontMetrics valueMetrics = g2.getFontMetrics();
            String value = String.valueOf(total);
            float textX = x + 38f;
            float baseline = getHeight() / 2f + valueMetrics.getAscent() / 2f - 2f;
            g2.setColor(PARCHMENT);
            g2.drawString(value, textX, baseline);

            Font tagFont = sans(Font.BOLD, 10);
            g2.setFont(tagFont);
            FontMetrics tagMetrics = g2.getFontMetrics();
            g2.setColor(new Color(178, 186, 200, 210));
            g2.drawString(total == 1 ? "ITEM" : "ITEMS",
                    textX + valueMetrics.stringWidth(value) + 7f,
                    baseline - 1f);
            g2.dispose();
        }
    }

    /** Circular medallion with a drawn monster silhouette. */
    private final class MonsterEmblem extends JComponent {
        private Monster monster;

        MonsterEmblem() {
            setOpaque(false);
        }

        void setMonster(Monster monster) {
            this.monster = monster;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float radius = Math.min(getWidth(), getHeight()) / 2f - 4f;
            Color tint = tintFor(monster);

            g2.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy), radius,
                    new float[]{0f, 1f},
                    new Color[]{new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 65),
                            new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 0)}));
            g2.fill(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2f, radius * 2f));

            g2.setPaint(new RadialGradientPaint(new Point2D.Float(cx, cy - radius * 0.4f), radius * 1.35f,
                    new float[]{0f, 1f},
                    new Color[]{new Color(31, 37, 51), new Color(8, 10, 16)}));
            g2.fill(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2f, radius * 2f));

            g2.setPaint(new GradientPaint(0, cy - radius, GOLD, 0, cy + radius,
                    new Color(120, 92, 48)));
            g2.setStroke(new BasicStroke(2.2f));
            g2.draw(new Ellipse2D.Float(cx - radius + 1f, cy - radius + 1f,
                    radius * 2f - 2f, radius * 2f - 2f));
            g2.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 60));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new Ellipse2D.Float(cx - radius + 7f, cy - radius + 7f,
                    radius * 2f - 14f, radius * 2f - 14f));

            drawSilhouette(g2, cx, cy, radius);
            g2.dispose();
        }

        private void drawSilhouette(Graphics2D g2, float cx, float cy, float radius) {
            Graphics2D g = (Graphics2D) g2.create();
            g.translate(cx, cy + radius * 0.03f);
            float scale = radius / 44f;
            g.scale(scale, scale);
            g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            Color tint = tintFor(monster);
            Color body = new Color(9, 11, 16, 248);
            Color rim = new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 135);
            String name = monster == null ? "" : monster.getName().toLowerCase();
            float eyeAlpha = monster == null ? 0 : 1;

            if (name.contains("skeleton")) {
                Path2D skull = new Path2D.Float();
                skull.append(new Ellipse2D.Float(-21, -30, 42, 40), false);
                skull.append(new RoundRectangle2D.Float(-14, 2, 28, 20, 12, 10), false);
                g.setPaint(new GradientPaint(0, -30, new Color(244, 240, 228),
                        0, 22, new Color(178, 172, 156)));
                g.fill(skull);
                g.setColor(new Color(46, 44, 42, 160));
                g.setStroke(new BasicStroke(1.2f));
                g.draw(skull);

                g.setColor(new Color(20, 22, 28));
                g.fill(new Ellipse2D.Float(-16, -18, 13, 14));
                g.fill(new Ellipse2D.Float(3, -18, 13, 14));
                g.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(),
                        (int) (170 * eyeAlpha)));
                g.fill(new Ellipse2D.Float(-13, -15, 4, 4));
                g.fill(new Ellipse2D.Float(6, -15, 4, 4));

                Path2D nose = new Path2D.Float();
                nose.moveTo(-3, -3);
                nose.lineTo(3, -3);
                nose.lineTo(0, 4);
                nose.closePath();
                g.setColor(new Color(26, 26, 30));
                g.fill(nose);

                g.setColor(new Color(28, 28, 32, 210));
                g.setStroke(new BasicStroke(2f));
                for (int tooth = -9; tooth <= 9; tooth += 6) {
                    g.draw(new Line2D.Float(tooth, 7, tooth, 20));
                }
                g.setColor(new Color(28, 28, 32, 150));
                g.setStroke(new BasicStroke(1.4f));
                g.draw(new Line2D.Float(-12, 14, 12, 14));
            } else if (name.contains("goblin")) {
                Path2D head = new Path2D.Float();
                head.moveTo(-16, -13);
                head.curveTo(-16, -30, -6, -34, 0, -34);
                head.curveTo(6, -34, 16, -30, 16, -13);
                head.curveTo(16, 0, 10, 6, 0, 19);
                head.curveTo(-10, 6, -16, 0, -16, -13);
                head.closePath();
                head.moveTo(-14, -11);
                head.lineTo(-30, -26);
                head.quadTo(-29, -6, -13, 0);
                head.closePath();
                head.moveTo(14, -11);
                head.lineTo(30, -26);
                head.quadTo(29, -6, 13, 0);
                head.closePath();
                g.setColor(body);
                g.fill(head);
                g.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 105));
                g.draw(head);

                g.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(),
                        (int) (235 * eyeAlpha)));
                g.fill(new Ellipse2D.Float(-12, -18, 10, 8));
                g.fill(new Ellipse2D.Float(2, -18, 10, 8));
                g.setColor(new Color(6, 10, 8, 235));
                g.fill(new Ellipse2D.Float(-8.5f, -16, 3.5f, 4.5f));
                g.fill(new Ellipse2D.Float(5f, -16, 3.5f, 4.5f));

                g.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 105));
                g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Float(-6, 8, 6, 8));
            } else if (name.contains("orc")) {
                Path2D head = new Path2D.Float();
                head.moveTo(-26, -6);
                head.curveTo(-26, -27, -14, -33, 0, -33);
                head.curveTo(14, -33, 26, -27, 26, -6);
                head.curveTo(26, 4, 21, 10, 19, 17);
                head.curveTo(17, 24, 9, 27, 0, 27);
                head.curveTo(-9, 27, -17, 24, -19, 17);
                head.curveTo(-21, 10, -26, 4, -26, -6);
                head.closePath();
                g.setColor(body);
                g.fill(head);
                g.setColor(rim);
                g.draw(head);

                g.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 110));
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Float(-21, -16, -6, -19));
                g.draw(new Line2D.Float(6, -19, 21, -16));

                g.setColor(new Color(238, 152, 92, (int) (240 * eyeAlpha)));
                g.fill(new Ellipse2D.Float(-16, -13, 10, 7));
                g.fill(new Ellipse2D.Float(6, -13, 10, 7));
                g.setColor(new Color(12, 8, 6, 225));
                g.fill(new Ellipse2D.Float(-12, -13, 3, 7));
                g.fill(new Ellipse2D.Float(9, -13, 3, 7));

                g.setColor(new Color(228, 220, 196, 80));
                g.fill(new Ellipse2D.Float(-5, 1, 4, 3));
                g.fill(new Ellipse2D.Float(2, 1, 4, 3));

                g.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 90));
                g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Float(-9, 10, 9, 10));

                g.setColor(new Color(228, 220, 196));
                Path2D leftTusk = new Path2D.Float();
                leftTusk.moveTo(-16, 13);
                leftTusk.lineTo(-10, 13);
                leftTusk.lineTo(-13, -1);
                leftTusk.closePath();
                g.fill(leftTusk);
                Path2D rightTusk = new Path2D.Float();
                rightTusk.moveTo(10, 13);
                rightTusk.lineTo(16, 13);
                rightTusk.lineTo(13, -1);
                rightTusk.closePath();
                g.fill(rightTusk);
            } else {
                Path2D hood = new Path2D.Float();
                hood.moveTo(0, -30);
                hood.curveTo(20, -30, 25, -8, 20, 22);
                hood.lineTo(-20, 22);
                hood.curveTo(-25, -8, -20, -30, 0, -30);
                hood.closePath();
                g.setColor(body);
                g.fill(hood);
                g.setColor(rim);
                g.draw(hood);

                g.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 40));
                g.fill(new Ellipse2D.Float(-9, -8, 18, 22));

                if (monster == null) {
                    g.setColor(new Color(226, 190, 116, 190));
                    g.setFont(serif(Font.BOLD, 46));
                    FontMetrics metrics = g.getFontMetrics();
                    g.drawString("?", -metrics.stringWidth("?") / 2f, 16f);
                }
            }
            g.dispose();
        }

    }

    /** Slim gold scrollbar. */
    private static final class ThinScrollBarUI extends BasicScrollBarUI {
        @Override
        protected JButton createDecreaseButton(int orientation) {
            return emptyButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return emptyButton();
        }

        private JButton emptyButton() {
            JButton button = new JButton();
            Dimension zero = new Dimension(0, 0);
            button.setPreferredSize(zero);
            button.setMinimumSize(zero);
            button.setMaximumSize(zero);
            return button;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            // no track
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !c.isEnabled()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(226, 190, 116, 85));
            g2.fill(new RoundRectangle2D.Float(thumbBounds.x + 2, thumbBounds.y + 2,
                    thumbBounds.width - 4, thumbBounds.height - 4, 8, 8));
            g2.dispose();
        }

        @Override
        protected Dimension getMinimumThumbSize() {
            return new Dimension(8, 28);
        }
    }

    // ------------------------------------------------------------------- main
    public static void main(String[] args) {
        GameAI gameAI = new GameAI();
        gameAI.addRandom();
        Player player = new Player();
        SwingUtilities.invokeLater(() -> {
            FantasyQuestGUI gui = new FantasyQuestGUI(gameAI, player);
            gui.setVisible(true);
        });
    }
}
