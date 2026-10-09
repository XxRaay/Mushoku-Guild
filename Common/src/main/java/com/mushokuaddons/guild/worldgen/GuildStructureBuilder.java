package com.mushokuaddons.guild.worldgen;

import com.mushokuaddons.guild.MushokuGuildCommon;
import com.mushokuaddons.guild.init.ModBlocks;
import com.mushokuaddons.guild.init.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.FrontAndTop;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import com.mushokuaddons.guild.block.QuestBoardBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jetbrains.annotations.Nullable;

public class GuildStructureBuilder {
    public static final ResourceLocation GUILD_HALL_ID = ResourceLocation.fromNamespaceAndPath("mushokuguild", "village/houses/guild_hall");
    public static final ResourceLocation GUILD_HALL_SHORT_ID = ResourceLocation.fromNamespaceAndPath("mushokuguild", "guild_hall");

    public static final ResourceLocation GUILD_HALL_PLAINS = ResourceLocation.fromNamespaceAndPath("mushokuguild", "village/plains/houses/guild_hall");
    public static final ResourceLocation GUILD_HALL_TAIGA = ResourceLocation.fromNamespaceAndPath("mushokuguild", "village/taiga/houses/guild_hall");
    public static final ResourceLocation GUILD_HALL_SAVANNA = ResourceLocation.fromNamespaceAndPath("mushokuguild", "village/savanna/houses/guild_hall");
    public static final ResourceLocation GUILD_HALL_DESERT = ResourceLocation.fromNamespaceAndPath("mushokuguild", "village/desert/houses/guild_hall");
    public static final ResourceLocation GUILD_HALL_SNOWY = ResourceLocation.fromNamespaceAndPath("mushokuguild", "village/snowy/houses/guild_hall");

    public static void ensureTemplateRegistered(StructureTemplateManager manager) {
        try {
            Optional<StructureTemplate> custom = manager.get(GUILD_HALL_ID);
            if (custom.isEmpty()) custom = manager.get(GUILD_HALL_SHORT_ID);
            if (custom.isEmpty()) custom = manager.get(GUILD_HALL_PLAINS);

            StructureTemplate fallbackTemplate;
            if (custom.isPresent()) {
                fallbackTemplate = custom.get();
                MushokuGuildCommon.LOGGER.info("Using custom guild hall structure template from resources/data!");
            } else {
                fallbackTemplate = createGuildHallTemplate();
                MushokuGuildCommon.LOGGER.info("Registered dynamic procedural fallback guild_hall structure template.");
            }

            List<ResourceLocation> allIds = List.of(
                    GUILD_HALL_ID, GUILD_HALL_SHORT_ID,
                    GUILD_HALL_PLAINS, GUILD_HALL_TAIGA, GUILD_HALL_SAVANNA, GUILD_HALL_DESERT, GUILD_HALL_SNOWY
            );

            // Inject into structureRepository cache of StructureTemplateManager
            for (Field f : StructureTemplateManager.class.getDeclaredFields()) {
                if (Map.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    @SuppressWarnings("unchecked")
                    Map<ResourceLocation, Optional<StructureTemplate>> map = (Map<ResourceLocation, Optional<StructureTemplate>>) f.get(manager);
                    for (ResourceLocation id : allIds) {
                        Optional<StructureTemplate> loaded = manager.get(id);
                        map.put(id, loaded.isPresent() ? loaded : Optional.of(fallbackTemplate));
                    }
                    break;
                }
            }
        } catch (Exception e) {
            MushokuGuildCommon.LOGGER.error("Failed to register dynamic guild_hall structure template", e);
        }
    }

