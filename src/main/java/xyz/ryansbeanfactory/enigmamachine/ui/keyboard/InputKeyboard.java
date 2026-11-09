
package xyz.ryansbeanfactory.enigmamachine.ui.keyboard;

import javafx.event.EventHandler;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntConsumer;

public final class InputKeyboard extends GridPane {

    private static final String[] ROWS = {
            "QWERTZUIO",
            "ASDFGHJK",
            "PYXCVBNML"
    };

    private final Map<Integer, KeyIn> keys = new HashMap<>();

    private final IntConsumer onKeyPressed;

    private final EventHandler<KeyEvent> physicalKeyHandler =
            this::handlePhysicalKey;

    public InputKeyboard(IntConsumer onKeyPressed) {

        this.onKeyPressed = Objects.requireNonNull(onKeyPressed);

        setHgap(5);
        setVgap(5);

        setFocusTraversable(true);

        // Create 18 equal-width columns.
        for (int i = 0; i < 18; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / 18);
            getColumnConstraints().add(column);
        }

        buildKeyboard();

        // Listen for physical keyboard input whenever this
        // component belongs to a scene.
        sceneProperty().addListener((observable, oldScene, newScene) -> {

            if (oldScene != null) {
                oldScene.removeEventFilter(
                        KeyEvent.KEY_PRESSED,
                        physicalKeyHandler
                );
            }

            if (newScene != null) {
                newScene.addEventFilter(
                        KeyEvent.KEY_PRESSED,
                        physicalKeyHandler
                );
            }
        });
    }

    private void buildKeyboard() {

        for (int row = 0; row < ROWS.length; row++) {

            String letters = ROWS[row];

            // The middle row is horizontally offset.
            int offset = row == 1 ? 1 : 0;

            for (int i = 0; i < letters.length(); i++) {

                char letter = letters.charAt(i);

                KeyIn key = new KeyIn(letter);

                keys.put(key.letterIndex, key);

                // One key occupies two of our 18 columns.
                int column = offset + (i * 2);

                add(key, column, row, 2, 1);

                GridPane.setHgrow(key, Priority.ALWAYS);

                key.setMaxWidth(Double.MAX_VALUE);

                // Mouse clicks and programmatic fire() calls
                // follow exactly the same path.
                key.setOnAction(event ->
                        this.onKeyPressed.accept(key.letterIndex)
                );
            }
        }
    }

    private void handlePhysicalKey(KeyEvent event) {

        // Do not intercept keyboard shortcuts.
        if (event.isControlDown()
                || event.isAltDown()
                || event.isMetaDown()) {
            return;
        }

        // Allow normal text entry in text fields elsewhere.
        if (event.getTarget() instanceof TextInputControl) {
            return;
        }

        String keyName = event.getCode().getName();

        if (keyName.length() != 1) {
            return;
        }

        char letter = Character.toUpperCase(keyName.charAt(0));

        if (letter < 'A' || letter > 'Z') {
            return;
        }

        KeyIn key = keys.get(letter - 'A' + 1);

        if (key != null) {
            key.fire();
            event.consume();
        }
    }

    public KeyIn getKey(int letterIndex) {
        KeyIn key = keys.get(letterIndex);

        if (key == null) {
            throw new IllegalArgumentException("Invalid letter index");
        }

        return key;
    }
}
