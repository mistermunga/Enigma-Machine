package xyz.ryansbeanfactory.enigmamachine.ui.keyboard;

import javafx.scene.control.Button;

public final class KeyIn extends Button {

    public final char letter;
    public final int letterIndex;

    public KeyIn(char letter) {
        super(String.valueOf(Character.toUpperCase(letter)));

        char normalized = Character.toUpperCase(letter);

        if (normalized < 'A' || normalized > 'Z') {
            throw new IllegalArgumentException("Invalid letter");
        }

        this.letter = normalized;
        this.letterIndex = normalized - 'A' + 1;

        setFocusTraversable(false);
        setMnemonicParsing(false);

        getStyleClass().add("enigma-key-in");

        setAccessibleText("Input key " + normalized);
    }
}
