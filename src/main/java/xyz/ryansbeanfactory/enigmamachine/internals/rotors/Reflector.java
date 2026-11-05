package xyz.ryansbeanfactory.enigmamachine.internals.rotors;

public final class Reflector {

    private static final String UKW_REFLECTOR = "YRQHSLDPXGONMKIEBFCWVJAT";

    private Reflector() {}

    public static char getReflection(int input) {
        return UKW_REFLECTOR.charAt(input - 1);
    }

}
