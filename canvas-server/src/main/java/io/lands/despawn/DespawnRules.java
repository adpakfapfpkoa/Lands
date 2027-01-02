package io.lands.despawn;

import io.lands.LandsConfiguration;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;

/**
 * Despawn rules, based on the Despawn Tweaks mod. Everything here runs on the region which owns the mob.
 */
public final class DespawnRules {

    private static final byte UNKNOWN = 0, KEEP = 1, DESPAWN = 2;

    private DespawnRules() {
    }

    private static LandsConfiguration.Despawn config() {
        return LandsConfiguration.get().despawn();
    }

    /**
     * Called when a mob equips an item it picked up.
     *
     * @return whether it may still despawn, otherwise it has to be made persistent like in vanilla
     */
    public static boolean onPickUp(final Mob mob, final EquipmentSlot slot) {
        if (!config().pickedUpItems()) {
            return false;
        }
        mob.landsPickedSlots |= bit(slot);
        return !mob.hasCustomName(); // mobs with a name stay
    }

    /** For pickups after which vanilla made the mob persistent somewhere else already. */
    public static void afterPickUp(final Mob mob, final EquipmentSlot slot, final boolean wasPersistent) {
        if (onPickUp(mob, slot)) {
            mob.persistenceRequired = wasPersistent;
        }
    }

    /** Called before a mob despawns. Only drops what it picked up, not what it spawned with. */
    public static void dropPickedItems(final Mob mob) {
        if (mob.landsPickedSlots == 0 || !config().dropPickedUpItems() || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        for (final EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (!isPicked(mob.landsPickedSlots, slot)) {
                continue;
            }
            final ItemStack stack = mob.getItemBySlot(slot);
            if (stack.isEmpty() || !mob.getDropChances().isPreserved(slot)
                || EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                continue;
            }
            mob.setItemSlot(slot, ItemStack.EMPTY); // first, as it must not drop twice
            mob.spawnAtLocation(level, stack);
        }
        mob.landsPickedSlots = 0;
    }

    public static int bit(final EquipmentSlot slot) {
        return 1 << slot.getId();
    }

    public static boolean isPicked(final int pickedSlots, final EquipmentSlot slot) {
        return (pickedSlots & bit(slot)) != 0;
    }

    public static boolean isSpawnerMob(final Mob mob) {
        // Paper's flag isn't copied when a mob converts, so there is another one for those
        return mob.spawnedViaMobSpawner || mob.landsSpawnerMob;
    }

    /** Whether this mob must not despawn because of how it spawned. */
    public static boolean keepsFromDespawning(final Mob mob) {
        final LandsConfiguration.Despawn config = config();
        if (!config.keepSpawnerMobs() || !isSpawnerMob(mob)) {
            return false;
        }
        if (config.keepsEverywhere()) {
            return true;
        }
        if (mob.landsSpawnerKeep == UNKNOWN) {
            // determined once, from where the mob is now
            final LevelChunk chunk = mob.level().getChunkIfLoaded(mob.blockPosition().getX() >> 4, mob.blockPosition().getZ() >> 4);
            if (chunk == null) {
                return false;
            }
            mob.landsSpawnerKeep = DESPAWN;
            for (final Structure structure : chunk.getAllReferences().keySet()) {
                final Identifier name = mob.level().registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(structure);
                if (name != null && config.isListed(name.getNamespace(), name.toString())) {
                    mob.landsSpawnerKeep = KEEP;
                    break;
                }
            }
        }
        return mob.landsSpawnerKeep == KEEP;
    }
}
