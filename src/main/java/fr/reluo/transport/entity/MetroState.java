package fr.reluo.transport.entity;

/**
 * États du métro (machine à états de la logique de station).
 *
 * Cycle nominal :
 * <pre>
 *   MOVING ──(arrive à une station)──▶ DOORS_OPENING ──▶ WAITING
 *      ▲                                                     │
 *      └──────── DEPARTING ◀── DOORS_CLOSING ◀──────────────┘
 * </pre>
 *
 * L'ordinal de cet enum est synchronisé client↔serveur via un EntityDataAccessor
 * (Integer), donc l'ordre des constantes ne doit pas changer à la légère.
 */
public enum MetroState {
    /** Le métro roule entre deux stations. */
    MOVING,
    /** Arrêté en station, portes en train de s'ouvrir. */
    DOORS_OPENING,
    /** Portes ouvertes, le métro patiente (embarquement). */
    WAITING,
    /** Portes en train de se refermer avant le départ. */
    DOORS_CLOSING,
    /** Brève phase d'accélération avant de repasser en MOVING. */
    DEPARTING;

    private static final MetroState[] VALUES = values();

    public static MetroState byOrdinal(int ordinal) {
        if (ordinal < 0 || ordinal >= VALUES.length) {
            return MOVING;
        }
        return VALUES[ordinal];
    }
}
