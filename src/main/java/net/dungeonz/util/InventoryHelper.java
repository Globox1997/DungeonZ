package net.dungeonz.util;

import java.util.List;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameterSet;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class InventoryHelper {

    public static void fillInventoryWithLoot(MinecraftServer server, ServerWorld world, BlockPos pos, String lootTableString) {
        if (!(world.getBlockEntity(pos) instanceof Inventory inventory) || lootTableString == null) {
            return;
        }
        inventory.clear();
        LootTable lootTable = server.getReloadableRegistries().getLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, Identifier.of(lootTableString)));
        LootContextParameterSet.Builder builder = new LootContextParameterSet.Builder(world).add(LootContextParameters.ORIGIN, new Vec3d(pos.getX(), pos.getY(), pos.getZ()));
        lootTable.supplyInventory(inventory, builder.build(LootContextTypes.CHEST), world.getRandom().nextLong());
    }

    public static boolean hasRequiredItemStacks(PlayerInventory playerInventory, List<ItemStack> requiredItemStacks) {
        if (playerInventory.player.isCreative()) {
            return true;
        }
        for (ItemStack requiredItemStack : requiredItemStacks) {
            int requiredCount = requiredItemStack.getCount();
            for (int u = 0; u < playerInventory.main.size(); u++) {
                if (ItemStack.areItemsEqual(playerInventory.main.get(u), requiredItemStack)) {
                    requiredCount -= playerInventory.main.get(u).getCount();
                    if (requiredCount <= 0) {
                        break;
                    }
                }
            }
            if (requiredCount > 0) {
                return false;
            }
        }
        return true;
    }

    public static void decrementRequiredItemStacks(PlayerInventory playerInventory, List<ItemStack> requiredItemStacks) {
        if (!requiredItemStacks.isEmpty() && !playerInventory.player.isCreative()) {
            for (ItemStack requiredItemStack : requiredItemStacks) {
                int requiredCount = requiredItemStack.getCount();
                for (int u = 0; u < playerInventory.main.size(); u++) {
                    if (ItemStack.areItemsEqual(playerInventory.main.get(u), requiredItemStack)) {
                        if (playerInventory.main.get(u).getCount() >= requiredCount) {
                            playerInventory.main.get(u).decrement(requiredCount);
                            break;
                        }
                        requiredCount -= playerInventory.main.get(u).getCount();
                        playerInventory.main.get(u).setCount(0);

                        if (requiredCount <= 0) {
                            break;
                        }
                    }
                }
            }
        }
    }

}
