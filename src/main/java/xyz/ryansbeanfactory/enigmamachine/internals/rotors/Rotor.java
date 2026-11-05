package xyz.ryansbeanfactory.enigmamachine.internals.rotors;

public class Rotor {

    public final int rotorNumber;

    // Electrical connections from 1 to 26.
    private final int[] rightToLeft = new int[27];
    private final int[] leftToRight = new int[27];

    public Rotor(int rotorNumber) {
        this.rotorNumber = rotorNumber;

        String wiring = switch (rotorNumber) {
            case 1 -> "EKMFLGDQVZNTOWYHXUSPAIBRCJ";
            case 2 -> "AJDKSIRUXBLHWTMCQGZNPYFVOE";
            case 3 -> "BDFHJLCPRTXVZNYEIWGAKMUSQO";
            default -> throw new IllegalArgumentException(
                    "Invalid rotor number: " + rotorNumber
            );
        };

        setUpWiring(wiring);
    }

    private void setUpWiring(String wiring) {

        if (wiring.length() != 26) {
            throw new IllegalArgumentException("Rotor wiring must contain 26 characters");
        }

        boolean[] usedContacts = new boolean[27];

        for (int right = 1; right <= 26; right++) {

            // Convert the alphabetic wiring into a numerical contact.
            int left = wiring.charAt(right - 1) - 'A' + 1;

            // Ensure each contact is used exactly once.
            if (left < 1 || left > 26 || usedContacts[left]) {
                throw new IllegalArgumentException("Invalid rotor wiring");
            }

            usedContacts[left] = true;

            // Store both directions of the electrical connection.
            rightToLeft[right] = left;
            leftToRight[left] = right;
        }
    }

    public int getLeft(int rightInput) {
        validateContact(rightInput);
        return rightToLeft[rightInput];
    }

    public int getRight(int leftInput) {
        validateContact(leftInput);
        return leftToRight[leftInput];
    }

    private void validateContact(int contact) {
        if (contact < 1 || contact > 26) {
            throw new IllegalArgumentException(
                    "Contact must be between 1 and 26"
            );
        }
    }
}
