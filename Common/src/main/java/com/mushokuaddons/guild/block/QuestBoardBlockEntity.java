package com.mushokuaddons.guild.block;

import com.mushokuaddons.guild.init.ModBlockEntities;
import com.mushokuaddons.guild.quest.GuildQuest;
import com.mushokuaddons.guild.quest.QuestPool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class QuestBoardBlockEntity extends BlockEntity {
    // 3 to 10 minutes (3600 to 12000 ticks)
    public static final int MIN_REFRESH_TICKS = 3600;
    public static final int MAX_REFRESH_TICKS = 12000;

    private final List<String> availableQuestIds = new ArrayList<>();
    private int refreshTimer = 0;
    private boolean initialized = false;

    public QuestBoardBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.QUEST_BOARD.get(), pos, blockState);
    }

    public List<String> getAvailableQuestIds() {
        if (!initialized && availableQuestIds.isEmpty() && refreshTimer <= 0) {
            refreshQuests();
        }
        return availableQuestIds;
    }

    public void removeQuest(String questId) {
        availableQuestIds.remove(questId);
        setChanged();
    }

    public boolean addQuest(String questId) {
        if (!availableQuestIds.contains(questId)) {
            availableQuestIds.add(questId);
            setChanged();
            return true;
        }
        return false;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, QuestBoardBlockEntity entity) {
        if (!entity.initialized) {
            if (entity.availableQuestIds.isEmpty() && entity.refreshTimer <= 0) {
                entity.refreshQuests();
            }
            entity.initialized = true;
            return;
        }

        if (entity.refreshTimer > 0) {
            entity.refreshTimer--;
        } else {
            entity.refreshQuests();
        }
    }

    public void refreshQuests() {
        this.initialized = true;
        availableQuestIds.clear();
        long seed = (long) worldPosition.getX() * 3129871L ^ (long) worldPosition.getY() * 116129781L ^ (long) worldPosition.getZ() ^ (level != null ? level.getGameTime() / 24000L : 0L);
        List<GuildQuest> quests = QuestPool.generateBoardQuests(seed);
        for (GuildQuest q : quests) {
            availableQuestIds.add(q.id());
        }

        RandomSource rand = level != null ? level.random : RandomSource.create();
        this.refreshTimer = MIN_REFRESH_TICKS + rand.nextInt(MAX_REFRESH_TICKS - MIN_REFRESH_TICKS);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (String id : availableQuestIds) {
            list.add(StringTag.valueOf(id));
        }
        tag.put("quests", list);
        tag.putInt("refresh_timer", refreshTimer);
        tag.putBoolean("initialized", initialized);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        availableQuestIds.clear();
        if (tag.contains("quests", Tag.TAG_LIST)) {
            ListTag list = tag.getList("quests", Tag.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                availableQuestIds.add(list.getString(i));
            }
        }
        refreshTimer = tag.getInt("refresh_timer");
        initialized = tag.contains("initialized") ? tag.getBoolean("initialized") : true;
    }
}
