
package xyz.ryansbeanfactory.enigmamachine.internals.plugboard;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class Plugboard {

    private final Set<Connection> connections = new LinkedHashSet<>();

    // 0 means that the contact is not connected.
    private final int[] partners = new int[27];

    /**
     * Connects two contacts.
     *
     * @return false if either contact is already occupied.
     */
    public boolean addConnection(int sideA, int sideB) {

        validateContact(sideA);
        validateContact(sideB);

        if (sideA == sideB) {
            throw new IllegalArgumentException(
                    "A contact cannot be connected to itself"
            );
        }

        // Each contact can only participate in one connection.
        if (partners[sideA] != 0 || partners[sideB] != 0) {
            return false;
        }

        // Store connections in a consistent order.
        int a = Math.min(sideA, sideB);
        int b = Math.max(sideA, sideB);

        connections.add(new Connection(a, b));

        partners[a] = b;
        partners[b] = a;

        return true;
    }

    /**
     * Removes an existing connection.
     */
    public boolean removeConnection(int sideA, int sideB) {

        validateContact(sideA);
        validateContact(sideB);

        if (partners[sideA] != sideB) {
            return false;
        }

        partners[sideA] = 0;
        partners[sideB] = 0;

        int a = Math.min(sideA, sideB);
        int b = Math.max(sideA, sideB);

        connections.remove(new Connection(a, b));

        return true;
    }

    /**
     * Applies the plugboard substitution.
     * Unconnected contacts pass through unchanged.
     */
    public int apply(int input) {

        validateContact(input);

        return partners[input] == 0
                ? input
                : partners[input];
    }

    /**
     * Returns a read-only snapshot of the connections.
     */
    public List<Connection> getConnections() {
        return List.copyOf(connections);
    }

    /**
     * Removes all plugboard connections.
     */
    public void clear() {
        connections.clear();

        for (int i = 1; i <= 26; i++) {
            partners[i] = 0;
        }
    }

    private static void validateContact(int contact) {
        if (contact < 1 || contact > 26) {
            throw new IllegalArgumentException(
                    "Contact must be between 1 and 26"
            );
        }
    }

    public record Connection(int a, int b) {}
}
