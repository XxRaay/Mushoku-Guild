package com.mushokuaddons.guild.client.network;

import com.mushokuaddons.guild.client.gui.AdventurerCardScreen;
import com.mushokuaddons.guild.client.gui.QuestBoardScreen;
import com.mushokuaddons.guild.client.hud.QuestTrackerHud;
import com.mushokuaddons.guild.network.OpenCardPacket;
import com.mushokuaddons.guild.network.OpenQuestBoardPacket;
import com.mushokuaddons.guild.network.SyncActiveQuestPacket;
import net.minecraft.client.Minecraft;

public class ClientGuildPayloadHandler {
    public static void handleOpenCard(OpenCardPacket packet) {
        Minecraft.getInstance().setScreen(new AdventurerCardScreen(packet));
    }

    public static void handleOpenBoard(OpenQuestBoardPacket packet) {
        Minecraft.getInstance().setScreen(new QuestBoardScreen(packet.boardPos(), packet.quests()));
    }

    public static void handleSyncActiveQuest(SyncActiveQuestPacket packet) {
        QuestTrackerHud.questId = packet.questId();
        QuestTrackerHud.title = packet.title();
        QuestTrackerHud.rankLetter = packet.rankLetter();
        QuestTrackerHud.objective = packet.objective();
        QuestTrackerHud.currentProgress = packet.currentProgress();
        QuestTrackerHud.targetCount = packet.targetCount();
        QuestTrackerHud.timeRemainingTicks = packet.timeRemainingTicks();
        QuestTrackerHud.penaltyEmeralds = packet.penaltyEmeralds();
        QuestTrackerHud.isCompleted = packet.isCompleted();
        QuestTrackerHud.isPartyQuest = packet.isPartyQuest();
    }
}
