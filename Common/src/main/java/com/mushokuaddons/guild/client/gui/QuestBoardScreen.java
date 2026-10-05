package com.mushokuaddons.guild.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mushokuaddons.guild.network.OpenQuestBoardPacket;
import com.mushokuaddons.guild.network.TearNoticePacket;
import dev.architectury.networking.NetworkManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class QuestBoardScreen extends Screen {
    private final BlockPos boardPos;
    private final List<OpenQuestBoardPacket.BoardQuestEntry> quests;

    private int boardWidth = 420;
    private int boardHeight = 260;
    private int boardX;
    private int boardY;

    private int selectedQuestIndex = 0;

    public QuestBoardScreen(BlockPos boardPos, List<OpenQuestBoardPacket.BoardQuestEntry> quests) {
        super(Component.translatable("gui.mushokuguild.board.screen_title"));
        this.boardPos = boardPos;
        this.quests = new ArrayList<>(quests);
    }

    @Override
    protected void init() {
        super.init();
        boardWidth = Math.min(420, this.width - 30);
        boardHeight = Math.min(260, this.height - 30);
        boardX = (this.width - boardWidth) / 2;
        boardY = (this.height - boardHeight) / 2;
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

        // Wooden Quest Board Base
        graphics.fill(boardX - 4, boardY - 4, boardX + boardWidth + 4, boardY + boardHeight + 4, 0x66000000);
        graphics.fill(boardX, boardY, boardX + boardWidth, boardY + boardHeight, 0xFF3E2723); // Dark wood

        // Wood grain / frame borders
        graphics.renderOutline(boardX, boardY, boardWidth, boardHeight, 0xFF8D6E63);
        graphics.renderOutline(boardX + 2, boardY + 2, boardWidth - 4, boardHeight - 4, 0xFF271A17);
        graphics.renderOutline(boardX + 4, boardY + 4, boardWidth - 8, boardHeight - 8, 0xFF5D4037);

        // Board Header Banner
        int bannerY = boardY + 8;
        graphics.fill(boardX + 16, bannerY, boardX + boardWidth - 16, bannerY + 20, 0xFF2A1B17);
        graphics.renderOutline(boardX + 16, bannerY, boardWidth - 32, 20, 0xFFD4AF37);
        graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.board.title"), boardX + boardWidth / 2, bannerY + 6, 0xFFFFE082);

        if (quests.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.board.empty_title"), boardX + boardWidth / 2, boardY + boardHeight / 2 - 10, 0xFFAAAAAA);
            graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.board.empty_subtitle"), boardX + boardWidth / 2, boardY + boardHeight / 2 + 6, 0xFF777777);
            return;
        }

        // Layout: Left column = Quest Notices list, Right column = Selected Notice inspection & "Сорвать" button
        int listWidth = 160;
        int listX = boardX + 16;
        int listY = boardY + 36;
        int listHeight = boardHeight - 48;

        graphics.fill(listX, listY, listX + listWidth, listY + listHeight, 0xFF261916);
        graphics.renderOutline(listX, listY, listWidth, listHeight, 0xFF5D4037);

        // Render notices in list
        for (int i = 0; i < quests.size(); i++) {
            OpenQuestBoardPacket.BoardQuestEntry q = quests.get(i);
            int itemY = listY + 4 + (i * 32);
            if (itemY + 28 > listY + listHeight) break;

            boolean isSelected = i == selectedQuestIndex;
            boolean isHovered = mouseX >= listX + 4 && mouseX <= listX + listWidth - 4 &&
                                mouseY >= itemY && mouseY <= itemY + 28;

            int bgCol = isSelected ? 0xFF5D4037 : (isHovered ? 0xFF3E2723 : 0xFF2D1E1B);
            int borderCol = isSelected ? 0xFFFFD700 : (isHovered ? 0xFF8D6E63 : 0xFF3E2723);

            graphics.fill(listX + 4, itemY, listX + listWidth - 4, itemY + 28, bgCol);
            graphics.renderOutline(listX + 4, itemY, listWidth - 8, 28, borderCol);

            // Small Pin/Nail dot
            graphics.fill(listX + listWidth / 2 - 2, itemY + 1, listX + listWidth / 2 + 2, itemY + 3, 0xFFB0BEC5);

            // Rank & title
            String rankCol = getRankColorCode(q.rankLetter());
            graphics.drawString(this.font, rankCol + "[" + q.rankLetter() + "] §f" + trim(q.title(), 16), listX + 8, itemY + 6, 0xFFFFFFFF, true);
            graphics.drawString(this.font, "§a" + q.rewardEmeralds() + " §7" + Component.translatable("gui.mushokuguild.board.emeralds_short").getString() + " §8| §c-" + q.penaltyEmeralds(), listX + 8, itemY + 16, 0xFFAAAAAA, true);
        }

        // Right side: Selected Quest Parchment Detail View
        int detailX = listX + listWidth + 12;
        int detailY = listY;
        int detailWidth = boardWidth - listWidth - 44;
        int detailHeight = listHeight;

        // Paper Parchment background
        graphics.fill(detailX, detailY, detailX + detailWidth, detailY + detailHeight, 0xFFF5E6C8); // Warm parchment
        graphics.renderOutline(detailX, detailY, detailWidth, detailHeight, 0xFFC7A76D);
        graphics.renderOutline(detailX + 1, detailY + 1, detailWidth - 2, detailHeight - 2, 0xFFD8C29D);

        // Iron nail holding the parchment
        graphics.fill(detailX + detailWidth / 2 - 3, detailY + 3, detailX + detailWidth / 2 + 3, detailY + 7, 0xFF455A64);

        if (selectedQuestIndex >= 0 && selectedQuestIndex < quests.size()) {
            OpenQuestBoardPacket.BoardQuestEntry selected = quests.get(selectedQuestIndex);

            int textY = detailY + 14;
            // Title & Rank
            String rankCol = getRankColorCode(selected.rankLetter());
            graphics.drawString(this.font, rankCol + Component.translatable("gui.mushokuguild.board.rank_label", selected.rankLetter()).getString(), detailX + 12, textY, 0xFF2A1C0E, false);
            textY += 13;

            graphics.drawString(this.font, "§l" + selected.title(), detailX + 12, textY, 0xFF1B1107, false);
            textY += 13;

            graphics.drawString(this.font, Component.translatable("gui.mushokuguild.board.client").append("§5" + selected.client()), detailX + 12, textY, 0xFF555555, false);
            textY += 12;

            // Separator
            graphics.fill(detailX + 10, textY, detailX + detailWidth - 10, textY + 1, 0xFFC7A76D);
            textY += 6;

            // Description wrapped
            List<FormattedCharSequence> descLines = this.font.split(Component.literal("§0" + selected.description()), detailWidth - 24);
            for (FormattedCharSequence line : descLines) {
                graphics.drawString(this.font, line, detailX + 12, textY, 0xFF2A1C0E, false);
                textY += 10;
            }

            // Stats bottom area
            int statsY = detailY + detailHeight - 56;
            graphics.fill(detailX + 10, statsY, detailX + detailWidth - 10, statsY + 1, 0xFFC7A76D);
            statsY += 5;

            graphics.drawString(this.font, Component.translatable("gui.mushokuguild.board.reward").append("§a§l" + selected.rewardEmeralds() + " " + Component.translatable("gui.mushokuguild.board.emeralds_short").getString()), detailX + 12, statsY, 0xFF006600, false);
            graphics.drawString(this.font, Component.translatable("gui.mushokuguild.board.penalty").append("§c" + selected.penaltyEmeralds() + " " + Component.translatable("gui.mushokuguild.board.emeralds_short").getString()), detailX + 12, statsY + 11, 0xFF880000, false);

            Component timeComp = selected.timeLimitSeconds() > 0 ?
                    Component.translatable("gui.mushokuguild.board.time_limit").append("§e" + (selected.timeLimitSeconds() / 60) + " " + Component.translatable("gui.mushokuguild.board.time_minutes", (selected.timeLimitSeconds() / 60)).getString()) :
                    Component.translatable("gui.mushokuguild.board.time_limit").append(Component.translatable("gui.mushokuguild.board.time_unlimited"));
            graphics.drawString(this.font, timeComp, detailX + 12, statsY + 22, 0xFF666666, false);

            // "СОРВАТЬ ОБЪЯВЛЕНИЕ" Button
            int btnX = detailX + detailWidth - 110;
            int btnY = detailY + detailHeight - 26;
            int btnW = 100;
            int btnH = 20;

            boolean btnHovered = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
            int btnBg = btnHovered ? 0xFF8D6E63 : 0xFF5D4037;
            int btnBorder = btnHovered ? 0xFFFFD700 : 0xFF3E2723;

            graphics.fill(btnX, btnY, btnX + btnW, btnY + btnH, btnBg);
            graphics.renderOutline(btnX, btnY, btnW, btnH, btnBorder);
            graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.board.tear_btn"), btnX + btnW / 2, btnY + 6, 0xFFFFFFFF);
        }
    }

    private String getRankColorCode(String letter) {
        return switch (letter) {
            case "F" -> "§7";
            case "E" -> "§2";
            case "D" -> "§1";
            case "C" -> "§5";
            case "B" -> "§6";
            case "A" -> "§b";
            case "S" -> "§c";
            case "SS" -> "§d";
            default -> "§f";
        };
    }

    private String trim(String str, int len) {
        if (str.length() <= len) return str;
        return str.substring(0, len) + "..";
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int listWidth = 160;
            int listX = boardX + 16;
            int listY = boardY + 36;
            int listHeight = boardHeight - 48;

            for (int i = 0; i < quests.size(); i++) {
                int itemY = listY + 4 + (i * 32);
                if (itemY + 28 > listY + listHeight) break;

                if (mouseX >= listX + 4 && mouseX <= listX + listWidth - 4 &&
                    mouseY >= itemY && mouseY <= itemY + 28) {
                    selectedQuestIndex = i;
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    return true;
                }
            }

            // Check "Tear Notice" button click
            if (selectedQuestIndex >= 0 && selectedQuestIndex < quests.size()) {
                int detailX = listX + listWidth + 12;
                int detailWidth = boardWidth - listWidth - 44;
                int detailHeight = listHeight;
                int btnX = detailX + detailWidth - 110;
                int btnY = listY + detailHeight - 26;
                int btnW = 100;
                int btnH = 20;

                if (mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH) {
                    OpenQuestBoardPacket.BoardQuestEntry tornQuest = quests.remove(selectedQuestIndex);
                    NetworkManager.sendToServer(new TearNoticePacket(boardPos, tornQuest.id()));
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1f));

                    if (selectedQuestIndex >= quests.size()) {
                        selectedQuestIndex = Math.max(0, quests.size() - 1);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
