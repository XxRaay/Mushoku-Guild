package com.mushokuaddons.guild.quest;

import com.mushokuaddons.guild.adventurer.AdventurerRank;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class QuestPool {
    private static final List<GuildQuest> ALL_QUESTS = new ArrayList<>();

    static {
        // ===================== RANK F: НОВИЧКИ =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_f_herbs", AdventurerRank.F,
                "Сбор алхимических васильков", "Лавка травника",
                "Для базовых алхимических настоев и эликсиров травнику требуются свежие васильки с лугов.",
                QuestObjectiveType.GATHER_ITEM, "minecraft:cornflower", 8,
                6, 2, 900
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_f_wood", AdventurerRank.F,
                "Заготовка хвороста для таверны", "Трактирщик",
                "Таверне срочно нужны дрова для камина и кухни. Нарубите дубовых брёвен.",
                QuestObjectiveType.GATHER_ITEM, "minecraft:oak_log", 16,
                5, 2, 600
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_f_bread", AdventurerRank.F,
                "Доставка провизии каравану", "Купеческая гильдия",
                "Караван снабжения готовится к отправке. Необходима партия свежего хлеба.",
                QuestObjectiveType.GATHER_ITEM, "minecraft:bread", 12,
                6, 3, 600
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_f_mana_shards", AdventurerRank.F,
                "Доставка малых кристаллов маны", "Ученик мага",
                "Для тренировочных заклинаний и заправки посохов требуются малые кристаллы маны.",
                QuestObjectiveType.GATHER_ITEM, "mushokucraft:small_mana_crystal", 2,
                9, 4, 1200
        ));

        // ===================== RANK E: НАЧИНАЮЩИЕ =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_e_spiders", AdventurerRank.E,
                "Зачистка паучьих нор на опушке", "Лесник",
                "Лесные пауки оплели тропы к мельнице липкой паутиной. Истребите тварей.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:spider", 8,
                14, 6, 900
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_e_leather", AdventurerRank.E,
                "Поставка сыромятной кожи", "Гильдейский кожевник",
                "Для изготовления ремней и ножен кожевнику требуется партия дублёной кожи.",
                QuestObjectiveType.GATHER_ITEM, "minecraft:leather", 10,
                12, 5, 900
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_e_arcane_toads", AdventurerRank.E,
                "Зачистка болот: Магические жабы", "Староста прибрежной деревни",
                "Насыщенные маной болотные жабы расплодились у переправы и плюются едкой слизью. Сократите их число.",
                QuestObjectiveType.KILL_ENTITY, "mushokucraft:arcane_toad", 4,
                18, 8, 1200
        ));

        // ===================== RANK D: ОБЫЧНЫЕ =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_d_zombies", AdventurerRank.D,
                "Ночной дозор: истребление нежити", "Начальник стражи",
                "С наступлением сумерек окрестности деревни наводняют бродячие мертвецы. Уничтожьте угрозу.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:zombie", 12,
                20, 10, 900
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_d_skeletons", AdventurerRank.D,
                "Устранение скелетов-лучников", "Дозорная башня",
                "Костяные стрелки обстреливают фермеров из зарослей. Истребите костяных лучников.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:skeleton", 10,
                24, 12, 900
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_d_mage_meat", AdventurerRank.D,
                "Заказ разделочной: Мясо магических зверей", "Шеф-повар гильдии",
                "Используйте охотничий нож на тушах поверженных монстров и доставьте мясо магических зверей.",
                QuestObjectiveType.GATHER_ITEM, "mushokucraft:mage_meat", 6,
                26, 12, 0
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_d_toad_core", AdventurerRank.D,
                "Катализатор магии: Ядро магической жабы", "Магический верстак",
                "Разделайте туши магических жаб охотничьим ножом и добудьте целое магическое ядро.",
                QuestObjectiveType.GATHER_ITEM, "mushokucraft:arcane_toad_core", 1,
                30, 14, 0
        ));

        // ===================== RANK C: ОПЫТНЫЕ =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_c_sabertooth", AdventurerRank.C,
                "Охота на саблезубых волков", "Охотничья гильдия",
                "Свирепые саблезубые волки спустились с предгорий. Опытным авантюристам поручается устранить стаю.",
                QuestObjectiveType.KILL_ENTITY, "mushokucraft:sabertooth_wolf", 5,
                45, 22, 1500
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_c_sabertooth_leather", AdventurerRank.C,
                "Заказ бронника: Шкуры саблезубых волков", "Мастер-бронник",
                "Для пошива лёгкой боевой брони требуются прочные шкуры саблезубых волков.",
                QuestObjectiveType.GATHER_ITEM, "mushokucraft:sabertooth_leather", 4,
                42, 20, 0
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_c_ents", AdventurerRank.C,
                "Лесная стража: Взбесившиеся энты", "Лесное братство",
                "Древние лесные энты сбивают путников с троп и крушат лесопилки. Усмирите порождения чащи.",
                QuestObjectiveType.KILL_ENTITY, "mushokucraft:ent", 4,
                52, 25, 1500
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_c_medium_crystals", AdventurerRank.C,
                "Снабжение Университета Раноа: Средние кристаллы", "Университет магии Раноа",
                "Исследовательскому крылу требуются средние кристаллы маны для практических кругов.",
                QuestObjectiveType.GATHER_ITEM, "mushokucraft:medium_mana_crystal", 2,
                40, 18, 0
        ));

        // ===================== RANK B: ВЕТЕРАНЫ =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_b_rift_stalkers", AdventurerRank.B,
                "Разведка Лабиринта Телепортации: Ловчие разлома", "Гильдия исследователей лабиринтов",
                "Пространственные ловчие разлома атакуют разведгруппы в Лабиринте Телепортации. Зачистите сектор.",
                QuestObjectiveType.KILL_ENTITY, "mushokucraft:rift_stalker", 5,
                75, 38, 1800
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_b_seal_weavers", AdventurerRank.B,
                "Авангард Лабиринта Барьеров: Плетущие печати", "Орден магических барьеров",
                "Плетущие печати возводят смертоносные барьерные ловушки в залах лабиринта. Уничтожьте заклинателей.",
                QuestObjectiveType.KILL_ENTITY, "mushokucraft:seal_weaver", 5,
                80, 40, 1800
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_b_ent_core", AdventurerRank.B,
                "Сердцевина древней рощи: Ядро энта", "Алхимическая коллегия",
                "Для высокоранговых эликсиров и ремесла требуется редкое ядро древнего энта.",
                QuestObjectiveType.GATHER_ITEM, "mushokucraft:ent_core", 1,
                85, 40, 0
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_b_kekkai_shards", AdventurerRank.B,
                "Изучение кеккай: Осколки барьерных кристаллов", "Исследователь барьеров",
                "Добудьте осколки кристаллов кеккай из Лабиринта Барьеров для расшифровки древних свитков.",
                QuestObjectiveType.GATHER_ITEM, "mushokucraft:kekkai_crystal_shard", 6,
                72, 35, 0
        ));

        // ===================== RANK A: ЭЛИТА =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_a_warp_sentinels", AdventurerRank.A,
                "Глубины Лабиринта Телепортации: Стражи искривления", "Экспедиционный корпус",
                "Тяжелобронированные стражи искривления перекрыли проход к сердцевине Лабиринта Телепортации. Пробейте оборону.",
                QuestObjectiveType.KILL_ENTITY, "mushokucraft:warp_sentinel", 5,
                130, 65, 2400
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_a_living_aegis", AdventurerRank.A,
                "Штурм бастиона: Живые эгиды", "Совет элитных авантюристов",
                "Ожившие рунические щиты Живой эгиды крушат штурмовые отряды в Лабиринте Барьеров. Устраните стражей.",
                QuestObjectiveType.KILL_ENTITY, "mushokucraft:living_aegis", 4,
                145, 70, 2400
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_a_manatite_scales", AdventurerRank.A,
                "Кузня манатита: Чешуя гидры", "Королевский кузнец",
                "Для ковки легендарного снаряжения требуется манатитовая чешуя из недр Лабиринта Телепортации.",
                QuestObjectiveType.GATHER_ITEM, "mushokucraft:manatite_scale", 6,
                135, 65, 0
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_a_rift_core", AdventurerRank.A,
                "Реликвия разлома: Ядро ловчего разлома", "Коллегия архимагов",
                "Добудьте пространственное ядро ловчего разлома для стабилизации телепортационных кругов.",
                QuestObjectiveType.GATHER_ITEM, "mushokucraft:rift_stalker_core", 1,
                160, 80, 0
        ));

        // ===================== RANK S: ЛЕГЕНДЫ =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_s_manatite_hydra", AdventurerRank.S,
                "Владыка Лабиринта Телепортации: Манатитовая гидра", "Верховный Совет Королевства",
                "Легендарный контракт ранга S. Многоглавая Манатитовая гидра преградила путь к сокровищнице лабиринта. Сразите чудовище!",
                QuestObjectiveType.KILL_ENTITY, "mushokucraft:manatite_hydra", 1,
                320, 160, 3600
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_s_bastion_archon", AdventurerRank.S,
                "Хранитель Лабиринта Барьеров: Архонт бастиона", "Гильдия покорителей лабиринтов",
                "Легендарный контракт ранга S. Несокрушимый Архонт бастиона удерживает древнюю цитадель. Прорвите его защиту и одолейте босса!",
                QuestObjectiveType.KILL_ENTITY, "mushokucraft:bastion_archon", 1,
                350, 175, 3600
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_s_archon_core", AdventurerRank.S,
                "Королевский арканум: Ядро Архонта бастиона", "Королевская канцелярия",
                "Добудьте верховное ядро Архонта бастиона — величайший катализатор защитной магии.",
                QuestObjectiveType.GATHER_ITEM, "mushokucraft:bastion_archon_core", 1,
                380, 180, 0
        ));

        // ===================== RANK SS: МИФИЧЕСКИЕ =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_ss_red_dragon", AdventurerRank.SS,
                "Бедствие Красного Зуба: Повелитель Красных Драконов", "Императорский Двор",
                "Контракт высшего ранга SS. Свирепый Красный дракон сжёг целые караваны на горных перевалах. Свершите легендарный подвиг!",
                QuestObjectiveType.KILL_ENTITY, "mushokucraft:red_dragon", 1,
                900, 450, 3600
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_ss_red_dragon_scales", AdventurerRank.SS,
                "Императорская сокровищница: Чешуя Красного дракона", "Верховный мастер-оружейник",
                "Контракт ранга SS. Доставьте огнеупорную чешую Красного дракона для создания доспехов императорской гвардии.",
                QuestObjectiveType.GATHER_ITEM, "mushokucraft:red_dragon_scale", 4,
                800, 350, 0
        ));
    }

    public static List<GuildQuest> getAllQuests() {
        return Collections.unmodifiableList(ALL_QUESTS);
    }

    public static List<GuildQuest> getQuestsByRank(AdventurerRank rank) {
        List<GuildQuest> list = new ArrayList<>();
        for (GuildQuest q : ALL_QUESTS) {
            if (q.rank() == rank) {
                list.add(q);
            }
        }
        return list;
    }

    public static GuildQuest getById(String id) {
        for (GuildQuest q : ALL_QUESTS) {
            if (q.id().equals(id)) {
                return q;
            }
        }
        return null;
    }

    /**
     * Generates a randomized list of 4-7 available quests for a specific village quest board.
     */
    public static List<GuildQuest> generateBoardQuests(long seed) {
        Random rand = new Random(seed);
        List<GuildQuest> shuffled = new ArrayList<>(ALL_QUESTS);
        Collections.shuffle(shuffled, rand);

        List<GuildQuest> result = new ArrayList<>();
        // Always include at least 1-2 novice quests (F/E/D)
        for (GuildQuest q : shuffled) {
            if (q.rank().ordinal() <= AdventurerRank.D.ordinal()) {
                result.add(q);
                if (result.size() >= 2) break;
            }
        }

        // Add 3-4 other random quests (varying difficulty)
        for (GuildQuest q : shuffled) {
            if (!result.contains(q)) {
                // S and SS are very rare!
                if (q.rank() == AdventurerRank.S && rand.nextFloat() > 0.15f) continue;
                if (q.rank() == AdventurerRank.SS && rand.nextFloat() > 0.05f) continue;
                if (q.rank() == AdventurerRank.A && rand.nextFloat() > 0.35f) continue;

                result.add(q);
                if (result.size() >= 6) break;
            }
        }

        return result;
    }
}
