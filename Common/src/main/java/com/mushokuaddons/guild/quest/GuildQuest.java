package com.mushokuaddons.guild.quest;

import com.mushokuaddons.guild.adventurer.AdventurerRank;
import net.minecraft.network.chat.Component;

public record GuildQuest(
        String id,
        AdventurerRank rank,
        String title,
        String client,
        String description,
        QuestObjectiveType type,
        String targetId,
        int targetCount,
        int rewardEmeralds,
        int penaltyEmeralds,
        int timeLimitSeconds
) {
    public boolean isTimed() {
        return timeLimitSeconds > 0;
    }

    public Component getFormattedTitle() {
        return Component.literal("[" + rank.getLetter() + "] " + title).withStyle(rank.getFormatting());
    }

    public String getFormattedTimeLimit() {
        if (!isTimed()) return Component.translatable("gui.mushokuguild.board.time_unlimited").getString();
        int mins = timeLimitSeconds / 60;
        int secs = timeLimitSeconds % 60;
        return String.format("%02d:%02d", mins, secs);
    }
}
