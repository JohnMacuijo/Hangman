import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.input.KeyEvent;
import javafx.scene.effect.DropShadow;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.util.Duration;

import java.net.URL;
import java.util.*;

public class GameController implements Initializable {

    // ── FXML injections ────────────────────────────────────────────────────
    @FXML private Canvas     gallowsCanvas;
    @FXML private HBox       wordBox;
    @FXML private HBox       keyRow1;
    @FXML private HBox       keyRow2;
    @FXML private HBox       keyRow3;
    @FXML private Label      hintLabel;
    @FXML private Label      lengthLabel;
    @FXML private Label      attemptsLabel;
    @FXML private Label      statusLabel;
    @FXML private StackPane  dangerFill;
    @FXML private Button     newGameBtn;

    // ── Palette ────────────────────────────────────────────────────────────
    private static final Color BG        = Color.web("#0f0e17");
    private static final Color GALLOW    = Color.web("#3d3d5c");
    private static final Color PRIMARY   = Color.web("#ff8906");
    private static final Color DANGER    = Color.web("#f25f4c");
    private static final Color BODY_CLR  = Color.web("#fffffe");
    private static final Color MUTED     = Color.web("#a7a9be");

    // ── Words ──────────────────────────────────────────────────────────────
    private static final String[][] WORDS = {
        {"JAVASCRIPT", "Programming language"},
        {"ELEPHANT",   "Large land mammal"},
        {"GALAXY",     "Cosmic structure"},
        {"VOLCANO",    "Geological feature"},
        {"UMBRELLA",   "Rain protection"},
        {"DIAMOND",    "Precious stone"},
        {"PYRAMID",    "Ancient structure"},
        {"DOLPHIN",    "Ocean mammal"},
        {"CARNIVAL",   "Festive event"},
        {"CINNAMON",   "Common spice"},
        {"LABYRINTH",  "Complex maze"},
        {"HURRICANE",  "Tropical storm"},
        {"TELESCOPE",  "Stargazing tool"},
        {"ORCHESTRA",  "Musical ensemble"},
        {"PHANTOM",    "Ghostly apparition"},
        {"MYSTERY",    "Unsolved puzzle"},
        {"ECLIPSE",    "Celestial event"},
        {"SERPENT",    "Slithering creature"},
        {"AVALANCHE",  "Mountain hazard"},
        {"CROCODILE",  "Reptile apex predator"},
    };

    private static final int MAX_WRONG = 6;
    private static final String[] KB_ROWS = {"QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM"};

    // ── State ──────────────────────────────────────────────────────────────
    private String            word;
    private String            hint;
    private Set<Character>    guessed    = new HashSet<>();
    private int               wrongCount = 0;
    private Map<Character, Button> keyMap = new LinkedHashMap<>();

