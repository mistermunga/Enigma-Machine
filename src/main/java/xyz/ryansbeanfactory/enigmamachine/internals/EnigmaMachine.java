package xyz.ryansbeanfactory.enigmamachine.internals;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyLongProperty;
import javafx.beans.property.ReadOnlyLongWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.value.ObservableStringValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import xyz.ryansbeanfactory.enigmamachine.internals.plugboard.Plugboard;
import xyz.ryansbeanfactory.enigmamachine.internals.plugboard.Plugboard.Connection;
import xyz.ryansbeanfactory.enigmamachine.internals.rotors.RotorAssembly;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Orchestrates the full signal path:
 * key press -> plugboard -> rotors/reflector -> plugboard -> lamp.
 *
 * All public methods must be called on the JavaFX Application Thread.
 * All exposed properties are read-only and are only ever modified on
 * that thread, so listeners and bindings are safe to touch UI nodes.
 */
public final class EnigmaMachine {

    public static final int MAX_PLUGBOARD_CONNECTIONS = 10;

    private static final int CONTACT_COUNT = 26;

    /**
     * One processed key press. A new instance is created for every press,
     * so listeners fire even when the same lamp lights twice in a row.
     */
    public record Keystroke(long sequence, int input, int output) {

        public char inputLetter() {
            return contactToLetter(input);
        }

        public char outputLetter() {
            return contactToLetter(output);
        }
    }

    private final RotorAssembly rotors = new RotorAssembly();
    private final Plugboard plugboard = new Plugboard();

    // Orientation the machine returns to on resetRotors().
    private int[] startingPositions = {1, 1, 1};

    // Rotor window positions (1-26).
    private final ReadOnlyIntegerWrapper leftPosition =
            new ReadOnlyIntegerWrapper(this, "leftPosition", 1);
    private final ReadOnlyIntegerWrapper middlePosition =
            new ReadOnlyIntegerWrapper(this, "middlePosition", 1);
    private final ReadOnlyIntegerWrapper rightPosition =
            new ReadOnlyIntegerWrapper(this, "rightPosition", 1);

    // Ring settings (1-26).
    private final ReadOnlyIntegerWrapper leftRing =
            new ReadOnlyIntegerWrapper(this, "leftRing", 1);
    private final ReadOnlyIntegerWrapper middleRing =
            new ReadOnlyIntegerWrapper(this, "middleRing", 1);
    private final ReadOnlyIntegerWrapper rightRing =
            new ReadOnlyIntegerWrapper(this, "rightRing", 1);

    // Window letters derived from positions.
    private final StringBinding leftWindowLetter = Bindings.createStringBinding(
            () -> String.valueOf(contactToLetter(leftPosition.get())), leftPosition);
    private final StringBinding middleWindowLetter = Bindings.createStringBinding(
            () -> String.valueOf(contactToLetter(middlePosition.get())), middlePosition);
    private final StringBinding rightWindowLetter = Bindings.createStringBinding(
            () -> String.valueOf(contactToLetter(rightPosition.get())), rightPosition);

    // Last key press. Null / 0 when nothing has been pressed.
    private final ReadOnlyObjectWrapper<Keystroke> lastKeystroke =
            new ReadOnlyObjectWrapper<>(this, "lastKeystroke", null);
    private final ReadOnlyIntegerWrapper lastInput =
            new ReadOnlyIntegerWrapper(this, "lastInput", 0);
    private final ReadOnlyIntegerWrapper lastOutput =
            new ReadOnlyIntegerWrapper(this, "lastOutput", 0);
    private final ReadOnlyLongWrapper keystrokeCount =
            new ReadOnlyLongWrapper(this, "keystrokeCount", 0);

    // Transcripts.
    private final StringBuilder inputBuffer = new StringBuilder();
    private final StringBuilder outputBuffer = new StringBuilder();
    private final ReadOnlyStringWrapper inputText =
            new ReadOnlyStringWrapper(this, "inputText", "");
    private final ReadOnlyStringWrapper outputText =
            new ReadOnlyStringWrapper(this, "outputText", "");

    // Plugboard mirror for the UI.
    private final ObservableList<Connection> plugboardConnections =
            FXCollections.observableArrayList();
    private final ObservableList<Connection> plugboardConnectionsView =
            FXCollections.unmodifiableObservableList(plugboardConnections);

    public EnigmaMachine() {
        requireFxThread();
        syncRotorState();
        syncPlugboard();
    }

    // ------------------------------------------------------------------
    // Signal path
    // ------------------------------------------------------------------

