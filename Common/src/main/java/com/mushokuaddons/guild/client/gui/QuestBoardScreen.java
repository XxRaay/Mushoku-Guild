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

import com.mushokuaddons.guild.init.ModItems;
import com.mushokuaddons.guild.item.QuestNoticeItem;
import com.mushokuaddons.guild.network.ReturnNoticePacket;
import net.minecraft.world.item.ItemStack;

public class QuestBoardScreen extends Screen {
    private final BlockPos boardPos;
    private final List<OpenQuestBoardPacket.BoardQuestEntry> quests;

    private int boardWidth = 420;
    private int boardHeight = 260;
    private int boardX;
    private int boardY;

    private int selectedQuestIndex = 0;
    private int questScrollOffset = 0;
    private boolean isDraggingQuestScroll = false;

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
        int maxVisibleQuests = Math.max(1, (boardHeight - 48 - 8) / 32);
        int maxScroll = Math.max(0, quests.size() - maxVisibleQuests);
        questScrollOffset = Math.max(0, Math.min(questScrollOffset, maxScroll));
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
            graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.board.empty_title"), boardX + boardWidth / 2, boardY + boardHeight / 2 - 20, 0xFFAAAAAA);
            graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.board.empty_subtitle"), boardX + boardWidth / 2, boardY + boardHeight / 2 - 4, 0xFF777777);

