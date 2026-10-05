package com.mushokuaddons.guild.adventurer;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public enum AdventurerRank {
    F("F", "Новичок", "Novice", ChatFormatting.GRAY, 0xFFAAAAAA, 3),
    E("E", "Начинающий", "Beginner", ChatFormatting.DARK_GREEN, 0xFF4E9A06, 5),
    D("D", "Обычный", "Standard", ChatFormatting.BLUE, 0xFF3465A4, 7),
    C("C", "Опытный", "Experienced", ChatFormatting.DARK_PURPLE, 0xFF75507B, 10),
    B("B", "Ветеран", "Veteran", ChatFormatting.GOLD, 0xFFEDD400, 15),
    A("A", "Элита", "Elite", ChatFormatting.AQUA, 0xFF06E8E8, 20),
    S("S", "Легенда", "Legend", ChatFormatting.RED, 0xFFCC0000, 30),
    SS("SS", "Мифический", "Mythic", ChatFormatting.LIGHT_PURPLE, 0xFFFF00FF, 50);

    private final String letter;
    private final String titleRu;
    private final String titleEn;
    private final ChatFormatting formatting;
    private final int colorHex;
    private final int requiredQuestsForPromotion;

    AdventurerRank(String letter, String titleRu, String titleEn, ChatFormatting formatting, int colorHex, int requiredQuestsForPromotion) {
        this.letter = letter;
        this.titleRu = titleRu;
        this.titleEn = titleEn;
        this.formatting = formatting;
        this.colorHex = colorHex;
        this.requiredQuestsForPromotion = requiredQuestsForPromotion;
    }

    public String getLetter() {
        return letter;
    }

    public String getTitleRu() {
        return titleRu;
    }

    public String getTitleEn() {
        return titleEn;
    }

    public ChatFormatting getFormatting() {
        return formatting;
    }

    public int getColorHex() {
        return colorHex;
    }

    public int getRequiredQuestsForPromotion() {
        return requiredQuestsForPromotion;
    }

    public Component getFormattedComponent() {
        return Component.literal("[" + letter + "] ").append(Component.translatable("rank.mushokuguild." + letter.toLowerCase())).withStyle(formatting);
    }

    /**
     * Rule: Adventurer or party can only take quests of:
     * - their rank
     * - 1 rank lower
     * - 1 rank higher
     */
    public boolean canAccept(AdventurerRank questRank) {
        int diff = questRank.ordinal() - this.ordinal();
        return diff >= -1 && diff <= 1;
    }

    public AdventurerRank getNext() {
        int next = this.ordinal() + 1;
        if (next < values().length) {
            return values()[next];
        }
        return null;
    }

    public static AdventurerRank fromString(String name, AdventurerRank fallback) {
        for (AdventurerRank r : values()) {
            if (r.name().equalsIgnoreCase(name) || r.letter.equalsIgnoreCase(name)) {
                return r;
            }
        }
        return fallback;
    }
}