    /**
     * Processes one key press (contact 1-26) and returns the lit lamp.
     * Rotors step before the signal travels.
     */
    public int press(int input) {

        requireFxThread();
        validateContact(input);

        int signal = plugboard.apply(input);
        signal = rotors.encipherContact(signal);
        int output = plugboard.apply(signal);

        syncRotorState();

        long sequence = keystrokeCount.get() + 1;

        inputBuffer.append(contactToLetter(input));
        outputBuffer.append(contactToLetter(output));

        // Order matters: consistent state is in place before the
        // keystroke property fires.
        keystrokeCount.set(sequence);
        inputText.set(inputBuffer.toString());
        outputText.set(outputBuffer.toString());
        lastInput.set(input);
        lastOutput.set(output);
        lastKeystroke.set(new Keystroke(sequence, input, output));

        return output;
    }

    /**
     * Letter convenience wrapper around {@link #press(int)}.
     */
    public char pressLetter(char letter) {
        return contactToLetter(press(letterToContact(letter)));
    }

    // ------------------------------------------------------------------
    // Rotor setup
    // ------------------------------------------------------------------

    /**
     * Sets the starting orientation (window positions 1-26) and moves the
     * rotors there immediately. resetRotors() returns to this orientation.
     */
    public void setStartingPositions(int left, int middle, int right) {

        requireFxThread();
        validateContact(left);
        validateContact(middle);
        validateContact(right);

        startingPositions = new int[] {left, middle, right};
        rotors.setWindowPositions(left, middle, right);

        syncRotorState();
    }

    public void setStartingLetters(char left, char middle, char right) {
        setStartingPositions(
                letterToContact(left),
                letterToContact(middle),
                letterToContact(right)
        );
    }

    /**
     * Sets the ring settings (1-26). Window positions are unchanged.
     */
    public void setRingSettings(int left, int middle, int right) {

        requireFxThread();
        validateContact(left);
        validateContact(middle);
        validateContact(right);

        rotors.setRingSettings(left, middle, right);

        syncRotorState();
    }

    public void setRingLetters(char left, char middle, char right) {
        setRingSettings(
                letterToContact(left),
                letterToContact(middle),
                letterToContact(right)
        );
    }

    /**
     * Returns the rotors to the last configured starting orientation.
     * Transcripts are left untouched.
     */
    public void resetRotors() {

        requireFxThread();

        rotors.setWindowPositions(
                startingPositions[0],
                startingPositions[1],
                startingPositions[2]
        );

        syncRotorState();
    }

    public int[] getStartingPositions() {
        requireFxThread();
        return startingPositions.clone();
    }

    public int[] getWindowPositions() {
        requireFxThread();
        return rotors.getWindowPositions();
    }

    public int[] getRingSettings() {
        requireFxThread();
        return rotors.getRingSettings();
    }

    // ------------------------------------------------------------------
    // Plugboard setup
    // ------------------------------------------------------------------

    /**
     * Connects two contacts.
     *
     * @return false if either contact is occupied or the board is full.
     */
    public boolean connectPlugs(int a, int b) {

        requireFxThread();
        validateContact(a);
        validateContact(b);

        if (a == b) {
            throw new IllegalArgumentException(
                    "A contact cannot be connected to itself"
            );
        }

        if (plugboardConnections.size() >= MAX_PLUGBOARD_CONNECTIONS) {
            return false;
        }

        boolean added = plugboard.addConnection(a, b);

        if (added) {
            syncPlugboard();
        }

        return added;
    }

    public boolean connectPlugs(char a, char b) {
        return connectPlugs(letterToContact(a), letterToContact(b));
    }

    /**
     * @return false if the two contacts are not connected to each other.
     */
    public boolean disconnectPlugs(int a, int b) {

        requireFxThread();

        boolean removed = plugboard.removeConnection(a, b);

        if (removed) {
            syncPlugboard();
        }

        return removed;
    }

    public boolean disconnectPlugs(char a, char b) {
        return disconnectPlugs(letterToContact(a), letterToContact(b));
    }

    public void clearPlugboard() {
        requireFxThread();
        plugboard.clear();
        syncPlugboard();
    }

    /**
     * Replaces the whole plugboard atomically. If anything is invalid,
     * an exception is thrown and the current wiring is unchanged.
     */
    public void setPlugboard(Collection<? extends Connection> pairs) {

        requireFxThread();
        Objects.requireNonNull(pairs);

        if (pairs.size() > MAX_PLUGBOARD_CONNECTIONS) {
            throw new IllegalArgumentException(
                    "At most " + MAX_PLUGBOARD_CONNECTIONS
                            + " plugboard connections are allowed"
            );
        }

        Plugboard candidate = new Plugboard();

        for (Connection pair : pairs) {
            Objects.requireNonNull(pair);

            if (!candidate.addConnection(pair.a(), pair.b())) {
                throw new IllegalArgumentException(
                        "Contact used more than once: " + pair
                );
            }
        }

        plugboard.clear();

        for (Connection pair : candidate.getConnections()) {
            plugboard.addConnection(pair.a(), pair.b());
        }

        syncPlugboard();
    }

