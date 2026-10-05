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
                "Сбор лечебных трав", "Местный лекарь",
                "Для приготовления мазей от ушибов лекарю требуются свежие лечебные ягоды или травы из окрестного леса.",
                QuestObjectiveType.GATHER_ITEM, "minecraft:sweet_berries", 10,
                5, 2, 600
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_f_wood", AdventurerRank.F,
                "Заготовка хвороста для таверны", "Трактирщик",
                "Таверне 'Пьяный гоблин' срочно нужны дрова для камина и кухни. Нарубите дубовых брёвен.",
                QuestObjectiveType.GATHER_ITEM, "minecraft:oak_log", 16,
                6, 2, 0
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_f_pest", AdventurerRank.F,
                "Отлов амбарных вредителей", "Староста амбара",
                "В подвалах зернохранилища расплодились мерзкие чешуйницы. Очистите склад.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:silverfish", 6,
                7, 3, 480
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_f_bread", AdventurerRank.F,
                "Доставка провизии каравану", "Купеческая гильдия",
                "Караван снабжения готовится к отправке. Необходима партия свежего хлеба.",
                QuestObjectiveType.GATHER_ITEM, "minecraft:bread", 12,
                8, 3, 0
        ));

        // ===================== RANK E - D: СЛАБАЯ ФАУНА И СБОР СЫРЬЯ =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_e_wolves", AdventurerRank.E,
                "Отстрел бродячих волков", "Пастух деревни",
                "Стая голодных волков подобралась слишком близко к овечьим загонам. Сократите популяцию хищников.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:wolf", 5,
                12, 5, 900
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_e_spiders", AdventurerRank.E,
                "Зачистка паучьих нор на опушке", "Лесник",
                "Лесные пауки оплели тропы к мельнице липкой паутиной. Истребите тварей.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:spider", 8,
                14, 6, 720
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_e_leather", AdventurerRank.E,
                "Поставка сыромятной кожи", "Гильдейский кожевник",
                "Для изготовления ремней и ножен кожевнику требуется партия дублёной кожи.",
                QuestObjectiveType.GATHER_ITEM, "minecraft:leather", 10,
                15, 5, 0
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_d_zombies", AdventurerRank.D,
                "Ночной дозор: истребление нежити", "Начальник стражи",
                "С наступлением сумерек окрестности деревни наводняют бродячие мертвецы. Уничтожьте угрозу.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:zombie", 12,
                20, 8, 1200
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_d_skeletons", AdventurerRank.D,
                "Устранение скелетов-лучников", "Дозорная башня",
                "Костяные стрелки обстреливают фермеров из зарослей. Истребите костяных лучников.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:skeleton", 10,
                22, 9, 1000
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_d_iron", AdventurerRank.D,
                "Добыча необработанного железа", "Кузнец гильдии",
                "Кузнице требуется железная руда для ковки снаряжения начинающим авантюристам.",
                QuestObjectiveType.GATHER_ITEM, "minecraft:raw_iron", 20,
                25, 10, 0
        ));

        // ===================== RANK C - B: ОПЫТНЫЕ ВЕТЕРАНЫ, ОХОТА НА СРЕДНИХ МОНСТРОВ =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_c_cave_spiders", AdventurerRank.C,
                "Зачистка заброшенного штрека", "Горняцкая артель",
                "Ядовитые пещерные пауки захватили нижний горизонт шахты. Очистите штольни.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:cave_spider", 12,
                35, 15, 1200
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_c_creepers", AdventurerRank.C,
                "Устранение ползучих взрывников", "Гильдия инженеров",
                "Криперы подрывают каменные мосты и укрепления дорог. Ликвидируйте пороховых тварей.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:creeper", 10,
                40, 18, 900
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_c_sabertooth", AdventurerRank.C,
                "Охота на саблезубых волков", "Охотничья гильдия",
                "Свирепые саблезубые волки спустились с предгорий. Опытным ветеранам поручается устранить стаю.",
                QuestObjectiveType.KILL_ENTITY, "mushokucraft:sabertooth_wolf", 6,
                45, 20, 1500
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_b_endermen", AdventurerRank.B,
                "Охота на странников бездны", "Коллегия архимагов",
                "Странники Края искажают пространственные потоки. Добудьте жемчуг и устраните сущностей.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:enderman", 6,
                55, 25, 1200
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_b_witches", AdventurerRank.B,
                "Ликвидация шабаша болотных ведьм", "Совет старейшин",
                "Ведьмы с черных болот отравляют грунтовые колодцы ядовитыми варевами. Найдите и уничтожьте ведьм.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:witch", 5,
                60, 30, 1500
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_b_pillagers", AdventurerRank.B,
                "Разгром передового отряда разбойников", "Капитан каравана",
                "Разбойники с арбалетами устроили засаду на тракте. Перебейте передовой патруль разбойников.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:pillager", 10,
                65, 30, 1800
        ));

        // ===================== RANK A: ЭЛИТА, ОПАСНЫЕ ТВАРИ, ГЛУБОКИЕ РЕЙДЫ =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_a_blazes", AdventurerRank.A,
                "Глубокий рейд в Адскую Цитадель: Ифриты", "Орден Святого Огня",
                "Экспедиция в преисподнюю требует нейтрализации пламенных элементалей в чертогах адской крепости.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:blaze", 16,
                90, 45, 1800
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_a_wither_skeletons", AdventurerRank.A,
                "Пепельные стражи Багровой бездны", "Королевская канцелярия",
                "Элитному отряду поручается устранение элитной гвардии иссушающих рыцарей древней цитадели.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:wither_skeleton", 12,
                110, 50, 1800
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_a_ravager", AdventurerRank.A,
                "Устранение Осадного Зверя (Разорителя)", "Оборона гарнизона",
                "Громадный боевой зверь разбойников крушит внешние палисады. Ликвидируйте чудовище.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:ravager", 2,
                130, 60, 1500
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_a_guardian", AdventurerRank.A,
                "Исследование Затонувшего Храма: Древний Страж", "Экспедиционный корпус",
                "Глубоководный монумент охраняется циклопическим Древним Стражем. Устраните левиафана глубин.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:elder_guardian", 1,
                150, 75, 2400
        ));

        // ===================== RANK S & SS: ЛЕГЕНДЫ, ЛАБИРИНТЫ, НАЦИОНАЛЬНЫЕ БЕДСТВИЯ =====================
        ALL_QUESTS.add(new GuildQuest(
                "quest_s_wither", AdventurerRank.S,
                "Устранение Бедствия: Трехглавый Владыка Праха", "Верховный Совет Королевства",
                "Легендарный контракт ранга S. Призванный темный колосс обращает в прах целые провинции. Уничтожьте Иссушителя!",
                QuestObjectiveType.KILL_ENTITY, "minecraft:wither", 1,
                300, 150, 3600
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_s_warden", AdventurerRank.S,
                "Зачистка Лабиринта Глубин: Хранитель Древнего Города", "Гильдия Исследователей Бездны",
                "В недрах тектонического разлома пробудился слепой титан скалка. Сразите ужас глубин.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:warden", 1,
                350, 180, 3600
        ));
        ALL_QUESTS.add(new GuildQuest(
                "quest_ss_dragon", AdventurerRank.SS,
                "Бедствие Национального Масштаба: Владыка Края", "Императорский Двор",
                "Контракт высшего ранга SS. Освободите пространственный разлом от первородного Дракона Края. Задача эпического масштаба.",
                QuestObjectiveType.KILL_ENTITY, "minecraft:ender_dragon", 1,
                1000, 500, 7200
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
