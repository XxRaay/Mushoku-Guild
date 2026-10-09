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
        return Component.literal("[" + rank.getLetter() + "] ").withStyle(rank.getFormatting())
                .append(Component.translatableWithFallback("quest.mushokuguild." + id + ".title", title));
    }

    public Component getTitleComponent() {
        return Component.translatableWithFallback("quest.mushokuguild." + id + ".title", title);
    }

    public Component getClientComponent() {
        return Component.translatableWithFallback("quest.mushokuguild." + id + ".client", client);
    }

    public Component getDescriptionComponent() {
        return Component.translatableWithFallback("quest.mushokuguild." + id + ".desc", description);
    }

    public String getFormattedTimeLimit() {
        if (!isTimed()) return Component.translatable("gui.mushokuguild.board.time_unlimited").getString();
        int mins = timeLimitSeconds / 60;
        int secs = timeLimitSeconds % 60;
        return String.format("%02d:%02d", mins, secs);
    }

    public Component getTargetComponent() {
        try {
            net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.parse(targetId);
            if (type == QuestObjectiveType.KILL_ENTITY) {
                if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
                    var entityType = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(rl);
                    if (entityType != null) {
                        return entityType.getDescription();
                    }
                }
            } else if (type == QuestObjectiveType.GATHER_ITEM) {
                if (net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(rl)) {
                    var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl);
                    if (item != null) {
                        return item.getDescription();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return Component.literal(getTargetDisplayName());
    }

    public Component getFormattedObjectiveComponent() {
        Component targetName = getTargetComponent();
        return switch (type) {
            case KILL_ENTITY -> Component.translatable("quest.objective.kill", targetName, targetCount);
            case GATHER_ITEM -> Component.translatable("quest.objective.gather", targetName, targetCount);
            case EXPLORE -> Component.translatable("quest.objective.explore", targetName);
        };
    }

    public String getFormattedObjective() {
        return getFormattedObjectiveComponent().getString();
    }

    public String getShortObjective() {
        String targetName = getTargetDisplayName();
        return switch (type) {
            case KILL_ENTITY -> Component.translatable("quest.objective.kill_short", targetName).getString();
            case GATHER_ITEM -> Component.translatable("quest.objective.gather_short", targetName).getString();
            case EXPLORE -> Component.translatable("quest.objective.explore_short", targetName).getString();
        };
    }

    public String getTargetDisplayName() {
        try {
            net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.parse(targetId);
            if (type == QuestObjectiveType.KILL_ENTITY) {
                if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
                    var entityType = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(rl);
                    if (entityType != null) {
                        return entityType.getDescription().getString();
                    }
                }
            } else if (type == QuestObjectiveType.GATHER_ITEM) {
                if (net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(rl)) {
                    var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl);
                    if (item != null) {
                        return item.getDescription().getString();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        String path = targetId.contains(":") ? targetId.split(":")[1] : targetId;
        String[] words = path.split("_");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return sb.toString();
    }
}