    /**
     * Replaces the plugboard from text such as "AB CD EF" or "AB,CD,EF".
     * An empty string clears the board.
     */
    public void setPlugboardPairs(String pairs) {

        requireFxThread();
        Objects.requireNonNull(pairs);

        List<Connection> parsed = new ArrayList<>();
        String trimmed = pairs.trim();

        if (!trimmed.isEmpty()) {
            for (String token : trimmed.split("[\\s,]+")) {

                if (token.length() != 2) {
                    throw new IllegalArgumentException(
                            "Invalid plugboard pair: " + token
                    );
                }

                parsed.add(new Connection(
                        letterToContact(token.charAt(0)),
                        letterToContact(token.charAt(1))
                ));
            }
        }

        setPlugboard(parsed);
    }

    /**
     * @return the contact wired to this one, or the contact itself if
     *         it is unplugged.
     */
    public int getPlugPartner(int contact) {
        requireFxThread();
        validateContact(contact);
        return plugboard.apply(contact);
    }

    // ------------------------------------------------------------------
    // Transcript / reset
    // ------------------------------------------------------------------

    /**
     * Clears transcripts, the last keystroke and the counter.
     * Rotor and plugboard state are untouched.
     */
    public void clearTranscript() {

        requireFxThread();

        inputBuffer.setLength(0);
        outputBuffer.setLength(0);

        inputText.set("");
        outputText.set("");
        lastInput.set(0);
        lastOutput.set(0);
        keystrokeCount.set(0);
        lastKeystroke.set(null);
    }

    /**
     * Starts a fresh message: rotors back to the starting orientation
     * and transcripts cleared. Plugboard and ring settings are kept.
     */
    public void resetMessage() {
        resetRotors();
        clearTranscript();
    }

    // ------------------------------------------------------------------
    // Observable state (read-only, FX thread)
    // ------------------------------------------------------------------

    public ReadOnlyIntegerProperty leftPositionProperty() {
        return leftPosition.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty middlePositionProperty() {
        return middlePosition.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty rightPositionProperty() {
        return rightPosition.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty leftRingProperty() {
        return leftRing.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty middleRingProperty() {
        return middleRing.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty rightRingProperty() {
        return rightRing.getReadOnlyProperty();
    }

    public ObservableStringValue leftWindowLetterProperty() {
        return leftWindowLetter;
    }

    public ObservableStringValue middleWindowLetterProperty() {
        return middleWindowLetter;
    }

    public ObservableStringValue rightWindowLetterProperty() {
        return rightWindowLetter;
    }

    /**
     * Fires on every key press, including repeated identical lamps.
     * Value is null when no key has been pressed.
     */
    public ReadOnlyObjectProperty<Keystroke> lastKeystrokeProperty() {
        return lastKeystroke.getReadOnlyProperty();
    }

    /** 0 when nothing has been pressed. Does not fire on repeated values. */
    public ReadOnlyIntegerProperty lastInputProperty() {
        return lastInput.getReadOnlyProperty();
    }

    /** 0 when nothing has been pressed. Does not fire on repeated values. */
    public ReadOnlyIntegerProperty lastOutputProperty() {
        return lastOutput.getReadOnlyProperty();
    }

    public ReadOnlyLongProperty keystrokeCountProperty() {
        return keystrokeCount.getReadOnlyProperty();
    }

    public ReadOnlyStringProperty inputTextProperty() {
        return inputText.getReadOnlyProperty();
    }

    public ReadOnlyStringProperty outputTextProperty() {
        return outputText.getReadOnlyProperty();
    }

    /** Unmodifiable. Change the wiring through the machine's methods. */
    public ObservableList<Connection> getPlugboardConnections() {
        return plugboardConnectionsView;
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    private void syncRotorState() {

        int[] window = rotors.getWindowPositions();
        int[] ring = rotors.getRingSettings();

        leftPosition.set(window[0]);
        middlePosition.set(window[1]);
        rightPosition.set(window[2]);

        leftRing.set(ring[0]);
        middleRing.set(ring[1]);
        rightRing.set(ring[2]);
    }

    private void syncPlugboard() {
        plugboardConnections.setAll(plugboard.getConnections());
    }

    private static int letterToContact(char letter) {

        char normalized = Character.toUpperCase(letter);

        if (normalized < 'A' || normalized > 'Z') {
            throw new IllegalArgumentException("Invalid letter: " + letter);
        }

        return normalized - 'A' + 1;
    }

    private static char contactToLetter(int contact) {
        return (char) ('A' + contact - 1);
    }

    private static void validateContact(int contact) {
        if (contact < 1 || contact > CONTACT_COUNT) {
            throw new IllegalArgumentException(
                    "Contact must be between 1 and 26"
            );
        }
    }

    private static void requireFxThread() {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException(
                    "EnigmaMachine must be used on the JavaFX Application Thread"
            );
        }
    }
}