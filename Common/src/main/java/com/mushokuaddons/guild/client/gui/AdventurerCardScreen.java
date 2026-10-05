package com.mushokuaddons.guild.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mushokuaddons.guild.network.OpenCardPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class AdventurerCardScreen extends Screen {
    private final OpenCardPacket data;

    private int cardWidth = 320;
    private int cardHeight = 220;
    private int cardX;
    private int cardY;

    public AdventurerCardScreen(OpenCardPacket data) {
        super(Component.translatable("gui.mushokuguild.card.screen_title"));
        this.data = data;
    }

    @Override
    protected void init() {
        super.init();
        cardX = (this.width - cardWidth) / 2;
        cardY = (this.height - cardHeight) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Disabled: do not blur or draw default background
    }

    @Override
    protected void renderBlurredBackground(float partialTick) {
        // Disabled: disables Minecraft 1.21 menu blur shader
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        RenderSystem.enableBlend();
        graphics.fill(0, 0, this.width, this.height, 0x66000000);

        // Card Drop Shadow
        graphics.fill(cardX - 4, cardY - 4, cardX + cardWidth + 4, cardY + cardHeight + 4, 0x66000000);

        // Card Base: Heavy Obsidian & Dark Bronze Plate
        graphics.fill(cardX, cardY, cardX + cardWidth, cardY + cardHeight, 0xF0181512);

        // Ornate Borders
        graphics.renderOutline(cardX, cardY, cardWidth, cardHeight, 0xFFB8860B); // Dark Goldenrod
        graphics.renderOutline(cardX + 2, cardY + 2, cardWidth - 4, cardHeight - 4, 0xFF4A3C28); // Inner Bronze
        graphics.renderOutline(cardX + 4, cardY + 4, cardWidth - 8, cardHeight - 8, 0xFF2A2218);

        // Corner Decorations
        renderCornerDecorations(graphics, cardX, cardY, cardWidth, cardHeight);

        // Guild Header
        int headerY = cardY + 10;
        Component headerComp = Component.translatable("gui.mushokuguild.card.header");
        graphics.drawCenteredString(this.font, headerComp, cardX + cardWidth / 2, headerY, 0xFFFFE082);
        graphics.fill(cardX + 16, headerY + 12, cardX + cardWidth - 16, headerY + 13, 0x55B8860B);

        // Rank Badge Plate (Top Right)
        int badgeX = cardX + cardWidth - 76;
        int badgeY = cardY + 28;
        graphics.fill(badgeX, badgeY, badgeX + 60, badgeY + 48, 0xFF221C16);
        graphics.renderOutline(badgeX, badgeY, 60, 48, 0xFFD4AF37);
        graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.card.rank_label"), badgeX + 30, badgeY + 5, 0xFFAAAAAA);
        graphics.drawCenteredString(this.font, "§l" + data.rankLetter(), badgeX + 30, badgeY + 18, 0xFFFFD700);
        Component rankTitleComp = Component.translatable("rank.mushokuguild." + data.rankLetter().toLowerCase());
        graphics.drawCenteredString(this.font, rankTitleComp, badgeX + 30, badgeY + 34, 0xFFCCCCCC);

        // Adventurer Info (Top Left)
        int infoX = cardX + 18;
        int infoY = cardY + 28;
        graphics.drawString(this.font, Component.translatable("gui.mushokuguild.card.adventurer").append("§f§l" + data.playerName()), infoX, infoY, 0xFFFFFFFF, true);
        graphics.drawString(this.font, Component.translatable("gui.mushokuguild.card.party").append("§6" + data.partyName()), infoX, infoY + 13, 0xFFE0E0E0, true);
        graphics.drawString(this.font, Component.translatable("gui.mushokuguild.card.party_rank").append("§e[" + data.effectiveRankLetter() + "]"), infoX, infoY + 26, 0xFFE0E0E0, true);

        // Party members
        if (!data.partyMembers().isEmpty()) {
            StringBuilder membersStr = new StringBuilder();
            for (int i = 0; i < Math.min(3, data.partyMembers().size()); i++) {
                membersStr.append(data.partyMembers().get(i)).append(" ");
            }
            if (data.partyMembers().size() > 3) membersStr.append("...");
            graphics.drawString(this.font, Component.translatable("gui.mushokuguild.card.party_members").append("§7" + membersStr), infoX, infoY + 39, 0xFFAAAAAA, true);
        }

        // Section Separator
        int sepY = cardY + 82;
        graphics.fill(cardX + 16, sepY, cardX + cardWidth - 16, sepY + 1, 0x44B8860B);

        // Track Record Header (Послужной список)
        graphics.drawString(this.font, Component.translatable("gui.mushokuguild.card.track_record"), infoX, sepY + 6, 0xFFFFE082, true);
        Component compCount = Component.translatable("gui.mushokuguild.card.completed_count", data.totalCompleted());
        Component failCount = Component.translatable("gui.mushokuguild.card.failed_count", data.totalFailed());
        graphics.drawString(this.font, Component.literal("§a").append(compCount).append(" §7| §c").append(failCount), cardX + cardWidth - 145, sepY + 6, 0xFFFFFFFF, true);

        // Rank Breakdown Grid
        int gridY = sepY + 20;
        int col1X = infoX;
        int col2X = infoX + 70;
        int col3X = infoX + 140;
        int col4X = infoX + 210;

        graphics.drawString(this.font, "§7[F]: §f" + data.completedF(), col1X, gridY, 0xFFCCCCCC, true);
        graphics.drawString(this.font, "§2[E]: §f" + data.completedE(), col2X, gridY, 0xFFCCCCCC, true);
        graphics.drawString(this.font, "§1[D]: §f" + data.completedD(), col3X, gridY, 0xFFCCCCCC, true);
        graphics.drawString(this.font, "§5[C]: §f" + data.completedC(), col4X, gridY, 0xFFCCCCCC, true);

        graphics.drawString(this.font, "§6[B]: §f" + data.completedB(), col1X, gridY + 13, 0xFFCCCCCC, true);
        graphics.drawString(this.font, "§b[A]: §f" + data.completedA(), col2X, gridY + 13, 0xFFCCCCCC, true);
        graphics.drawString(this.font, "§c[S]: §f" + data.completedS(), col3X, gridY + 13, 0xFFCCCCCC, true);
        graphics.drawString(this.font, "§d[SS]: §f" + data.completedSS(), col4X, gridY + 13, 0xFFCCCCCC, true);

        // Penalty debt notice if present
        if (data.penaltyDebt() > 0) {
            graphics.fill(cardX + 16, gridY + 30, cardX + cardWidth - 16, gridY + 44, 0x55880000);
            graphics.renderOutline(cardX + 16, gridY + 30, cardWidth - 32, 14, 0xFFAA2222);
            graphics.drawString(this.font, Component.translatable("gui.mushokuguild.card.debt_warning", data.penaltyDebt()), cardX + 22, gridY + 33, 0xFFFF6666, true);
        }

        // Mana & Blood Bond Seal Plate (Bottom)
        int sealY = cardY + cardHeight - 48;
        graphics.fill(cardX + 16, sealY, cardX + cardWidth - 16, cardY + cardHeight - 12, 0xFF14110E);
        graphics.renderOutline(cardX + 16, sealY, cardWidth - 32, 36, 0xFF8B0000); // Crimson Blood Border
        graphics.renderOutline(cardX + 18, sealY + 2, cardWidth - 36, 32, 0xFF1E90FF); // Cyan Mana Inner Border

        graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.card.seal"), cardX + cardWidth / 2, sealY + 6, 0xFF00FFFF);
        graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.card.mana_id").append("§7" + data.manaSignature()), cardX + cardWidth / 2, sealY + 19, 0xFFAAAAAA);
    }

    private void renderCornerDecorations(GuiGraphics graphics, int x, int y, int w, int h) {
        int gold = 0xFFFFD700;
        // Top Left
        graphics.fill(x - 2, y - 2, x + 6, y, gold);
        graphics.fill(x - 2, y - 2, x, y + 6, gold);
        // Top Right
        graphics.fill(x + w - 6, y - 2, x + w + 2, y, gold);
        graphics.fill(x + w, y - 2, x + w + 2, y + 6, gold);
        // Bottom Left
        graphics.fill(x - 2, y + h, x + 6, y + h + 2, gold);
        graphics.fill(x - 2, y + h - 6, x, y + h + 2, gold);
        // Bottom Right
        graphics.fill(x + w - 6, y + h, x + w + 2, y + h + 2, gold);
        graphics.fill(x + w, y + h - 6, x + w + 2, y + h + 2, gold);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_E) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
