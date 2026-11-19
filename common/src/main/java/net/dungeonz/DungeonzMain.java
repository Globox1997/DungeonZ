package net.dungeonz;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.dungeonz.dungeon.Dungeon;
import net.dungeonz.init.ConfigInit;
import net.dungeonz.platform.Services;
import net.minecraft.resources.Identifier;

public class DungeonzMain {

    public static final String MOD_ID = "dungeonz";

    public static final Logger LOGGER = LogManager.getLogger("DungeonZ");

    public static final boolean isPartyAddonLoaded = Services.PLATFORM.isModLoaded("partyaddon");
    public static final boolean isRpgDifficultyLoaded = Services.PLATFORM.isModLoaded("rpgdifficulty");
    public static final boolean isLevelZLoaded = Services.PLATFORM.isModLoaded("levelz");

    public static final List<Dungeon> DUNGEONS = new CopyOnWriteArrayList<Dungeon>();

    public static void init() {
        ConfigInit.init();
    }

    public static Identifier identifierOf(String name) {
        return Identifier.fromNamespaceAndPath(MOD_ID, name);
    }

}
