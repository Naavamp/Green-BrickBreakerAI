package org.example;

import javax.swing.AbstractAction;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.nio.file.Files;

final class GamePanel extends JPanel {
    private final GameModel model = new GameModel();
    private boolean leftPressed;
    private boolean rightPressed;
    private boolean aiEnabled;
    private PaddleAI paddleAI;

    GamePanel() {
        setPreferredSize(new java.awt.Dimension(GameConfig.WIDTH, GameConfig.HEIGHT));
        setFocusable(true);
        installControls();
        if (Files.isRegularFile(PaddleAI.DEFAULT_MODEL_PATH)) {
            try {
                paddleAI = PaddleAI.load(PaddleAI.DEFAULT_MODEL_PATH);
                aiEnabled = true;
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(this,
                        "Could not load the AI model: " + exception.getMessage(),
                        "AI model error", JOptionPane.ERROR_MESSAGE);
            }
        }
        new Timer(16, event -> {
            if (aiEnabled) {
                PaddleAI.Action action = paddleAI.chooseAction(model);
                model.update(action == PaddleAI.Action.LEFT, action == PaddleAI.Action.RIGHT);
            } else {
                model.update(leftPressed, rightPressed);
            }
            repaint();
        }).start();
    }

    private void installControls() {
        bind("pressed LEFT", "left-pressed", () -> leftPressed = true);
        bind("released LEFT", "left-released", () -> leftPressed = false);
        bind("pressed RIGHT", "right-pressed", () -> rightPressed = true);
        bind("released RIGHT", "right-released", () -> rightPressed = false);
        bind("pressed R", "restart", model::restart);
        bind("pressed A", "toggle-ai", this::toggleAI);
    }

