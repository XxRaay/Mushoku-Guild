package com.mushokuaddons.guild.integration;

import com.mushokuaddons.currency.api.MushokuCurrencyAPI;
import com.mushokuaddons.currency.economy.CurrencyRegion;
import com.mushokuaddons.currency.item.CoinItem;
import com.mushokuaddons.guild.adventurer.PlayerGuildData;
import dev.architectury.platform.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class GuildCurrencyBridge {

    public static boolean isCurrencyModLoaded() {
        return Platform.isModLoaded("mushokucurrency");
    }

    public static void payQuestReward(ServerPlayer player, BlockPos pos, int emeraldEquivalent) {
        if (isCurrencyModLoaded()) {
            CurrencyRegion region = MushokuCurrencyAPI.getRegionAt(player.serverLevel(), pos);
            MushokuCurrencyAPI.payGuildReward(player, pos, emeraldEquivalent);
            player.sendSystemMessage(Component.translatable("message.mushokuguild.reward_paid_currency", region.getDisplayName()));
        } else {
            PlayerGuildData.giveEmeralds(player, emeraldEquivalent);
        }
    }

    public static boolean hasReissueFunds(ServerPlayer player, BlockPos pos, int emeraldCost) {
        if (isCurrencyModLoaded()) {
            CurrencyRegion region = MushokuCurrencyAPI.getRegionAt(player.serverLevel(), pos);
            long requiredUnits = (long) emeraldCost * 100L;
            return player.getInventory().countItem(Items.EMERALD) >= emeraldCost ||
                    MushokuCurrencyAPI.getPlayerBalance(player, region) >= requiredUnits;
        }
        return player.getInventory().countItem(Items.EMERALD) >= emeraldCost;
    }

    public static boolean deductReissueFunds(ServerPlayer player, BlockPos pos, int emeraldCost) {
        if (isCurrencyModLoaded()) {
            CurrencyRegion region = MushokuCurrencyAPI.getRegionAt(player.serverLevel(), pos);
            long requiredUnits = (long) emeraldCost * 100L;
            if (MushokuCurrencyAPI.deductCurrency(player, region, requiredUnits)) {
                return true;
            }
        }
        return PlayerGuildData.deductEmeralds(player, emeraldCost) >= emeraldCost;
    }

    public static Component getLocalRegionDisplayName(Entity entity) {
        if (isCurrencyModLoaded()) {
            CurrencyRegion region = MushokuCurrencyAPI.getRegionAt(entity.level(), entity.blockPosition());
            return region.getDisplayName();
        }
        return Component.translatable("currency.generic.emeralds");
    }

    public static boolean exchangeEmeraldsToLocal(ServerPlayer player, BlockPos pos) {
        if (!isCurrencyModLoaded()) return false;

        int emeralds = player.getInventory().countItem(Items.EMERALD);
        if (emeralds <= 0) return false;

        PlayerGuildData.deductEmeralds(player, emeralds);
        CurrencyRegion region = MushokuCurrencyAPI.getRegionAt(player.serverLevel(), pos);
        long units = (long) emeralds * 100L;
        MushokuCurrencyAPI.giveCurrency(player, region, units);

        player.sendSystemMessage(Component.translatable("message.mushokuguild.exchange_emeralds_done", emeralds, region.getDisplayName()));
        player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
        return true;
    }

    public static boolean exchangeForeignToLocal(ServerPlayer player, BlockPos pos) {
        if (!isCurrencyModLoaded()) return false;

        CurrencyRegion localRegion = MushokuCurrencyAPI.getRegionAt(player.serverLevel(), pos);
        long foreignUnits = 0;

        // Gather all foreign coins
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof CoinItem coin && coin.getRegion() != localRegion) {
                foreignUnits += coin.getValueUnit() * stack.getCount();
                stack.setCount(0);
            }
        }

        if (foreignUnits <= 0) return false;

        // Apply 5% guild commission fee
        long fee = (long) (foreignUnits * 0.05);
        long netUnits = foreignUnits - fee;

        MushokuCurrencyAPI.giveCurrency(player, localRegion, netUnits);

        player.sendSystemMessage(Component.translatable("message.mushokuguild.exchange_foreign_done", String.format("%,d", netUnits), localRegion.getDisplayName(), fee));
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
        return true;
    }

    public static boolean splitLocalCoins(ServerPlayer player, BlockPos pos) {
        if (!isCurrencyModLoaded()) return false;

        CurrencyRegion localRegion = MushokuCurrencyAPI.getRegionAt(player.serverLevel(), pos);
        long localBalance = MushokuCurrencyAPI.getPlayerBalance(player, localRegion);
        if (localBalance <= 0) return false;

        // Take 1 largest coin from inventory and give change
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof CoinItem coin && coin.getRegion() == localRegion && coin.getValueUnit() > 10) {
                long val = coin.getValueUnit();
                stack.shrink(1);
                MushokuCurrencyAPI.giveCurrency(player, localRegion, val);
                player.sendSystemMessage(Component.translatable("message.mushokuguild.exchange_split_done"));
                player.playNotifySound(SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1.0f, 1.0f);
                return true;
            }
        }
        return false;
    }

    public static boolean fuseLocalCoins(ServerPlayer player, BlockPos pos) {
        if (!isCurrencyModLoaded()) return false;

        CurrencyRegion localRegion = MushokuCurrencyAPI.getRegionAt(player.serverLevel(), pos);
        long localBalance = MushokuCurrencyAPI.getPlayerBalance(player, localRegion);
        if (localBalance < 100) return false;

        // Consolidate balance into optimal largest denominations
        if (MushokuCurrencyAPI.deductCurrency(player, localRegion, localBalance)) {
            MushokuCurrencyAPI.giveCurrency(player, localRegion, localBalance);
            player.sendSystemMessage(Component.translatable("message.mushokuguild.exchange_fuse_done"));
            player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.2f);
            return true;
        }
        return false;
    }
}