    // ══════════════════════════════════════════════════════════════════════
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        buildKeyboard();
        newRound();
    }

    // Called by HangmanApp after scene is set, to wire keyboard events
    public void attachKeyHandler(javafx.scene.Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            String text = e.getText().toUpperCase();
            if (text.length() == 1) {
                char c = text.charAt(0);
                if (c >= 'A' && c <= 'Z') handleGuess(c);
            }
        });
    }

    // ── New game button handler ────────────────────────────────────────────
    @FXML
    private void onNewGame() {
        newRound();
    }

    // ── Start a fresh round ────────────────────────────────────────────────
    private void newRound() {
        guessed.clear();
        wrongCount = 0;

        String[] pair = WORDS[new Random().nextInt(WORDS.length)];
        word = pair[0];
        hint = pair[1];

        hintLabel.setText(hint);
        lengthLabel.setText(word.length() + " letters");
        statusLabel.setText(" ");
        statusLabel.setStyle(statusLabel.getStyle().replaceAll("-fx-background-color:[^;]+;", "-fx-background-color: transparent;"));

        resetKeyboard();
        buildWordTiles();
        drawGallows();
        updateDangerBar();
        updateAttemptsLabel();
        newGameBtn.setText("↺  New Word");
    }

    // ── Guess a letter ─────────────────────────────────────────────────────
    private void handleGuess(char c) {
        if (isGameOver() || guessed.contains(c)) return;

        guessed.add(c);
        Button btn = keyMap.get(c);

        if (word.indexOf(c) >= 0) {
            // Correct guess
            if (btn != null) styleKeyCorrect(btn);
            refreshWordTiles();
            if (isWon()) endGame(true);
        } else {
            // Wrong guess
            if (btn != null) styleKeyWrong(btn);
            wrongCount++;
            drawGallows();
            updateDangerBar();
            updateAttemptsLabel();
            if (wrongCount >= MAX_WRONG) endGame(false);
        }
    }

    private boolean isWon() {
        for (char c : word.toCharArray())
            if (!guessed.contains(c)) return false;
        return true;
    }

    private boolean isGameOver() {
        return isWon() || wrongCount >= MAX_WRONG;
    }

    // ── End game ───────────────────────────────────────────────────────────
    private void endGame(boolean won) {
        disableAllKeys();
        newGameBtn.setText("▶  Play Again");

        if (won) {
            statusLabel.setText("🎉  Brilliant! You got it!");
            statusLabel.setStyle(
                "-fx-font-family: 'Arial'; -fx-font-size: 15px; -fx-font-weight: bold;" +
                "-fx-text-fill: #ff8906; -fx-background-color: rgba(255,137,6,0.15);" +
                "-fx-background-radius: 10; -fx-padding: 8 16 8 16;"
            );
        } else {
            statusLabel.setText("💀  Game over — the word was: " + word);
            statusLabel.setStyle(
                "-fx-font-family: 'Arial'; -fx-font-size: 15px; -fx-font-weight: bold;" +
                "-fx-text-fill: #f25f4c; -fx-background-color: rgba(242,95,76,0.15);" +
                "-fx-background-radius: 10; -fx-padding: 8 16 8 16;"
            );
            revealMissedLetters();
        }
    }

    // ── Word tile builders ─────────────────────────────────────────────────
    private void buildWordTiles() {
        wordBox.getChildren().clear();
        for (char c : word.toCharArray()) {
            StackPane tile = makeTile(c, false, false);
            wordBox.getChildren().add(tile);
        }
    }

    private void refreshWordTiles() {
        wordBox.getChildren().clear();
        for (char c : word.toCharArray()) {
            boolean known = guessed.contains(c);
            StackPane tile = makeTile(c, known, false);
            wordBox.getChildren().add(tile);
        }
    }

    private void revealMissedLetters() {
        wordBox.getChildren().clear();
        for (char c : word.toCharArray()) {
            boolean known  = guessed.contains(c);
            boolean missed = !known;
            StackPane tile = makeTile(c, known, missed);
            wordBox.getChildren().add(tile);
        }
    }

    private StackPane makeTile(char c, boolean known, boolean missed) {
        Label lbl = new Label(known || missed ? String.valueOf(c) : "");
        lbl.setFont(Font.font("Monospaced", FontWeight.BOLD, 20));
        lbl.setTextFill(known ? PRIMARY : DANGER);

        StackPane tile = new StackPane(lbl);
        tile.setPrefSize(38, 46);
        tile.setMinSize(38, 46);

        String bgColor   = known  ? "rgba(255,137,6,0.18)"  : missed ? "rgba(242,95,76,0.14)" : "rgba(255,255,255,0.05)";
        String border    = known  ? "#ff8906"                : missed ? "#f25f4c"               : "rgba(255,255,255,0.15)";

        tile.setStyle(
            "-fx-background-color: " + bgColor + ";" +
            "-fx-border-color: " + border + ";" +
            "-fx-border-width: 1.5;" +
            "-fx-border-radius: 8;" +
            "-fx-background-radius: 8;"
        );
        return tile;
    }

    // ── Keyboard builders ──────────────────────────────────────────────────
    private void buildKeyboard() {
        HBox[] rows = {keyRow1, keyRow2, keyRow3};
        for (int r = 0; r < KB_ROWS.length; r++) {
            for (char c : KB_ROWS[r].toCharArray()) {
                Button btn = makeKeyBtn(c);
                keyMap.put(c, btn);
                rows[r].getChildren().add(btn);
            }
        }
    }

    private Button makeKeyBtn(char c) {
        Button btn = new Button(String.valueOf(c));
        btn.setPrefSize(46, 46);
        btn.setFont(Font.font("Monospaced", FontWeight.BOLD, 13));
        styleKeyIdle(btn);
        btn.setOnAction(e -> handleGuess(c));

        btn.setOnMouseEntered(e -> { if (btn.isDisable() || isKeyUsed(c)) return; btn.setStyle(btn.getStyle() + "-fx-background-color: rgba(255,137,6,0.25);"); });
        btn.setOnMouseExited(e  -> { if (btn.isDisable() || isKeyUsed(c)) return; styleKeyIdle(btn); });
        return btn;
    }

    private boolean isKeyUsed(char c) { return guessed.contains(c); }

    private void styleKeyIdle(Button btn) {
        btn.setTextFill(Color.web("#fffffe"));
        btn.setStyle(
            "-fx-background-color: #16213e;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: rgba(255,255,255,0.10);" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 10;" +
            "-fx-cursor: hand;"
        );
    }

    private void styleKeyCorrect(Button btn) {
        btn.setTextFill(Color.web("#0f0e17"));
        btn.setStyle(
            "-fx-background-color: #ff8906;" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: #ff8906;" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 10;"
        );
        btn.setDisable(false); // keep visible but stop hover effects
    }

    private void styleKeyWrong(Button btn) {
        btn.setTextFill(Color.web("#555570"));
        btn.setStyle(
            "-fx-background-color: rgba(255,255,255,0.04);" +
            "-fx-background-radius: 10;" +
            "-fx-border-color: rgba(255,255,255,0.05);" +
            "-fx-border-width: 1;" +
            "-fx-border-radius: 10;"
        );
        btn.setDisable(true);
    }

    private void resetKeyboard() {
        for (Map.Entry<Character, Button> e : keyMap.entrySet()) {
            Button btn = e.getValue();
            btn.setDisable(false);
            styleKeyIdle(btn);
        }
    }

    private void disableAllKeys() {
        keyMap.values().forEach(btn -> btn.setDisable(true));
    }

    // ── Danger bar ─────────────────────────────────────────────────────────
    private void updateDangerBar() {
        double parentW = 340.0;
        double pct     = (double) wrongCount / MAX_WRONG;
        double fillW   = parentW * pct;

        String color = wrongCount <= 2 ? "#22c55e" : wrongCount <= 4 ? "#ff8906" : "#f25f4c";

        // Animate width change
        Timeline tl = new Timeline(new KeyFrame(Duration.millis(350),
            new KeyValue(dangerFill.prefWidthProperty(), fillW)
        ));
        tl.play();

        dangerFill.setStyle(
            "-fx-background-color: " + color + ";" +
            "-fx-background-radius: 6;"
        );
    }

    private void updateAttemptsLabel() {
        int left = MAX_WRONG - wrongCount;
        attemptsLabel.setText(left + " attempt" + (left == 1 ? "" : "s") + " left");
    }

    // ── Gallows canvas drawing ─────────────────────────────────────────────
    private void drawGallows() {
        GraphicsContext gc = gallowsCanvas.getGraphicsContext2D();
        double w = gallowsCanvas.getWidth();
        double h = gallowsCanvas.getHeight();

        gc.clearRect(0, 0, w, h);

        // ── Structure ──
        gc.setStroke(GALLOW);
        gc.setLineWidth(4);
        gc.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);

        double ox = w / 2 - 60, oy = 14;

        gc.strokeLine(ox - 10, oy + 195, ox + 70, oy + 195); // base
        gc.strokeLine(ox + 30, oy + 195, ox + 30, oy);        // pole
        gc.strokeLine(ox + 30, oy, ox + 115, oy);             // beam
        gc.setLineWidth(2);
        gc.strokeLine(ox + 30, oy + 28, ox + 58, oy);         // brace
        gc.setLineWidth(2.5);
        gc.strokeLine(ox + 115, oy, ox + 115, oy + 28);       // rope

        double hx = ox + 115, hy = oy + 28;

        // ── Head ──
        if (wrongCount >= 1) {
            gc.setStroke(PRIMARY);
            gc.setLineWidth(2.5);
            gc.strokeOval(hx - 17, hy, 34, 34);

            if (wrongCount >= 6) {
                // X eyes
                gc.setStroke(DANGER);
                gc.setLineWidth(2.2);
                gc.strokeLine(hx - 11, hy +  8, hx -  5, hy + 14);
                gc.strokeLine(hx -  5, hy +  8, hx - 11, hy + 14);
                gc.strokeLine(hx +  5, hy +  8, hx + 11, hy + 14);
                gc.strokeLine(hx + 11, hy +  8, hx +  5, hy + 14);
                // Sad mouth arc
                gc.beginPath();
                gc.arc(hx, hy + 26, 8, 5, 0, 180);
                gc.stroke();
            } else {
                // Normal eyes
                gc.setFill(BODY_CLR);
                gc.fillOval(hx - 9, hy + 10, 5, 5);
                gc.fillOval(hx + 4, hy + 10, 5, 5);
            }
        }

        // ── Body ──
        if (wrongCount >= 2) {
            gc.setStroke(BODY_CLR);
            gc.setLineWidth(2.5);
            gc.strokeLine(hx, hy + 34, hx, hy + 92);
        }

        // ── Left arm ──
        if (wrongCount >= 3) {
            gc.setStroke(DANGER);
            gc.setLineWidth(2.5);
            gc.strokeLine(hx, hy + 48, hx - 26, hy + 76);
        }

        // ── Right arm ──
        if (wrongCount >= 4) {
            gc.setStroke(DANGER);
            gc.setLineWidth(2.5);
            gc.strokeLine(hx, hy + 48, hx + 26, hy + 76);
        }

        // ── Left leg ──
        if (wrongCount >= 5) {
            gc.setStroke(DANGER);
            gc.setLineWidth(2.5);
            gc.strokeLine(hx, hy + 92, hx - 26, hy + 128);
        }

        // ── Right leg ──
        if (wrongCount >= 6) {
            gc.setStroke(DANGER);
            gc.setLineWidth(2.5);
            gc.strokeLine(hx, hy + 92, hx + 26, hy + 128);
        }
    }
}
