package com.mushokuaddons.guild.quest;

import net.minecraft.nbt.CompoundTag;

public class ActiveGuildQuest {
    private final GuildQuest quest;
    private int currentProgress;
    private int timeRemainingTicks;
    private boolean completed;

    public ActiveGuildQuest(GuildQuest quest) {
        this.quest = quest;
        this.currentProgress = 0;
        this.timeRemainingTicks = quest.timeLimitSeconds() * 20;
        this.completed = false;
    }

    public ActiveGuildQuest(GuildQuest quest, int currentProgress, int timeRemainingTicks, boolean completed) {
        this.quest = quest;
        this.currentProgress = currentProgress;
        this.timeRemainingTicks = timeRemainingTicks;
        this.completed = completed;
    }

    public GuildQuest getQuest() {
        return quest;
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
        return tag;
    }

    public static ActiveGuildQuest loadFromTag(CompoundTag tag) {
        String questId = tag.getString("quest_id");
        GuildQuest q = QuestPool.getById(questId);
        if (q == null) return null;

        int progress = tag.getInt("progress");
        int timeRemaining = tag.getInt("time_remaining");
        boolean completed = tag.getBoolean("completed");
        return new ActiveGuildQuest(q, progress, timeRemaining, completed);
    }
}
