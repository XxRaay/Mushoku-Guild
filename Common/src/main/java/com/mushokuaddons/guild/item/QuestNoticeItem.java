package com.mushokuaddons.guild.item;

import com.mushokuaddons.guild.quest.GuildQuest;
import com.mushokuaddons.guild.quest.QuestPool;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;

import java.util.List;

public class QuestNoticeItem extends Item {
    public static final String TAG_QUEST_ID = "quest_id";

    public QuestNoticeItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack createForQuest(GuildQuest quest) {
        ItemStack stack = new ItemStack(com.mushokuaddons.guild.init.ModItems.QUEST_NOTICE.get());
        CompoundTag tag = new CompoundTag();
        tag.putString(TAG_QUEST_ID, quest.id());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    public static String getQuestId(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null) {
            CompoundTag tag = data.copyTag();
            if (tag.contains(TAG_QUEST_ID)) {
                return tag.getString(TAG_QUEST_ID);
            }
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag tooltipFlag) {
        String questId = getQuestId(stack);
        if (questId != null) {
            GuildQuest quest = QuestPool.getById(questId);
            if (quest != null) {
                tooltip.add(quest.getFormattedTitle());
                tooltip.add(Component.translatable("item.mushokuguild.quest_notice.client").append(quest.getClientComponent()));
                tooltip.add(Component.translatable("gui.mushokuguild.board.objective").append(quest.getFormattedObjectiveComponent().copy().withStyle(ChatFormatting.YELLOW)));
                tooltip.add(Component.translatable("item.mushokuguild.quest_notice.reward", quest.rewardEmeralds()).withStyle(ChatFormatting.GREEN));
                tooltip.add(Component.translatable("item.mushokuguild.quest_notice.penalty", quest.penaltyEmeralds()).withStyle(ChatFormatting.RED));
                if (quest.isTimed()) {
                    tooltip.add(Component.translatable("item.mushokuguild.quest_notice.time", (quest.timeLimitSeconds() / 60)).withStyle(ChatFormatting.GOLD));
                }
                tooltip.add(Component.literal("§8-----------------------------"));
                tooltip.add(Component.translatable("item.mushokuguild.quest_notice.hint").withStyle(ChatFormatting.ITALIC, ChatFormatting.YELLOW));
                return;
            }
        }
        tooltip.add(Component.translatable("item.mushokuguild.quest_notice").withStyle(ChatFormatting.GRAY));
    }
}
