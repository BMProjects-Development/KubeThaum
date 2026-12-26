package org.bmp.kubethaum.binding;

import com.leclowndu93150.thaumaturge.api.capability.KnowledgeType;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearch;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.api.capability.ResearchFlag;
import com.leclowndu93150.thaumaturge.api.capability.ResearchStatus;
import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.ResearchUnlockConditions;
import com.leclowndu93150.thaumaturge.content.research.ResearchGrants;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import com.leclowndu93150.thaumaturge.content.research.ResearchProgression;
import dev.latvian.mods.rhino.util.HideFromJS;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class ResearchAccess {
    private ResearchAccess() {}

    private static @Nullable ResourceKey<IResearchCategory> categoryKey(@Nullable ResourceLocation category) {
        return category == null ? null : ResourceKey.create(IResearchCategory.REGISTRY_KEY, category);
    }

    private static @Nullable Holder<IResearchCategory> categoryHolder(
            Player player, @Nullable ResourceLocation category) {
        return category == null
                ? null
                : player.registryAccess()
                        .lookupOrThrow(IResearchCategory.REGISTRY_KEY)
                        .getOrThrow(categoryKey(category));
    }

    public static ResearchStatus status(Player player, ResourceLocation research) {
        return PlayerResearchAccess.of(player).status(research);
    }

    public static boolean isKnown(Player player, ResourceLocation research) {
        return PlayerResearchAccess.of(player).knows(research);
    }

    public static boolean isComplete(Player player, ResourceLocation research) {
        return PlayerResearchAccess.of(player).hasCompleted(research);
    }

    public static int stage(Player player, ResourceLocation research) {
        return PlayerResearchAccess.of(player).stageOf(research);
    }

    public static boolean hasReachedStage(Player player, ResourceLocation research, int stage) {
        return PlayerResearchAccess.of(player).hasReachedStage(research, stage);
    }

    public static int stageCount(Player player, ResourceLocation research) {
        return player.registryAccess()
                .lookupOrThrow(IResearchEntry.REGISTRY_KEY)
                .get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, research))
                .map(entry -> entry.value().stages().size())
                .orElse(0);
    }

    public static List<ResourceLocation> known(Player player) {
        return List.copyOf(PlayerResearchAccess.of(player).knownEntries());
    }

    public static List<ResourceLocation> completed(Player player) {
        PlayerResearch research = PlayerResearchAccess.of(player);
        return research.knownEntries().stream().filter(research::hasCompleted).toList();
    }

    public static boolean unlock(ServerPlayer player, ResourceLocation research) {
        return ResearchManager.unlock(player, research);
    }

    public static boolean advance(ServerPlayer player, ResourceLocation research) {
        return advance(player, research, true);
    }

    public static boolean advance(ServerPlayer player, ResourceLocation research, boolean checkRequirements) {
        return ResearchManager.advanceStage(player, research, checkRequirements);
    }

    public static boolean setStage(ServerPlayer player, ResourceLocation research, int stage) {
        int count = stageCount(player, research);
        if (stage < 1 || stage >= count) {
            throw new IllegalArgumentException("Expected an intermediate stage (0 < stage < " + count + ") for " + research);
        }
        return !isComplete(player, research) && ResearchManager.setStage(player, research, stage);
    }

    public static boolean complete(ServerPlayer player, ResourceLocation research) {
        return ResearchManager.complete(player, research);
    }

    public static boolean forget(ServerPlayer player, ResourceLocation research) {
        PlayerResearch state = PlayerResearchAccess.of(player);
        boolean forgotten = state.forget(research);
        if (forgotten) {
            state.queueSync(player);
        }
        return forgotten;
    }

    public static int grant(ServerPlayer player, ResourceLocation research) {
        return ResearchProgression.grant(player, research);
    }

    public static int prepare(ServerPlayer player, ResourceLocation research) {
        return ResearchProgression.prepare(player, research);
    }

    public static int revoke(ServerPlayer player, ResourceLocation research) {
        return ResearchProgression.revoke(player, research);
    }

    public static int completeCategory(ServerPlayer player, ResourceLocation category) {
        return ResearchProgression.completeCategory(player, categoryKey(category));
    }

    public static int grantAll(ServerPlayer player) {
        return ResearchGrants.grantAll(player);
    }

    public static void reset(ServerPlayer player) {
        ResearchProgression.reset(player);
    }

    public static boolean hasFlag(Player player, ResourceLocation research, ResearchFlag flag) {
        return PlayerResearchAccess.of(player).hasFlag(research, flag);
    }

    public static boolean addFlag(ServerPlayer player, ResourceLocation research, ResearchFlag flag) {
        PlayerResearch state = PlayerResearchAccess.of(player);
        boolean changed = state.addFlag(research, flag);
        if (changed) {
            state.queueSync(player);
        }
        return changed;
    }

    public static boolean removeFlag(ServerPlayer player, ResourceLocation research, ResearchFlag flag) {
        PlayerResearch state = PlayerResearchAccess.of(player);
        boolean changed = state.removeFlag(research, flag);
        if (changed) {
            state.queueSync(player);
        }
        return changed;
    }

    public static int knowledge(Player player, KnowledgeType type, @Nullable ResourceLocation category) {
        return PlayerResearchAccess.of(player).knowledgeLevel(type, categoryKey(category));
    }

    public static int knowledgePoints(Player player, KnowledgeType type, @Nullable ResourceLocation category) {
        return PlayerResearchAccess.of(player).knowledgePoints(type, categoryKey(category));
    }

    public static boolean addKnowledge(
            ServerPlayer player, KnowledgeType type, @Nullable ResourceLocation category, int amount) {
        if (type == null) throw new IllegalArgumentException("Expected theory or observation");
        long next = (long) knowledgePoints(player, type, category) + amount;
        if (next < 0 || next > Integer.MAX_VALUE) throw new IllegalArgumentException("Knowledge points out of range: " + next);
        return ResearchManager.gainKnowledge(player, type, categoryHolder(player, category), amount);
    }

    public static boolean setKnowledgePoints(ServerPlayer player, KnowledgeType type, @Nullable ResourceLocation category, int points) {
        if (points < 0) throw new IllegalArgumentException("Knowledge points cannot be negative");
        return addKnowledge(player, type, category, points - knowledgePoints(player, type, category));
    }

    private static IResearchEntry entry(Player player, ResourceLocation id) {
        return player.registryAccess().lookupOrThrow(IResearchEntry.REGISTRY_KEY)
            .get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, id))
            .orElseThrow(() -> new IllegalArgumentException("Unknown research " + id)).value();
    }

    public static boolean canUnlock(ServerPlayer player, ResourceLocation id) {
        var state = PlayerResearchAccess.of(player);
        return !isKnown(player, id) && ResearchManager.parentsSatisfied(state, entry(player, id))
            && ResearchUnlockConditions.passes(player, state, id);
    }

    public static boolean canAdvance(ServerPlayer player, ResourceLocation id) {
        return isKnown(player, id) && !isComplete(player, id)
            && ResearchManager.stageRequirementsMet(player, PlayerResearchAccess.of(player), entry(player, id), id, stage(player, id));
    }

    // Thaumaturge has no unregister method. Install one permanent dispatcher per research ID.
    // Only the active script generation holds references to JS functions.
    private static final Set<ResourceLocation> INSTALLED = ConcurrentHashMap.newKeySet();
    private static final Map<ResourceLocation, Predicate<ServerPlayer>> RULES = new ConcurrentHashMap<>();

    @HideFromJS
    public static void clear() {
        RULES.clear();
    }

    public static void require(ResourceLocation id, Predicate<ServerPlayer> condition) {
        RULES.merge(id, condition, Predicate::and);
        if (INSTALLED.add(id)) {
            ResearchUnlockConditions.require(id, (player, state) -> {
                var rule = RULES.get(id);
                return rule == null || !(player instanceof ServerPlayer serverPlayer) || rule.test(serverPlayer);
            }, null);
        }
    }
}
