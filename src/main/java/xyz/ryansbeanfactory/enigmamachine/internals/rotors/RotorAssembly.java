
package xyz.ryansbeanfactory.enigmamachine.internals.rotors;

public class RotorAssembly {

    // Physical arrangement: left, middle, right.
    private final Rotor leftRotor = new Rotor(1);
    private final Rotor middleRotor = new Rotor(2);
    private final Rotor rightRotor = new Rotor(3);

    /**
     * Processes one input contact through the entire
     * rotor assembly and reflector.
     *
     * The rotors step BEFORE the electrical signal travels.
     */
    public int encipherContact(int input) {

        if (input < 1 || input > 26) {
            throw new IllegalArgumentException(
                    "Contact must be between 1 and 26"
            );
        }

        stepRotors();

        int signal = input;

        // Forward journey: right to left.
        signal = rightRotor.getLeft(signal);
        signal = middleRotor.getLeft(signal);
        signal = leftRotor.getLeft(signal);

        // Reflection.
        signal = Reflector.reflect(signal);

        // Return journey: left to right.
        signal = leftRotor.getRight(signal);
        signal = middleRotor.getRight(signal);
        signal = rightRotor.getRight(signal);

        return signal;
    }

    /**
     * Implements the Enigma's mechanical stepping mechanism.
     */
    private void stepRotors() {

        // Capture notch positions BEFORE moving anything.
        boolean middleAtNotch = middleRotor.isAtNotch();
        boolean rightAtNotch = rightRotor.isAtNotch();

        // Double stepping: middle rotor advances at its own notch,
        // taking the left rotor with it.
        if (middleAtNotch) {
            leftRotor.step();
        }

        // The middle rotor advances either when the right rotor
        // is at its notch or when the middle rotor is at its own.
        if (rightAtNotch || middleAtNotch) {
            middleRotor.step();
        }

        // The right rotor advances on every keypress.
        rightRotor.step();
    }

    /**
     * Set the visible starting positions (01-26).
     */
    public void setWindowPositions(
            int left,
            int middle,
            int right
    ) {
        leftRotor.setPosition(left);
        middleRotor.setPosition(middle);
        rightRotor.setPosition(right);
    }

    /**
     * Set the ring settings (01-26).
     */
    public void setRingSettings(
            int left,
            int middle,
            int right
    ) {
        leftRotor.setRingSetting(left);
        middleRotor.setRingSetting(middle);
        rightRotor.setRingSetting(right);
    }

    public int[] getWindowPositions() {
        return new int[] {
                leftRotor.getPosition(),
                middleRotor.getPosition(),
                rightRotor.getPosition()
        };
    }

    public int[] getRingSettings() {
        return new int[] {
                leftRotor.getRingSetting(),
                middleRotor.getRingSetting(),
                rightRotor.getRingSetting()
        };
    }
}
