package net.dungeonz.util;

import com.mojang.blaze3d.systems.RenderSystem;

import net.dungeonz.access.InGameHudAccess;
import net.dungeonz.init.ConfigInit;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

@Environment(EnvType.CLIENT)
public class RenderHelper {

    public static void renderDungeonCountdown(GuiGraphics context, DeltaTracker tickDelta) {
        Minecraft client = Minecraft.getInstance();
        if (((InGameHudAccess) client.gui).getDungeonCountdownRemainingTicks() > 0) {
            RenderSystem.enableBlend();

            Component text = Component.translatable("hud.dungeonz.dungeon_countdown", ((InGameHudAccess) client.gui).getDungeonCountdownTicks() / 20);
            context.pose().pushPose();
            context.pose().translate(context.guiWidth() / 2 - client.font.width(text) / 2 + ConfigInit.CONFIG.countdownX,
                    context.guiHeight() / 2 + ConfigInit.CONFIG.countdownY, 0.0f);
            context.pose().scale(ConfigInit.CONFIG.countdownSize, ConfigInit.CONFIG.countdownSize, ConfigInit.CONFIG.countdownSize);

            context.setColor(1.0f, 1.0f, 1.0f, (float) ((InGameHudAccess) client.gui).getDungeonCountdownRemainingTicks() / 18.0f);
            context.drawString(client.font, text, 0, 0, 0xFFFFFF);
            context.setColor(1.0f, 1.0f, 1.0f, 1.0f);
            context.pose().popPose();
            RenderSystem.disableBlend();
        }
    }

}
