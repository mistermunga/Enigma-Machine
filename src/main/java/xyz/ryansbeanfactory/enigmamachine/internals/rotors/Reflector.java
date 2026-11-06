
package xyz.ryansbeanfactory.enigmamachine.internals.rotors;

public final class Reflector {

    private static final String UKW_B =
            "YRUHQSLDPXNGOKMIEBFZCWVJAT";

    private static final int[] wiring = new int[27];

    static {
        for (int input = 1; input <= 26; input++) {
            wiring[input] = UKW_B.charAt(input - 1) - 'A' + 1;
        }
    }

    private Reflector() {}

    public static int reflect(int input) {

        if (input < 1 || input > 26) {
            throw new IllegalArgumentException(
                    "Contact must be between 1 and 26"
            );
        }

        return wiring[input];
    }
}