            ItemStack heldNotice = findNoticeInPlayerInv();
            if (!heldNotice.isEmpty()) {
                int retBtnW = 140;
                int retBtnH = 20;
                int retBtnX = boardX + (boardWidth - retBtnW) / 2;
                int retBtnY = boardY + boardHeight / 2 + 18;
                boolean retHovered = mouseX >= retBtnX && mouseX <= retBtnX + retBtnW && mouseY >= retBtnY && mouseY <= retBtnY + retBtnH;
                int retBg = retHovered ? 0xFF4E6B4E : 0xFF2E4B2E;
                int retBorder = retHovered ? 0xFF81C784 : 0xFF1B331B;
                graphics.fill(retBtnX, retBtnY, retBtnX + retBtnW, retBtnY + retBtnH, retBg);
                graphics.renderOutline(retBtnX, retBtnY, retBtnW, retBtnH, retBorder);
                graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.board.return_btn"), retBtnX + retBtnW / 2, retBtnY + 6, 0xFFFFFFFF);
            }
            return;
        }

        // Layout: Left column = Quest Notices list, Right column = Selected Notice inspection & "Сорвать" button
        int listWidth = 160;
        int listX = boardX + 16;
        int listY = boardY + 36;
        int listHeight = boardHeight - 48;

        graphics.fill(listX, listY, listX + listWidth, listY + listHeight, 0xFF261916);
        graphics.renderOutline(listX, listY, listWidth, listHeight, 0xFF5D4037);

        int maxVisibleQuests = Math.max(1, (listHeight - 8) / 32);
        int maxScroll = Math.max(0, quests.size() - maxVisibleQuests);
        boolean hasScrollBar = quests.size() > maxVisibleQuests;
        int scrollbarWidth = 5;
        int cardW = hasScrollBar ? (listWidth - 8 - scrollbarWidth - 3) : (listWidth - 8);

        // Render notices in list
        for (int vi = 0; vi < maxVisibleQuests; vi++) {
            int i = vi + questScrollOffset;
            if (i >= quests.size()) break;
            OpenQuestBoardPacket.BoardQuestEntry q = quests.get(i);
            int itemY = listY + 4 + (vi * 32);

            boolean isSelected = i == selectedQuestIndex;
            boolean isHovered = mouseX >= listX + 4 && mouseX <= listX + 4 + cardW &&
                                mouseY >= itemY && mouseY <= itemY + 28;

            int bgCol = isSelected ? 0xFF5D4037 : (isHovered ? 0xFF3E2723 : 0xFF2D1E1B);
            int borderCol = isSelected ? 0xFFFFD700 : (isHovered ? 0xFF8D6E63 : 0xFF3E2723);

            graphics.fill(listX + 4, itemY, listX + 4 + cardW, itemY + 28, bgCol);
            graphics.renderOutline(listX + 4, itemY, cardW, 28, borderCol);

            // Small Pin/Nail dot
            graphics.fill(listX + 4 + cardW / 2 - 2, itemY + 1, listX + 4 + cardW / 2 + 2, itemY + 3, 0xFFB0BEC5);

            // Rank & title
            String rankCol = getRankColorCode(q.rankLetter());
            com.mushokuaddons.guild.quest.GuildQuest listGq = com.mushokuaddons.guild.quest.QuestPool.getById(q.id());
            String listTitle = listGq != null ? Component.translatableWithFallback("quest.mushokuguild." + listGq.id() + ".title", listGq.title()).getString() : q.title();
            graphics.drawString(this.font, rankCol + "[" + q.rankLetter() + "] §f" + trim(listTitle, cardW > 146 ? 16 : 14), listX + 8, itemY + 6, 0xFFFFFFFF, true);
            graphics.drawString(this.font, "§a" + q.rewardEmeralds() + " §7" + Component.translatable("gui.mushokuguild.board.emeralds_short").getString() + " §8| §c-" + q.penaltyEmeralds(), listX + 8, itemY + 16, 0xFFAAAAAA, true);
        }

        // Render list scrollbar
        if (hasScrollBar) {
            int trackX = listX + listWidth - scrollbarWidth - 3;
            int trackY = listY + 4;
            int trackH = listHeight - 8;

            // Track background & outline
            graphics.fill(trackX, trackY, trackX + scrollbarWidth, trackY + trackH, 0xFF1B110E);
            graphics.renderOutline(trackX, trackY, scrollbarWidth, trackH, 0xFF4A342E);

            // Thumb
            int thumbH = Math.max(16, (trackH * maxVisibleQuests) / quests.size());
            int thumbY = trackY + (int) ((float) questScrollOffset / maxScroll * (trackH - thumbH));

            boolean isThumbHovered = mouseX >= trackX - 2 && mouseX <= trackX + scrollbarWidth + 2 &&
                                     mouseY >= thumbY && mouseY <= thumbY + thumbH;
            int thumbBg = (isDraggingQuestScroll || isThumbHovered) ? 0xFFFFD700 : 0xFF8D6E63;
            int thumbBorder = (isDraggingQuestScroll || isThumbHovered) ? 0xFFFFE898 : 0xFF5D4037;

            graphics.fill(trackX + 1, thumbY + 1, trackX + scrollbarWidth - 1, thumbY + thumbH - 1, thumbBg);
            graphics.renderOutline(trackX, thumbY, scrollbarWidth, thumbH, thumbBorder);

            if (questScrollOffset > 0) {
                graphics.drawString(this.font, "▲", trackX - 1, trackY - 9, 0xFFD4AF37, false);
            }
            if (questScrollOffset < maxScroll) {
                graphics.drawString(this.font, "▼", trackX - 1, trackY + trackH + 2, 0xFFD4AF37, false);
            }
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

            int textY = detailY + 12;
            // Title & Rank
            String rankCol = getRankColorCode(selected.rankLetter());
            graphics.drawString(this.font, rankCol + Component.translatable("gui.mushokuguild.board.rank_label", selected.rankLetter()).getString(), detailX + 12, textY, 0xFF2A1C0E, false);
            textY += 12;

            com.mushokuaddons.guild.quest.GuildQuest selGq = com.mushokuaddons.guild.quest.QuestPool.getById(selected.id());
            String selTitle = selGq != null ? Component.translatableWithFallback("quest.mushokuguild." + selGq.id() + ".title", selGq.title()).getString() : selected.title();
            String selClient = selGq != null ? Component.translatableWithFallback("quest.mushokuguild." + selGq.id() + ".client", selGq.client()).getString() : selected.client();
            String selDesc = selGq != null ? Component.translatableWithFallback("quest.mushokuguild." + selGq.id() + ".desc", selGq.description()).getString() : selected.description();
            String selObj = selGq != null ? selGq.getFormattedObjective() : selected.objective();

            graphics.drawString(this.font, "§l" + selTitle, detailX + 12, textY, 0xFF1B1107, false);
            textY += 12;

            graphics.drawString(this.font, Component.translatable("gui.mushokuguild.board.client").append("§5" + selClient), detailX + 12, textY, 0xFF555555, false);
            textY += 11;

            // Separator
            graphics.fill(detailX + 10, textY, detailX + detailWidth - 10, textY + 1, 0xFFC7A76D);
            textY += 6;

            // Description wrapped
            List<FormattedCharSequence> descLines = this.font.split(Component.literal("§0" + selDesc), detailWidth - 24);
            for (FormattedCharSequence line : descLines) {
                graphics.drawString(this.font, line, detailX + 12, textY, 0xFF2A1C0E, false);
                textY += 10;
            }

            // Objective Box
            if (selObj != null && !selObj.isEmpty()) {
                textY += 4;
                graphics.fill(detailX + 10, textY, detailX + detailWidth - 10, textY + 16, 0x14000000);
                graphics.renderOutline(detailX + 10, textY, detailWidth - 20, 16, 0xFFBCAAA4);
                graphics.drawString(this.font, "§8" + Component.translatable("gui.mushokuguild.board.objective").getString() + " §1§l" + selObj, detailX + 14, textY + 4, 0xFF0D47A1, false);
            }

            // Stats bottom area
            int statsY = detailY + detailHeight - 68;
            graphics.fill(detailX + 10, statsY, detailX + detailWidth - 10, statsY + 1, 0xFFC7A76D);

            // Line 1: Reward and Penalty
            graphics.drawString(this.font, Component.translatable("gui.mushokuguild.board.reward").append("§2§l" + selected.rewardEmeralds() + " " + Component.translatable("gui.mushokuguild.board.emeralds_short").getString()), detailX + 12, statsY + 5, 0xFF1B5E20, false);
            graphics.drawString(this.font, Component.translatable("gui.mushokuguild.board.penalty").append("§4§l" + selected.penaltyEmeralds() + " " + Component.translatable("gui.mushokuguild.board.emeralds_short").getString()), detailX + 12, statsY + 16, 0xFFB71C1C, false);

            // Line 2: Time limit in dark high-contrast style
            String timeVal = selected.timeLimitSeconds() > 0 ?
                    "§9§l" + (selected.timeLimitSeconds() / 60) + " " + Component.translatable("gui.mushokuguild.board.time_minutes", (selected.timeLimitSeconds() / 60)).getString() :
                    "§2§l" + Component.translatable("gui.mushokuguild.board.time_unlimited").getString();
            Component timeComp = Component.translatable("gui.mushokuguild.board.time_limit").append(timeVal);
            graphics.drawString(this.font, timeComp, detailX + 12, statsY + 28, 0xFF3E2723, false);

            // Bottom Buttons row: statsY + 42 = detailY + detailHeight - 26
            int btnY = detailY + detailHeight - 26;
            int btnH = 20;

            // "СОРВАТЬ ОБЪЯВЛЕНИЕ" Button (Right side)
            int btnW = 95;
            int btnX = detailX + detailWidth - btnW - 10;

            boolean btnHovered = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
            int btnBg = btnHovered ? 0xFF8D6E63 : 0xFF5D4037;
            int btnBorder = btnHovered ? 0xFFFFD700 : 0xFF3E2723;

            graphics.fill(btnX, btnY, btnX + btnW, btnY + btnH, btnBg);
            graphics.renderOutline(btnX, btnY, btnW, btnH, btnBorder);
            graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.board.tear_btn"), btnX + btnW / 2, btnY + 6, 0xFFFFFFFF);

            // "ПОВЕСИТЬ ЛИСТОК" Button (Left side, if player has a notice in inventory)
            ItemStack heldNotice = findNoticeInPlayerInv();
            if (!heldNotice.isEmpty()) {
                int retBtnX = detailX + 10;
                int retBtnW = 95;
                boolean retHovered = mouseX >= retBtnX && mouseX <= retBtnX + retBtnW && mouseY >= btnY && mouseY <= btnY + btnH;
                int retBg = retHovered ? 0xFF4E6B4E : 0xFF2E4B2E;
                int retBorder = retHovered ? 0xFF81C784 : 0xFF1B331B;

                graphics.fill(retBtnX, btnY, retBtnX + retBtnW, btnY + btnH, retBg);
                graphics.renderOutline(retBtnX, btnY, retBtnW, btnH, retBorder);
                graphics.drawCenteredString(this.font, Component.translatable("gui.mushokuguild.board.return_btn"), retBtnX + retBtnW / 2, btnY + 6, 0xFFFFFFFF);
            }
        }
    }

    private ItemStack findNoticeInPlayerInv() {
        if (Minecraft.getInstance().player == null) return ItemStack.EMPTY;
        for (ItemStack stack : Minecraft.getInstance().player.getInventory().items) {
            if (stack.is(ModItems.QUEST_NOTICE.get())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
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
            // Handle Return Notice button on empty board
            if (quests.isEmpty()) {
                ItemStack heldNotice = findNoticeInPlayerInv();
                if (!heldNotice.isEmpty()) {
                    int retBtnW = 140;
                    int retBtnH = 20;
                    int retBtnX = boardX + (boardWidth - retBtnW) / 2;
                    int retBtnY = boardY + boardHeight / 2 + 18;
                    if (mouseX >= retBtnX && mouseX <= retBtnX + retBtnW && mouseY >= retBtnY && mouseY <= retBtnY + retBtnH) {
                        String qId = QuestNoticeItem.getQuestId(heldNotice);
                        NetworkManager.sendToServer(new ReturnNoticePacket(boardPos, qId != null ? qId : ""));
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PUT, 1.0f));
                        return true;
                    }
                }
                return super.mouseClicked(mouseX, mouseY, button);
            }

            int listWidth = 160;
            int listX = boardX + 16;
            int listY = boardY + 36;
            int listHeight = boardHeight - 48;

            int maxVisibleQuests = Math.max(1, (listHeight - 8) / 32);
            int maxScroll = Math.max(0, quests.size() - maxVisibleQuests);
            boolean hasScrollBar = quests.size() > maxVisibleQuests;
            int scrollbarWidth = 5;
            int cardW = hasScrollBar ? (listWidth - 8 - scrollbarWidth - 3) : (listWidth - 8);

            // Scrollbar track / thumb click
            if (hasScrollBar) {
                int trackX = listX + listWidth - scrollbarWidth - 3;
                int trackY = listY + 4;
                int trackH = listHeight - 8;
                if (mouseX >= trackX - 2 && mouseX <= trackX + scrollbarWidth + 2 &&
                    mouseY >= trackY && mouseY <= trackY + trackH) {
                    isDraggingQuestScroll = true;
                    updateQuestScrollFromMouse(mouseY, trackY, trackH);
                    return true;
                }
            }

            for (int vi = 0; vi < maxVisibleQuests; vi++) {
                int i = vi + questScrollOffset;
                if (i >= quests.size()) break;
                int itemY = listY + 4 + (vi * 32);

                if (mouseX >= listX + 4 && mouseX <= listX + 4 + cardW &&
                    mouseY >= itemY && mouseY <= itemY + 28) {
                    selectedQuestIndex = i;
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                    return true;
                }
            }

            // Check Buttons on detail view
            if (selectedQuestIndex >= 0 && selectedQuestIndex < quests.size()) {
                int detailX = listX + listWidth + 12;
                int detailWidth = boardWidth - listWidth - 44;
                int detailHeight = listHeight;
                int btnY = listY + detailHeight - 26;
                int btnH = 20;

                // "Tear Notice" button click
                int btnW = 95;
                int btnX = detailX + detailWidth - btnW - 10;
                if (mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH) {
                    OpenQuestBoardPacket.BoardQuestEntry tornQuest = quests.remove(selectedQuestIndex);
                    NetworkManager.sendToServer(new TearNoticePacket(boardPos, tornQuest.id()));
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1f));

                    if (selectedQuestIndex >= quests.size()) {
                        selectedQuestIndex = Math.max(0, quests.size() - 1);
                    }
                    int maxVisible = Math.max(1, (listHeight - 8) / 32);
                    int maxSc = Math.max(0, quests.size() - maxVisible);
                    if (questScrollOffset > maxSc) {
                        questScrollOffset = maxSc;
                    }
                    return true;
                }

                // "Return Notice" button click
                ItemStack heldNotice = findNoticeInPlayerInv();
                if (!heldNotice.isEmpty()) {
                    int retBtnX = detailX + 10;
                    int retBtnW = 95;
                    if (mouseX >= retBtnX && mouseX <= retBtnX + retBtnW && mouseY >= btnY && mouseY <= btnY + btnH) {
                        String qId = QuestNoticeItem.getQuestId(heldNotice);
                        NetworkManager.sendToServer(new ReturnNoticePacket(boardPos, qId != null ? qId : ""));
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PUT, 1.0f));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isDraggingQuestScroll) {
            int listY = boardY + 36;
            int listHeight = boardHeight - 48;
            updateQuestScrollFromMouse(mouseY, listY + 4, listHeight - 8);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        isDraggingQuestScroll = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void updateQuestScrollFromMouse(double mouseY, int trackY, int trackH) {
        int maxVisibleQuests = Math.max(1, trackH / 32);
        int maxScroll = Math.max(0, quests.size() - maxVisibleQuests);
        if (maxScroll <= 0) return;
        double relY = Math.max(0, Math.min(trackH, mouseY - trackY));
        questScrollOffset = Math.max(0, Math.min(maxScroll, (int) Math.round((relY / trackH) * maxScroll)));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_E) {
            this.onClose();
            return true;
        }

        int listHeight = boardHeight - 48;
        int maxVisibleQuests = Math.max(1, (listHeight - 8) / 32);

        if (keyCode == GLFW.GLFW_KEY_UP) {
            if (selectedQuestIndex > 0) {
                selectedQuestIndex--;
                if (selectedQuestIndex < questScrollOffset) {
                    questScrollOffset = selectedQuestIndex;
                }
                return true;
            }
        } else if (keyCode == GLFW.GLFW_KEY_DOWN) {
            if (selectedQuestIndex < quests.size() - 1) {
                selectedQuestIndex++;
                if (selectedQuestIndex >= questScrollOffset + maxVisibleQuests) {
                    questScrollOffset = selectedQuestIndex - maxVisibleQuests + 1;
                }
                return true;
            }
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int listHeight = boardHeight - 48;
        int maxVisibleQuests = Math.max(1, (listHeight - 8) / 32);
        int maxScroll = Math.max(0, quests.size() - maxVisibleQuests);

        if (maxScroll > 0) {
            if (scrollY > 0) {
                if (questScrollOffset > 0) {
                    questScrollOffset--;
                    return true;
                }
            } else if (scrollY < 0) {
                if (questScrollOffset < maxScroll) {
                    questScrollOffset++;
                    return true;
                }
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
