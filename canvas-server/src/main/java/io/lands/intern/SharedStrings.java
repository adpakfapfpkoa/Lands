package io.lands.intern;

/**
 * Strings which are read again and again, so that there is no need to allocate them each time.
 */
public final class SharedStrings {

    public static final String MINECRAFT = "minecraft";

    private SharedStrings() {
    }

    /** The namespace of an identifier, without allocating it in the most common case. */
    public static String namespace(final String identifier, final int end) {
        return end == MINECRAFT.length() && identifier.startsWith(MINECRAFT) ? MINECRAFT : identifier.substring(0, end);
    }
}
