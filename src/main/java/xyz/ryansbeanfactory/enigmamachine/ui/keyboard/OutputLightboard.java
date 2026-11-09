
package xyz.ryansbeanfactory.enigmamachine.ui.keyboard;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.util.Duration;

import java.util.HashMap;
import java.util.Map;

public final class OutputLightboard extends GridPane {

    private static final String[] ROWS = {
            "QWERTZUIO",
            "ASDFGHJK",
            "PYXCVBNML"
    };

    private final Map<Integer, KeyOut> keys = new HashMap<>();

    private final PauseTransition illuminationTimer;

    private KeyOut currentlyLit;

    public OutputLightboard() {
        this(Duration.seconds(3));
    }

    public OutputLightboard(Duration illuminationDuration) {

        if (illuminationDuration == null
                || illuminationDuration.lessThanOrEqualTo(Duration.ZERO)) {
            throw new IllegalArgumentException(
                    "Illumination duration must be positive"
            );
        }

        setHgap(5);
        setVgap(5);

        for (int i = 0; i < 18; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / 18);
            getColumnConstraints().add(column);
        }

        buildLightboard();

        illuminationTimer = new PauseTransition(illuminationDuration);

        illuminationTimer.setOnFinished(event -> clear());
    }

    private void buildLightboard() {

        for (int row = 0; row < ROWS.length; row++) {

            String letters = ROWS[row];

            int offset = row == 1 ? 1 : 0;

            for (int i = 0; i < letters.length(); i++) {

                char letter = letters.charAt(i);

                KeyOut key = new KeyOut(letter);

                keys.put(key.letterIndex, key);

                int column = offset + (i * 2);

                add(key, column, row, 2, 1);

                GridPane.setHgrow(key, Priority.ALWAYS);

                key.setMaxWidth(Double.MAX_VALUE);
            }
        }
    }

    /**
     * Illuminate the lamp corresponding to an output contact.
     * Resets the illumination timer.
     */
    public void showSignal(int output) {

        requireFxThread();
        validateContact(output);

        clear();

        currentlyLit = keys.get(output);
        currentlyLit.setOn(true);

        illuminationTimer.playFromStart();
    }

    /**
     * Turn off all lamps immediately.
     */
    public void clear() {

        requireFxThread();

        illuminationTimer.stop();

        if (currentlyLit != null) {
            currentlyLit.setOn(false);
            currentlyLit = null;
        }
    }

    public KeyOut getKey(int letterIndex) {
        KeyOut key = keys.get(letterIndex);

        if (key == null) {
            throw new IllegalArgumentException("Invalid letter index");
        }

        return key;
    }

    private static void validateContact(int contact) {
        if (contact < 1 || contact > 26) {
            throw new IllegalArgumentException(
                    "Contact must be between 1 and 26"
            );
        }
    }

    private static void requireFxThread() {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException(
                    "Lightboard must be modified on the JavaFX Application Thread"
            );
        }
    }
}
