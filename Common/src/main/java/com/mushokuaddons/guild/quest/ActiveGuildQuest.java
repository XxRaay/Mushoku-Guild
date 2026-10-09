package com.mushokuaddons.guild.quest;

import net.minecraft.nbt.CompoundTag;

import org.jetbrains.annotations.Nullable;
import java.util.UUID;

public class ActiveGuildQuest {
    private final GuildQuest quest;
    private int currentProgress;
    private int timeRemainingTicks;
    private boolean completed;
    private boolean partyQuest;
    @Nullable
    private UUID partyId;
    @Nullable
    private UUID leaderId;

    public ActiveGuildQuest(GuildQuest quest) {
        this(quest, false, null, null);
    }

    public ActiveGuildQuest(GuildQuest quest, boolean partyQuest, @Nullable UUID partyId, @Nullable UUID leaderId) {
        this.quest = quest;
        this.currentProgress = 0;
        this.timeRemainingTicks = quest.timeLimitSeconds() * 20;
        this.completed = false;
        this.partyQuest = partyQuest;
        this.partyId = partyId;
        this.leaderId = leaderId;
    }

    public ActiveGuildQuest(GuildQuest quest, int currentProgress, int timeRemainingTicks, boolean completed,
                            boolean partyQuest, @Nullable UUID partyId, @Nullable UUID leaderId) {
        this.quest = quest;
        this.currentProgress = currentProgress;
        this.timeRemainingTicks = timeRemainingTicks;
        this.completed = completed;
        this.partyQuest = partyQuest;
        this.partyId = partyId;
        this.leaderId = leaderId;
    }

    public GuildQuest getQuest() {
        return quest;
    }

    public boolean isPartyQuest() {
        return partyQuest;
    }

    @Nullable
    public UUID getPartyId() {
        return partyId;
    }

    @Nullable
    public UUID getLeaderId() {
        return leaderId;
    }

    public void setLeaderId(@Nullable UUID leaderId) {
        this.leaderId = leaderId;
    }

    public int getCurrentProgress() {
        return currentProgress;
    }

    public void incrementProgress(int amount) {
        this.currentProgress = Math.min(quest.targetCount(), this.currentProgress + amount);
        if (this.currentProgress >= quest.targetCount()) {
            this.completed = true;
        }
    }

    public void setProgress(int progress) {
        this.currentProgress = Math.min(quest.targetCount(), Math.max(0, progress));
        this.completed = this.currentProgress >= quest.targetCount();
    }

    public int getTimeRemainingTicks() {
        return timeRemainingTicks;
    }

    /**
     * Ticks down time. Returns true if timer just expired!
     */
    public boolean tick() {
        if (!quest.isTimed() || completed) return false;
        if (timeRemainingTicks > 0) {
            timeRemainingTicks--;
            return timeRemainingTicks <= 0;
        }
        return false;
    }

    public boolean isExpired() {
        return quest.isTimed() && timeRemainingTicks <= 0 && !completed;
    }

    public boolean isCompleted() {
        return completed || currentProgress >= quest.targetCount();
    }

    public String getFormattedRemainingTime() {
        if (!quest.isTimed()) return "Неограничено";
        int totalSecs = Math.max(0, timeRemainingTicks / 20);
        int mins = totalSecs / 60;
        int secs = totalSecs % 60;
        return String.format("%02d:%02d", mins, secs);
    }

    public CompoundTag saveToTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("quest_id", quest.id());
        tag.putInt("progress", currentProgress);
        tag.putInt("time_remaining", timeRemainingTicks);
        tag.putBoolean("completed", completed);
        tag.putBoolean("party_quest", partyQuest);
        if (partyId != null) {
            tag.putUUID("party_id", partyId);
        }
        if (leaderId != null) {
            tag.putUUID("leader_id", leaderId);
        }
        return tag;
    }

    public static ActiveGuildQuest loadFromTag(CompoundTag tag) {
        String questId = tag.getString("quest_id");
        GuildQuest q = QuestPool.getById(questId);
        if (q == null) return null;

        int progress = tag.getInt("progress");
        int timeRemaining = tag.getInt("time_remaining");
        boolean completed = tag.getBoolean("completed");
        boolean partyQuest = tag.getBoolean("party_quest");
        UUID partyId = tag.hasUUID("party_id") ? tag.getUUID("party_id") : null;
        UUID leaderId = tag.hasUUID("leader_id") ? tag.getUUID("leader_id") : null;
        return new ActiveGuildQuest(q, progress, timeRemaining, completed, partyQuest, partyId, leaderId);
    }
}