    private void toggleAI() {
        if (!aiEnabled) {
            if (!Files.isRegularFile(PaddleAI.DEFAULT_MODEL_PATH)) {
                JOptionPane.showMessageDialog(this,
                        "Train an agent first with .\\gradlew.bat trainAI.",
                        "AI model not found", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            try {
                paddleAI = PaddleAI.load(PaddleAI.DEFAULT_MODEL_PATH);
            } catch (RuntimeException exception) {
                JOptionPane.showMessageDialog(this,
                        "Could not load the AI model: " + exception.getMessage(),
                        "AI model error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }
        aiEnabled = !aiEnabled;
        leftPressed = false;
        rightPressed = false;
    }

    private void bind(String keyStroke, String name, Runnable action) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keyStroke), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paintBackground(g);
        paintHud(g);
        paintArena(g);
        paintAIStatus(g);
        paintBricks(g);
        paintPaddle(g);
        paintBall(g);
        paintOverlay(g);
        g.dispose();
    }

    private void paintBackground(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(18, 24, 48),
                GameConfig.WIDTH, GameConfig.HEIGHT, new Color(30, 36, 68)));
        g.fillRect(0, 0, GameConfig.WIDTH, GameConfig.HEIGHT);
        g.setColor(new Color(255, 255, 255, 12));
        for (int i = 0; i < 36; i++) {
            int x = (i * 193 + 37) % GameConfig.WIDTH;
            int y = (i * 127 + 21) % GameConfig.HEIGHT;
            g.fill(new Ellipse2D.Double(x, y, 2, 2));
        }
    }

    private void paintHud(Graphics2D g) {
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.setColor(Color.WHITE);
        g.drawString("BRICK BREAKER", GameConfig.ARENA_LEFT, 43);
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.setColor(new Color(185, 194, 221));
        g.drawString("ARROWS TO MOVE  ·  A: " + (aiEnabled ? "AI ON" : "AI OFF")
                        + "  ·  R TO RESTART",
                GameConfig.ARENA_LEFT, 66);

        drawStat(g, "SCORE", String.format("%04d", model.getScore()), 645);
        drawStat(g, "LIVES", "\u2665  ".repeat(model.getLives()).trim(), 775);
    }

    private void paintAIStatus(Graphics2D g) {
        if (!aiEnabled || paddleAI == null) {
            return;
        }

        PaddleAI.Action action = paddleAI.getLastAction();
        if (action == null) {
            return;
        }

        double[] outputs = paddleAI.getLastOutputs();
        g.setFont(new Font("Monospaced", Font.BOLD, 11));
        g.setColor(new Color(168, 218, 255));
        g.drawString(String.format("AI: %-5s | LEFT %.3f  RIGHT %.3f  STAY %.3f",
                action, outputs[0], outputs[1], outputs[2]),
                GameConfig.ARENA_LEFT, GameConfig.ARENA_TOP - 3);
    }

    private void drawStat(Graphics2D g, String label, String value, int x) {
        g.setFont(new Font("SansSerif", Font.BOLD, 10));
        g.setColor(new Color(157, 170, 207));
        g.drawString(label, x, 29);
        g.setFont(new Font("SansSerif", Font.BOLD, 17));
        g.setColor(Color.WHITE);
        g.drawString(value, x, 52);
    }

    private void paintArena(Graphics2D g) {
        int x = GameConfig.ARENA_LEFT - 12;
        int y = GameConfig.ARENA_TOP - 18;
        int width = GameConfig.ARENA_RIGHT - GameConfig.ARENA_LEFT + 24;
        int height = GameConfig.ARENA_BOTTOM - GameConfig.ARENA_TOP + 44;
        g.setColor(new Color(9, 14, 33, 155));
        g.fill(new RoundRectangle2D.Double(x, y, width, height, 18, 18));
        g.setColor(new Color(125, 145, 198, 70));
        g.setStroke(new BasicStroke(1));
        g.draw(new RoundRectangle2D.Double(x, y, width, height, 18, 18));
    }

    private void paintBricks(Graphics2D g) {
        for (Brick brick : model.getBricks()) {
            Color color = brick.getColor();
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 55));
            g.fill(new RoundRectangle2D.Double(brick.getX(), brick.getY() + 3,
                    brick.getWidth(), brick.getHeight(), 9, 9));
            g.setPaint(new GradientPaint((float) brick.getX(), (float) brick.getY(),
                    color.brighter(), (float) brick.getX(),
                    (float) (brick.getY() + brick.getHeight()), color));
            g.fill(new RoundRectangle2D.Double(brick.getX(), brick.getY(),
                    brick.getWidth(), brick.getHeight(), 9, 9));
            if (brick == model.getTargetBrick()) {
                g.setColor(new Color(255, 242, 125, 55));
                g.fill(new RoundRectangle2D.Double(brick.getX() - 5, brick.getY() - 5,
                        brick.getWidth() + 10, brick.getHeight() + 10, 13, 13));
                g.setColor(new Color(255, 250, 190));
                g.setStroke(new BasicStroke(3));
                g.draw(new RoundRectangle2D.Double(brick.getX() - 3, brick.getY() - 3,
                        brick.getWidth() + 6, brick.getHeight() + 6, 12, 12));
                g.setFont(new Font("SansSerif", Font.BOLD, 9));
                g.drawString("AIM", (float) brick.getX() + 5, (float) brick.getY() - 5);
            }
        }
    }

    private void paintPaddle(Graphics2D g) {
        Paddle paddle = model.getPaddle();
        double x = paddle.getX();
        double y = paddle.getY();
        g.setColor(new Color(97, 161, 255, 70));
        g.fill(new RoundRectangle2D.Double(x - 4, y - 3,
                paddle.getWidth() + 8, paddle.getHeight() + 8, 15, 15));
        g.setPaint(new GradientPaint((float) x, (float) y, new Color(145, 196, 255),
                (float) x, (float) (y + paddle.getHeight()), new Color(69, 130, 255)));
        g.fill(new RoundRectangle2D.Double(x, y,
                paddle.getWidth(), paddle.getHeight(), 12, 12));
    }

    private void paintBall(Graphics2D g) {
        Ball ball = model.getBall();
        double x = ball.getX();
        double y = ball.getY();
        g.setColor(new Color(255, 255, 255, 45));
        g.fill(new Ellipse2D.Double(x - 5, y - 5,
                GameConfig.BALL_SIZE + 10, GameConfig.BALL_SIZE + 10));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(x, y, GameConfig.BALL_SIZE, GameConfig.BALL_SIZE));
    }

    private void paintOverlay(Graphics2D g) {
        String title;
        String message;
        switch (model.getState()) {
            case RUNNING:
                return;
            case WON:
                title = "YOU CLEARED THE BOARD!";
                message = "Press R to play again";
                break;
            case LOST:
                title = "GAME OVER";
                message = "Press R to try again";
                break;
            default:
                return;
        }

        g.setColor(new Color(11, 16, 36, 185));
        g.fill(new RoundRectangle2D.Double(235, 280, 430, 112, 22, 22));
        g.setColor(new Color(117, 146, 214, 110));
        g.draw(new RoundRectangle2D.Double(235, 280, 430, 112, 22, 22));

        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        g.setColor(Color.WHITE);
        drawCentered(g, title, GameConfig.WIDTH / 2, 326);
        g.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g.setColor(new Color(191, 202, 232));
        drawCentered(g, message, GameConfig.WIDTH / 2, 359);
    }

    private void drawCentered(Graphics2D g, String text, int centerX, int y) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, centerX - metrics.stringWidth(text) / 2, y);
    }
}
