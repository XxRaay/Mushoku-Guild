package com.mushokuaddons.guild.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public class QuestTrackerHud {
    public static String questId = "";
    public static String title = "";
    public static String rankLetter = "F";
    public static String objective = "";
    public static int currentProgress = 0;
    public static int targetCount = 0;
    public static int timeRemainingTicks = 0;
    public static int penaltyEmeralds = 0;
    public static boolean isCompleted = false;
    public static boolean isPartyQuest = false;

    public static void clientTick() {
        if (!questId.isEmpty() && timeRemainingTicks > 0 && !isCompleted) {
            timeRemainingTicks--;
        }
    }

    public static void render(GuiGraphics graphics) {
        if (questId.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null) return;

        Font font = mc.font;
        int x = 12;
        int y = 50;
        int width = 180;
        int height = 66;

        // Dark fantasy banner background
        graphics.fill(x, y, x + width, y + height, 0xCC14110E);
        // Vertical Rank Accent Bar on left
        int accentCol = getRankColor(rankLetter);
        graphics.fill(x, y, x + 3, y + height, accentCol);
        // Panel outlines
        graphics.renderOutline(x, y, width, height, 0x558D6E63);

        // Header: [Party/Solo] [Rank] Title
        String badge = isPartyQuest ?
                net.minecraft.network.chat.Component.translatable("hud.mushokuguild.quest.badge_party").getString() :
                net.minecraft.network.chat.Component.translatable("hud.mushokuguild.quest.badge_solo").getString();
        String rankStr = "[" + rankLetter + "] ";
        com.mushokuaddons.guild.quest.GuildQuest gq = com.mushokuaddons.guild.quest.QuestPool.getById(questId);
        String titleDisplay = gq != null ?
                net.minecraft.network.chat.Component.translatableWithFallback("quest.mushokuguild." + gq.id() + ".title", gq.title()).getString() :
                title;
        graphics.drawString(font, badge + rankStr + titleDisplay, x + 8, y + 6, 0xFFFFFFFF, true);

        // Objective line (formatted using client's language)
        String objDisplay = gq != null ? gq.getFormattedObjective() : (objective.isEmpty() ? "" : objective);
        graphics.drawString(font, "§7" + net.minecraft.network.chat.Component.translatable("hud.mushokuguild.quest.target_label").getString() + " §e" + objDisplay, x + 8, y + 18, 0xFFFFFFFF, true);

        // Objective Progress Bar
        int barX = x + 8;
        int barY = y + 30;
        int barWidth = width - 16;
        int barHeight = 8;

        graphics.fill(barX, barY, barX + barWidth, barY + barHeight, 0xFF2A2218);
        graphics.renderOutline(barX, barY, barWidth, barHeight, 0xFF5D4037);

        float progressFraction = targetCount > 0 ? (float) currentProgress / (float) targetCount : 0f;
        int fillWidth = (int) (barWidth * Math.min(1.0f, Math.max(0.0f, progressFraction)));
        int fillCol = isCompleted ? 0xFF4CAF50 : 0xFFFFD700;
        graphics.fill(barX + 1, barY + 1, barX + fillWidth - 1, barY + barHeight - 1, fillCol);

        // Bottom row: Timer / Status on Left, Progress Count on Right
        int bottomY = y + 44;
        if (timeRemainingTicks > 0) {
            int totalSecs = timeRemainingTicks / 20;
            int mins = totalSecs / 60;
            int secs = totalSecs % 60;
            boolean lowTime = totalSecs < 60;
            String timeCol = lowTime ? (totalSecs % 2 == 0 ? "§c" : "§4") : "§6";
            String timerStr = timeCol + "⏳ " + String.format("%02d:%02d", mins, secs);
            graphics.drawString(font, timerStr, x + 8, bottomY, 0xFFFFFFFF, true);
        } else if (isCompleted) {
            graphics.drawString(font, "§a" + net.minecraft.network.chat.Component.translatable("hud.mushokuguild.quest.return_mira").getString(), x + 8, bottomY, 0xFF81C784, true);
        } else {
            graphics.drawString(font, "§7" + net.minecraft.network.chat.Component.translatable("hud.mushokuguild.quest.penalty", penaltyEmeralds).getString(), x + 8, bottomY, 0xFFAAAAAA, true);
        }

        // Progress Text on Right
        String progressStr = isCompleted ? "§a✔ " + net.minecraft.network.chat.Component.translatable("hud.mushokuguild.quest.completed").getString() : (currentProgress + " / " + targetCount);
        graphics.drawString(font, progressStr, barX + barWidth - font.width(progressStr), bottomY, 0xFFE0E0E0, true);
    }

    private static int getRankColor(String letter) {
        return switch (letter) {
            case "F" -> 0xFFAAAAAA;
            case "E" -> 0xFF4CAF50;
            case "D" -> 0xFF2196F3;
            case "C" -> 0xFF9C27B0;
            case "B" -> 0xFFFFD700;
            case "A" -> 0xFF00E5FF;
            case "S" -> 0xFFFF1744;
            case "SS" -> 0xFFE040FB;
            default -> 0xFFFFFFFF;
        };
    }
}
