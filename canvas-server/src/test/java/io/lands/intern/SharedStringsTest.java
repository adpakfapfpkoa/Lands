package io.lands.intern;

import net.minecraft.resources.Identifier;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

@Normal
class SharedStringsTest {

    @Test
    void parsedIdentifiersShareTheNamespace() {
        for (final Identifier id : new Identifier[]{
            Identifier.parse("minecraft:stone"), Identifier.tryParse("minecraft:stone"), Identifier.parse("stone"), Identifier.parse(":stone")
        }) {
            assertEquals("minecraft:stone", id.toString());
            assertSame(SharedStrings.MINECRAFT, id.getNamespace());
        }
    }

    @Test
    void otherNamespacesAreUnchanged() {
        for (final String id : new String[]{"minecrafz:stone", "example:stone", "minecraft2:stone", "mine:stone"}) {
            assertEquals(id, Identifier.parse(id).toString());
        }
        assertNull(Identifier.tryParse("Minecraft:stone"));
    }
}
