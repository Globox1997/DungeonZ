package net.dungeonz.util;

import net.dungeonz.DungeonzMain;
import net.dungeonz.access.InGameHudAccess;
import net.minecraft.resources.Identifier;
import net.dungeonz.init.ConfigInit;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

public class RenderHelper {

    public static final Identifier COUNTDOWN_HUD_ID = DungeonzMain.identifierOf("dungeon_countdown");

    public static void renderDungeonCountdown(GuiGraphicsExtractor context, DeltaTracker tickDelta) {
        Minecraft client = Minecraft.getInstance();
        if (((InGameHudAccess) client.gui).getDungeonCountdownRemainingTicks() > 0) {
            Component text = Component.translatable("hud.dungeonz.dungeon_countdown", ((InGameHudAccess) client.gui).getDungeonCountdownTicks() / 20);
            context.pose().pushMatrix();
            context.pose().translate(context.guiWidth() / 2 - client.font.width(text) / 2 + ConfigInit.CONFIG.countdownX, context.guiHeight() / 2 + ConfigInit.CONFIG.countdownY);
            context.pose().scale(ConfigInit.CONFIG.countdownSize, ConfigInit.CONFIG.countdownSize);

            float alpha = (float) ((InGameHudAccess) client.gui).getDungeonCountdownRemainingTicks() / 18.0f;
            context.text(client.font, text, 0, 0, ARGB.white(alpha));
            context.pose().popMatrix();
        }
    }

}
