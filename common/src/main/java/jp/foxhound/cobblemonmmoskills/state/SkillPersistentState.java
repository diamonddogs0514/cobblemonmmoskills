package jp.foxhound.cobblemonmmoskills.state;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map.Entry;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import jp.foxhound.cobblemonmmoskills.Cobblemonmmoskills;
import jp.foxhound.cobblemonmmoskills.skill.PlayerSkillProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

public final class SkillPersistentState extends SavedData {
    private static final String STATE_KEY = Cobblemonmmoskills.MOD_ID + "_skills";
    private final Map<UUID, PlayerSkillProfile> profiles = new HashMap<>();
    private final Set<String> playerPlacedBlocks = new HashSet<>();

    public static final Factory<SkillPersistentState> TYPE = new Factory<>(
        SkillPersistentState::new,
        SkillPersistentState::fromNbt,
        null
    );

    public PlayerSkillProfile getOrCreate(UUID playerId) {
        return profiles.computeIfAbsent(playerId, ignored -> new PlayerSkillProfile());
    }

    public void put(UUID playerId, PlayerSkillProfile profile) {
        profiles.put(playerId, profile);
        setDirty();
    }

    public Set<Entry<UUID, PlayerSkillProfile>> entries() {
        return Set.copyOf(profiles.entrySet());
    }

    public boolean reset(UUID playerId) {
        PlayerSkillProfile removed = profiles.remove(playerId);
        if (removed != null) {
            keepSettings(playerId, removed);
            setDirty();
        }
        return removed != null;
    }

    /** A reset is about skill data; personal settings stay. */
    private void keepSettings(UUID playerId, PlayerSkillProfile old) {
        if (!old.showsLevelUpTitle()) {
            getOrCreate(playerId).setLevelUpTitle(false);
        }
    }

    public int resetAll() {
        int count = profiles.size();
        if (count > 0) {
            Map<UUID, PlayerSkillProfile> old = Map.copyOf(profiles);
            profiles.clear();
            old.forEach(this::keepSettings);
            setDirty();
        }
        return count;
    }

    public void markPlayerPlaced(ServerLevel level, BlockPos pos) {
        if (playerPlacedBlocks.add(blockKey(level, pos))) {
            setDirty();
        }
    }

    public boolean consumePlayerPlaced(ServerLevel level, BlockPos pos) {
        boolean removed = playerPlacedBlocks.remove(blockKey(level, pos));
        if (removed) {
            setDirty();
        }
        return removed;
    }

    /** Moves markers of pushed/pulled blocks one step in the push direction. */
    public void movePlayerPlaced(ServerLevel level, List<BlockPos> movedFrom, Direction direction) {
        List<BlockPos> marked = new ArrayList<>();
        for (BlockPos pos : movedFrom) {
            if (playerPlacedBlocks.remove(blockKey(level, pos))) {
                marked.add(pos);
            }
        }
        for (BlockPos pos : marked) {
            playerPlacedBlocks.add(blockKey(level, pos.relative(direction)));
        }
        if (!marked.isEmpty()) {
            setDirty();
        }
    }

    public boolean isPlayerPlaced(ServerLevel level, BlockPos pos) {
        return playerPlacedBlocks.contains(blockKey(level, pos));
    }

    public Set<String> playerPlacedBlockKeys() {
        return Set.copyOf(playerPlacedBlocks);
    }

    public void removePlayerPlaced(Set<String> blockKeys) {
        if (playerPlacedBlocks.removeAll(blockKeys)) {
            setDirty();
        }
    }

    public static SkillPersistentState get(MinecraftServer server) {
        DimensionDataStorage dataStorage = server.overworld().getDataStorage();
        return dataStorage.computeIfAbsent(TYPE, STATE_KEY);
    }

    @Override
    public CompoundTag save(CompoundTag nbt, HolderLookup.Provider registries) {
        ListTag players = new ListTag();

        for (Map.Entry<UUID, PlayerSkillProfile> entry : profiles.entrySet()) {
            CompoundTag playerNbt = new CompoundTag();
            playerNbt.putUUID("uuid", entry.getKey());
            playerNbt.put("profile", entry.getValue().toNbt());
            players.add(playerNbt);
        }

        nbt.put("players", players);

        ListTag placedBlocks = new ListTag();
        for (String blockKey : playerPlacedBlocks) {
            CompoundTag blockNbt = new CompoundTag();
            blockNbt.putString("key", blockKey);
            placedBlocks.add(blockNbt);
        }

        nbt.put("playerPlacedBlocks", placedBlocks);
        return nbt;
    }

    private static SkillPersistentState fromNbt(CompoundTag nbt, HolderLookup.Provider registries) {
        SkillPersistentState state = new SkillPersistentState();
        ListTag players = nbt.getList("players", Tag.TAG_COMPOUND);

        for (int i = 0; i < players.size(); i++) {
            CompoundTag playerNbt = players.getCompound(i);
            state.profiles.put(
                playerNbt.getUUID("uuid"),
                PlayerSkillProfile.fromNbt(playerNbt.getCompound("profile"))
            );
        }

        ListTag placedBlocks = nbt.getList("playerPlacedBlocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < placedBlocks.size(); i++) {
            state.playerPlacedBlocks.add(placedBlocks.getCompound(i).getString("key"));
        }

        return state;
    }

    private static String blockKey(ServerLevel level, BlockPos pos) {
        return level.dimension().location() + ":" + pos.asLong();
    }
}
