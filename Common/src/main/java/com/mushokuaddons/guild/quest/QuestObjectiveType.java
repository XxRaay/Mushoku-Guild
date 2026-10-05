package com.mushokuaddons.guild.quest;

public enum QuestObjectiveType {
    KILL_ENTITY("Истребление", "Extermination"),
    GATHER_ITEM("Сбор ресурсов", "Gathering"),
    EXPLORE("Исследование", "Exploration");

    private final String titleRu;
    private final String titleEn;

    QuestObjectiveType(String titleRu, String titleEn) {
        this.titleRu = titleRu;
        this.titleEn = titleEn;
    }

    public String getTitleRu() {
        return titleRu;
    }

    public String getTitleEn() {
        return titleEn;
    }
}
