
package xyz.ryansbeanfactory.enigmamachine.ui.keyboard;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;

public final class KeyOut extends Label {

    private static final PseudoClass LIT =
            PseudoClass.getPseudoClass("lit");

    public final char letter;
    public final int letterIndex;

    private final ReadOnlyBooleanWrapper on =
            new ReadOnlyBooleanWrapper(this, "on", false);

    public KeyOut(char letter) {

        char normalized = Character.toUpperCase(letter);

        if (normalized < 'A' || normalized > 'Z') {
            throw new IllegalArgumentException("Invalid letter");
        }

        this.letter = normalized;
        this.letterIndex = normalized - 'A' + 1;

        setText(String.valueOf(normalized));
        setAlignment(Pos.CENTER);

        setMinSize(42, 42);
        setPrefSize(48, 48);

        setFocusTraversable(false);
        getStyleClass().add("enigma-key-out");

        setAccessibleText("Output lamp " + normalized);

        on.addListener((observable, oldValue, newValue) ->
                pseudoClassStateChanged(LIT, newValue)
        );
    }

    public boolean isOn() {
        return on.get();
    }

    public ReadOnlyBooleanProperty onProperty() {
        return on.getReadOnlyProperty();
    }

    public void setOn(boolean value) {
        on.set(value);
    }
}
