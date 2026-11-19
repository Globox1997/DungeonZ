package net.dungeonz.init;

import java.util.function.BiConsumer;

import net.dungeonz.DungeonzMain;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public class SoundInit {

    public static final Identifier DUNGEON_COMPLETION = DungeonzMain.identifierOf("dungeon_completion");
    public static final SoundEvent DUNGEON_COMPLETION_EVENT = SoundEvent.createVariableRangeEvent(DUNGEON_COMPLETION);
    public static final Identifier DUNGEON_GATE_UNLOCK = DungeonzMain.identifierOf("dungeon_gate_unlock");
    public static final SoundEvent DUNGEON_GATE_UNLOCK_EVENT = SoundEvent.createVariableRangeEvent(DUNGEON_GATE_UNLOCK);
    public static final Identifier DUNGEON_COUNTDOWN = DungeonzMain.identifierOf("dungeon_countdown");
    public static final SoundEvent DUNGEON_COUNTDOWN_EVENT = SoundEvent.createVariableRangeEvent(DUNGEON_COUNTDOWN);

    public static void register(BiConsumer<Identifier, SoundEvent> registrar) {
        registrar.accept(DUNGEON_COMPLETION, DUNGEON_COMPLETION_EVENT);
        registrar.accept(DUNGEON_GATE_UNLOCK, DUNGEON_GATE_UNLOCK_EVENT);
        registrar.accept(DUNGEON_COUNTDOWN, DUNGEON_COUNTDOWN_EVENT);
    }

}
