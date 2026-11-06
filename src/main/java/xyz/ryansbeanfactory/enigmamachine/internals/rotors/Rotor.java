
package xyz.ryansbeanfactory.enigmamachine.internals.rotors;

public class Rotor {

    public final int rotorNumber;

    private static final int CONTACT_COUNT = 26;

    private static final String[] WIRINGS = {
            null,
            "EKMFLGDQVZNTOWYHXUSPAIBRCJ", // I
            "AJDKSIRUXBLHWTMCQGZNPYFVOE", // II
            "BDFHJLCPRTXVZNYEIWGAKMUSQO"  // III
    };

    // Turnover letters, expressed as 1-indexed window positions.
    // I = Q (17), II = E (5), III = V (22).
    private static final int[] NOTCHES = {
            0, 17, 5, 22
    };

    // Permanent internal wiring.
    private final int[] rightToLeft = new int[27];
    private final int[] leftToRight = new int[27];

    private final int notchPosition;

    // Both settings are 1-indexed. Default = A.
    private int position = 1;
    private int ringSetting = 1;

    public Rotor(int rotorNumber) {

        if (rotorNumber < 1 || rotorNumber > 3) {
            throw new IllegalArgumentException(
                    "Invalid rotor number: " + rotorNumber
            );
        }

        this.rotorNumber = rotorNumber;
        this.notchPosition = NOTCHES[rotorNumber];

        String wiring = WIRINGS[rotorNumber];

        boolean[] usedContacts = new boolean[27];

        for (int right = 1; right <= CONTACT_COUNT; right++) {

            int left = wiring.charAt(right - 1) - 'A' + 1;

            if (usedContacts[left]) {
                throw new IllegalArgumentException(
                        "Invalid rotor wiring"
                );
            }

            usedContacts[left] = true;

            rightToLeft[right] = left;
            leftToRight[left] = right;
        }
    }

    // Signal travels from right to left.
    public int getLeft(int rightInput) {

        validateContact(rightInput);

        int offset = position - ringSetting;

        int coreInput = wrap(rightInput + offset);

        int coreOutput = rightToLeft[coreInput];

        return wrap(coreOutput - offset);
    }

    // Signal travels from left to right.
    public int getRight(int leftInput) {

        validateContact(leftInput);

        int offset = position - ringSetting;

        int coreInput = wrap(leftInput + offset);

        int coreOutput = leftToRight[coreInput];

        return wrap(coreOutput - offset);
    }

    // Rotate rotor forward by one position.
    public void step() {
        position = wrap(position + 1);
    }

    // Is the turnover notch currently aligned?
    public boolean isAtNotch() {
        return position == notchPosition;
    }

    public int getPosition() {
        return position;
    }

    public int getRingSetting() {
        return ringSetting;
    }

    public void setPosition(int position) {
        validateContact(position);
        this.position = position;
    }

    public void setRingSetting(int ringSetting) {
        validateContact(ringSetting);
        this.ringSetting = ringSetting;
    }

    private static int wrap(int value) {
        return Math.floorMod(value - 1, CONTACT_COUNT) + 1;
    }

    private static void validateContact(int contact) {
        if (contact < 1 || contact > CONTACT_COUNT) {
            throw new IllegalArgumentException(
                    "Contact must be between 1 and 26"
            );
        }
    }
}
