package com.mushokuaddons.guild.item;

import com.mushokuaddons.guild.adventurer.AdventurerRank;
import com.mushokuaddons.guild.adventurer.GuildParty;
import com.mushokuaddons.guild.adventurer.GuildPartyManager;
import com.mushokuaddons.guild.adventurer.PlayerGuildData;
import com.mushokuaddons.guild.network.OpenCardPacket;
import dev.architectury.networking.NetworkManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class AdventurerCardItem extends Item {
    public static final String TAG_BOUND_UUID = "bound_player_uuid";
    public static final String TAG_BOUND_NAME = "bound_player_name";

    public AdventurerCardItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack createForPlayer(ServerPlayer player) {
        ItemStack stack = new ItemStack(com.mushokuaddons.guild.init.ModItems.ADVENTURER_CARD.get());
        CompoundTag tag = new CompoundTag();
        tag.putUUID(TAG_BOUND_UUID, player.getUUID());
        tag.putString(TAG_BOUND_NAME, player.getGameProfile().getName());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return InteractionResultHolder.pass(stack);
        }

        CompoundTag tag = customData.copyTag();
        if (!tag.hasUUID(TAG_BOUND_UUID)) {
            return InteractionResultHolder.pass(stack);
        }

        UUID boundUuid = tag.getUUID(TAG_BOUND_UUID);
        String boundName = tag.getString(TAG_BOUND_NAME);

        // Ownership and Mana bond verification!
        if (!player.getUUID().equals(boundUuid)) {
            if (!level.isClientSide()) {
                player.sendSystemMessage(Component.translatable("item.mushokuguild.adventurer_card.denied", boundName).withStyle(ChatFormatting.RED));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0f, 0.8f);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            PlayerGuildData guildData = PlayerGuildData.get(serverPlayer);
            GuildParty party = GuildPartyManager.get(serverPlayer.serverLevel()).getPartyByPlayer(serverPlayer.getUUID());

            String partyName = party != null ? party.getName() : Component.translatable("gui.mushokuguild.card.solo").getString();
            List<String> partyMembers = new ArrayList<>();
            if (party != null) {
                for (UUID memberUuid : party.getMembers()) {
                    ServerPlayer member = serverPlayer.server.getPlayerList().getPlayer(memberUuid);
                    String name = member != null ? member.getGameProfile().getName() : memberUuid.toString().substring(0, 8);
                    AdventurerRank rank = member != null ? PlayerGuildData.get(member).getRank() : AdventurerRank.F;
                    partyMembers.add("[" + rank.getLetter() + "] " + name);
                }
            }

            AdventurerRank effectiveRank = party != null ? GuildPartyManager.get(serverPlayer.serverLevel()).getEffectiveRank(serverPlayer) : guildData.getRank();

            // Send packet to open GUI
            OpenCardPacket packet = new OpenCardPacket(
                    boundName,
                    guildData.getRank().getLetter(),
                    guildData.getRank().getTitleRu(),
                    effectiveRank.getLetter(),
                    partyName,
                    partyMembers,
                    guildData.getCompletedQuests(),
                    guildData.getFailedQuests(),
                    guildData.getCompletedForRank(AdventurerRank.F),
                    guildData.getCompletedForRank(AdventurerRank.E),
                    guildData.getCompletedForRank(AdventurerRank.D),
                    guildData.getCompletedForRank(AdventurerRank.C),
                    guildData.getCompletedForRank(AdventurerRank.B),
                    guildData.getCompletedForRank(AdventurerRank.A),
                    guildData.getCompletedForRank(AdventurerRank.S),
                    guildData.getCompletedForRank(AdventurerRank.SS),
                    guildData.getManaSignature(),
                    guildData.getPenaltyDebt()
            );

            NetworkManager.sendToPlayer(serverPlayer, packet);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.1f);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag tooltipFlag) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains(TAG_BOUND_NAME)) {
                tooltip.add(Component.translatable("item.mushokuguild.adventurer_card.owner").append("§e" + tag.getString(TAG_BOUND_NAME)));
                tooltip.add(Component.translatable("item.mushokuguild.adventurer_card.lore1").withStyle(ChatFormatting.ITALIC, ChatFormatting.DARK_RED));
                tooltip.add(Component.translatable("item.mushokuguild.adventurer_card.lore2").withStyle(ChatFormatting.GRAY));
                return;
            }
        }
        tooltip.add(Component.translatable("item.mushokuguild.adventurer_card.empty").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.mushokuguild.adventurer_card.empty_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