    public static StructureTemplate createGuildHallTemplate() {
        StructureTemplate template = new StructureTemplate();
        int width = 9;
        int height = 5;
        int length = 9;

        List<StructureTemplate.StructureBlockInfo> blocks = new ArrayList<>();

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState sprucePlanks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState oakLog = Blocks.OAK_LOG.defaultBlockState();
        BlockState strippedOak = Blocks.STRIPPED_OAK_WOOD.defaultBlockState();
        BlockState glass = Blocks.GLASS_PANE.defaultBlockState();
        BlockState oakFence = Blocks.OAK_FENCE.defaultBlockState();
        BlockState oakSlab = Blocks.OAK_SLAB.defaultBlockState();
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        BlockState boardLower = ModBlocks.QUEST_BOARD.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH).setValue(QuestBoardBlock.HALF, DoubleBlockHalf.LOWER);
        BlockState boardUpper = ModBlocks.QUEST_BOARD.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH).setValue(QuestBoardBlock.HALF, DoubleBlockHalf.UPPER);

        // Fill 9x5x9 structure
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < length; z++) {
                // Floor (y = 0)
                if (x == 0 || x == width - 1 || z == 0 || z == length - 1) {
                    blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, 0, z), cobble, null));
                } else {
                    blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, 0, z), sprucePlanks, null));
                }

                // Ceiling (y = 4)
                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, 4, z), sprucePlanks, null));

                // Walls (y = 1..3)
                for (int y = 1; y < 4; y++) {
                    boolean isCorner = (x == 0 || x == width - 1) && (z == 0 || z == length - 1);
                    boolean isEdge = (x == 0 || x == width - 1 || z == 0 || z == length - 1);

                    if (isCorner) {
                        blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), oakLog, null));
                    } else if (isEdge) {
                        // Entrance door at (4, 1..2, 0)
                        if (z == 0 && x == 4 && (y == 1 || y == 2)) {
                            if (y == 1) {
                                BlockState jigsawState = Blocks.JIGSAW.defaultBlockState()
                                        .setValue(JigsawBlock.ORIENTATION, FrontAndTop.NORTH_UP);
                                CompoundTag jigsawTag = new CompoundTag();
                                jigsawTag.putString("id", "minecraft:jigsaw");
                                jigsawTag.putString("name", "minecraft:building_entrance");
                                jigsawTag.putString("target", "minecraft:building_entrance");
                                jigsawTag.putString("pool", "minecraft:village/plains/streets");
                                jigsawTag.putString("final_state", "minecraft:structure_void");
                                jigsawTag.putString("joint", "aligned");
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), jigsawState, jigsawTag));
                            } else {
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), air, null));
                            }
                        } else if (y == 1) {
                            blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), cobble, null));
                        } else if (y == 2 && (x == 2 || x == 6 || z == 2 || z == 6)) {
                            blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), glass, null));
                        } else {
                            blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), strippedOak, null));
                        }
                    } else {
                        // Interior
                        if (y == 1) {
                            // Reception Desk at z = 5, x = 3..5
                            if (z == 5 && (x >= 3 && x <= 5)) {
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), oakSlab, null));
                            }
                            // Tables and Chairs
                            else if ((x == 2 || x == 6) && (z == 2)) {
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), oakFence, null));
                            } else if (x == 6 && z == 5) {
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), boardLower, null));
                            } else {
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), air, null));
                            }
                        } else if (y == 2) {
                            // Quest Board upper half mounted at (6, 2, 5) facing South
                            if (x == 6 && z == 5) {
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), boardUpper, null));
                            } else {
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), air, null));
                            }
                        } else if (y == 3) {
                            // Hanging Lanterns
                            if ((x == 3 && z == 3) || (x == 5 && z == 6)) {
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), lantern, null));
                            } else {
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), air, null));
                            }
                        }
                    }
                }
            }
        }

        // Entities: Guild Receptionist NPC at (4.5, 1.0, 6.5)
        List<StructureTemplate.StructureEntityInfo> entities = new ArrayList<>();
        CompoundTag receptionistTag = new CompoundTag();
        receptionistTag.putString("id", "mushokuguild:guild_receptionist");
        receptionistTag.putString("CustomName", "{\"translate\":\"entity.mushokuguild.guild_receptionist\"}");
        receptionistTag.putBoolean("PersistenceRequired", true);

        ListTag posList = new ListTag();
        posList.add(DoubleTag.valueOf(4.5));
        posList.add(DoubleTag.valueOf(1.0));
        posList.add(DoubleTag.valueOf(6.5));
        receptionistTag.put("Pos", posList);

        Vec3 pos = new Vec3(4.5, 1.0, 6.5);
        BlockPos blockPos = new BlockPos(4, 1, 6);
        entities.add(new StructureTemplate.StructureEntityInfo(pos, blockPos, receptionistTag));

        // Save into template via save/load NBT
        CompoundTag templateTag = new CompoundTag();
        templateTag.putInt("DataVersion", 3953);

        ListTag sizeTag = new ListTag();
        sizeTag.add(net.minecraft.nbt.IntTag.valueOf(width));
        sizeTag.add(net.minecraft.nbt.IntTag.valueOf(height));
        sizeTag.add(net.minecraft.nbt.IntTag.valueOf(length));
        templateTag.put("size", sizeTag);

        // Palette
        List<BlockState> paletteList = new ArrayList<>();
        ListTag paletteTag = new ListTag();
        for (StructureTemplate.StructureBlockInfo info : blocks) {
            if (!paletteList.contains(info.state())) {
                paletteList.add(info.state());
                CompoundTag stateTag = net.minecraft.nbt.NbtUtils.writeBlockState(info.state());
                paletteTag.add(stateTag);
            }
        }
        templateTag.put("palette", paletteTag);

        // Blocks
        ListTag blocksTag = new ListTag();
        for (StructureTemplate.StructureBlockInfo info : blocks) {
            CompoundTag bTag = new CompoundTag();
            ListTag pList = new ListTag();
            pList.add(net.minecraft.nbt.IntTag.valueOf(info.pos().getX()));
            pList.add(net.minecraft.nbt.IntTag.valueOf(info.pos().getY()));
            pList.add(net.minecraft.nbt.IntTag.valueOf(info.pos().getZ()));
            bTag.put("pos", pList);
            bTag.putInt("state", paletteList.indexOf(info.state()));
            if (info.nbt() != null) {
                bTag.put("nbt", info.nbt());
            }
            blocksTag.add(bTag);
        }
        templateTag.put("blocks", blocksTag);

        // Entities
        ListTag entitiesTag = new ListTag();
        for (StructureTemplate.StructureEntityInfo entityInfo : entities) {
            CompoundTag eTag = new CompoundTag();
            ListTag posListTag = new ListTag();
            posListTag.add(DoubleTag.valueOf(entityInfo.pos.x));
            posListTag.add(DoubleTag.valueOf(entityInfo.pos.y));
            posListTag.add(DoubleTag.valueOf(entityInfo.pos.z));
            eTag.put("pos", posListTag);

            ListTag blockPosTag = new ListTag();
            blockPosTag.add(net.minecraft.nbt.IntTag.valueOf(entityInfo.blockPos.getX()));
            blockPosTag.add(net.minecraft.nbt.IntTag.valueOf(entityInfo.blockPos.getY()));
            blockPosTag.add(net.minecraft.nbt.IntTag.valueOf(entityInfo.blockPos.getZ()));
            eTag.put("blockPos", blockPosTag);

            eTag.put("nbt", entityInfo.nbt);
            entitiesTag.add(eTag);
        }
        templateTag.put("entities", entitiesTag);

        template.load(net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(), templateTag);
        return template;
    }

    public static void placeInWorld(net.minecraft.server.level.ServerLevel level, BlockPos origin) {
        placeInWorld(level, origin, null);
    }

    public static void placeInWorld(net.minecraft.server.level.ServerLevel level, BlockPos origin, @Nullable String biomeOverride) {
        StructureTemplateManager manager = level.getStructureManager();

        ResourceLocation preferredId = null;
        if (biomeOverride != null) {
            String b = biomeOverride.toLowerCase().trim();
            if (b.contains("taiga")) {
                preferredId = GUILD_HALL_TAIGA;
            } else if (b.contains("savanna")) {
                preferredId = GUILD_HALL_SAVANNA;
            } else if (b.contains("desert") || b.contains("badlands")) {
                preferredId = GUILD_HALL_DESERT;
            } else if (b.contains("snow")) {
                preferredId = GUILD_HALL_SNOWY;
            } else if (b.contains("plains")) {
                preferredId = GUILD_HALL_PLAINS;
            }
        }

        if (preferredId == null) {
            net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome = level.getBiome(origin);
            if (biome.is(net.minecraft.tags.BiomeTags.IS_TAIGA)) {
                preferredId = GUILD_HALL_TAIGA;
            } else if (biome.is(net.minecraft.tags.BiomeTags.IS_SAVANNA)) {
                preferredId = GUILD_HALL_SAVANNA;
            } else if (biome.is(net.minecraft.tags.BiomeTags.HAS_VILLAGE_DESERT) || biome.is(net.minecraft.tags.BiomeTags.IS_BADLANDS)) {
                preferredId = GUILD_HALL_DESERT;
            } else if (biome.is(net.minecraft.tags.BiomeTags.HAS_VILLAGE_SNOWY)) {
                preferredId = GUILD_HALL_SNOWY;
            } else {
                preferredId = GUILD_HALL_PLAINS;
            }
        }

        Optional<StructureTemplate> custom = manager.get(preferredId);
        if (custom.isEmpty()) {
            custom = manager.get(GUILD_HALL_ID);
        }
        if (custom.isEmpty()) {
            custom = manager.get(GUILD_HALL_SHORT_ID);
        }

        if (custom.isPresent()) {
            StructureTemplate template = custom.get();
            net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings settings =
                    new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
            template.placeInWorld(level, origin, origin, settings, level.getRandom(), 2);

            GuildStructureTracker.recordGuild(origin);

            Vec3i size = template.getSize();
            for (int x = 0; x < size.getX(); x++) {
                for (int y = 0; y < size.getY(); y++) {
                    for (int z = 0; z < size.getZ(); z++) {
                        BlockPos p = origin.offset(x, y, z);
                        BlockState s = level.getBlockState(p);
                        if (s.is(Blocks.JIGSAW)) {
                            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                        } else if (s.is(ModBlocks.QUEST_BOARD.get())) {
                            if (level.getBlockEntity(p) instanceof com.mushokuaddons.guild.block.QuestBoardBlockEntity qbe) {
                                qbe.refreshQuests();
                            }
                        }
                    }
                }
            }
            return;
        }

        int width = 9;
        int height = 5;
        int length = 9;

        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState sprucePlanks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState oakLog = Blocks.OAK_LOG.defaultBlockState();
        BlockState strippedOak = Blocks.STRIPPED_OAK_WOOD.defaultBlockState();
        BlockState glass = Blocks.GLASS_PANE.defaultBlockState();
        BlockState oakFence = Blocks.OAK_FENCE.defaultBlockState();
        BlockState oakSlab = Blocks.OAK_SLAB.defaultBlockState();
        BlockState lantern = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
        BlockState boardLower = ModBlocks.QUEST_BOARD.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH).setValue(QuestBoardBlock.HALF, DoubleBlockHalf.LOWER);
        BlockState boardUpper = ModBlocks.QUEST_BOARD.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH).setValue(QuestBoardBlock.HALF, DoubleBlockHalf.UPPER);

        for (int x = 0; x < width; x++) {
            for (int z = 0; z < length; z++) {
                BlockPos floorPos = origin.offset(x, 0, z);
                if (x == 0 || x == width - 1 || z == 0 || z == length - 1) {
                    level.setBlock(floorPos, cobble, 3);
                } else {
                    level.setBlock(floorPos, sprucePlanks, 3);
                }

                BlockPos roofPos = origin.offset(x, 4, z);
                level.setBlock(roofPos, sprucePlanks, 3);

                for (int y = 1; y < 4; y++) {
                    BlockPos p = origin.offset(x, y, z);
                    boolean isCorner = (x == 0 || x == width - 1) && (z == 0 || z == length - 1);
                    boolean isEdge = (x == 0 || x == width - 1 || z == 0 || z == length - 1);

                    if (isCorner) {
                        level.setBlock(p, oakLog, 3);
                    } else if (isEdge) {
                        if (z == 0 && x == 4 && (y == 1 || y == 2)) {
                            level.setBlock(p, air, 3);
                        } else if (y == 1) {
                            level.setBlock(p, cobble, 3);
                        } else if (y == 2 && (x == 2 || x == 6 || z == 2 || z == 6)) {
                            level.setBlock(p, glass, 3);
                        } else {
                            level.setBlock(p, strippedOak, 3);
                        }
                    } else {
                        if (y == 1) {
                            if (z == 5 && (x >= 3 && x <= 5)) {
                                level.setBlock(p, oakSlab, 3);
                            } else if ((x == 2 || x == 6) && (z == 2)) {
                                level.setBlock(p, oakFence, 3);
                            } else if (x == 6 && z == 5) {
                                level.setBlock(p, boardLower, 3);
                                if (level.getBlockEntity(p) instanceof com.mushokuaddons.guild.block.QuestBoardBlockEntity qbe) {
                                    qbe.refreshQuests();
                                }
                            } else {
                                level.setBlock(p, air, 3);
                            }
                        } else if (y == 2) {
                            if (x == 6 && z == 5) {
                                level.setBlock(p, boardUpper, 3);
                            } else {
                                level.setBlock(p, air, 3);
                            }
                        } else if (y == 3) {
                            if ((x == 3 && z == 3) || (x == 5 && z == 6)) {
                                level.setBlock(p, lantern, 3);
                            } else {
                                level.setBlock(p, air, 3);
                            }
                        }
                    }
                }
            }
        }

        // Spawn Guild Receptionist Entity Mira
        com.mushokuaddons.guild.entity.GuildReceptionistEntity receptionist =
                new com.mushokuaddons.guild.entity.GuildReceptionistEntity(ModEntities.GUILD_RECEPTIONIST.get(), level);
        receptionist.setPos(origin.getX() + 4.5, origin.getY() + 1.0, origin.getZ() + 6.5);
        receptionist.setYRot(180.0f);
        receptionist.setPersistenceRequired();
        level.addFreshEntity(receptionist);
    }
}
