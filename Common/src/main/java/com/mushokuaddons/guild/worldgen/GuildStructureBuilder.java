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
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class GuildStructureBuilder {
    public static final ResourceLocation GUILD_HALL_ID = ResourceLocation.fromNamespaceAndPath("mushokuguild", "village/houses/guild_hall");

    public static void ensureTemplateRegistered(StructureTemplateManager manager) {
        try {
            StructureTemplate template = createGuildHallTemplate();

            // Inject into structureRepository cache of StructureTemplateManager
            for (Field f : StructureTemplateManager.class.getDeclaredFields()) {
                if (Map.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    @SuppressWarnings("unchecked")
                    Map<ResourceLocation, Optional<StructureTemplate>> map = (Map<ResourceLocation, Optional<StructureTemplate>>) f.get(manager);
                    map.put(GUILD_HALL_ID, Optional.of(template));
                    MushokuGuildCommon.LOGGER.info("Registered dynamic guild_hall structure template successfully.");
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
        BlockState board = ModBlocks.QUEST_BOARD.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);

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
                                jigsawTag.putString("pool", "minecraft:empty");
                                jigsawTag.putString("final_state", "minecraft:air");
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
                            } else {
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), air, null));
                            }
                        } else if (y == 2) {
                            // Quest Board block mounted at (6, 2, 5) facing South
                            if (x == 6 && z == 5) {
                                blocks.add(new StructureTemplate.StructureBlockInfo(new BlockPos(x, y, z), board, null));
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
        receptionistTag.putString("CustomName", "{\"text\":\"Мира (Регистратор Гильдии)\"}");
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
        BlockState board = ModBlocks.QUEST_BOARD.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH);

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
                            } else {
                                level.setBlock(p, air, 3);
                            }
                        } else if (y == 2) {
                            if (x == 6 && z == 5) {
                                level.setBlock(p, board, 3);
                                if (level.getBlockEntity(p) instanceof com.mushokuaddons.guild.block.QuestBoardBlockEntity qbe) {
                                    qbe.refreshQuests();
                                }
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
