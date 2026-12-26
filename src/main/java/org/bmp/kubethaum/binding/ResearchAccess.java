package org.bmp.kubethaum.binding;

import com.leclowndu93150.thaumaturge.api.capability.IPlayerKnowledge;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeAccess;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeType;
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
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public final class ResearchAccess {
    private ResearchAccess() {}

    private static @Nullable ResourceKey<IResearchCategory> categoryKey(@Nullable Identifier category) {
        return category == null ? null : ResourceKey.create(IResearchCategory.REGISTRY_KEY, category);
    }

    private static @Nullable Holder<IResearchCategory> categoryHolder(Player player, @Nullable Identifier category) {
        return category == null
                ? null
                : player.registryAccess()
                        .lookupOrThrow(IResearchCategory.REGISTRY_KEY)
                        .getOrThrow(categoryKey(category));
    }

    public static ResearchStatus status(Player player, Identifier research) {
        return KnowledgeAccess.of(player).researchStatus(research);
    }

    public static boolean isKnown(Player player, Identifier research) {
        return KnowledgeAccess.of(player).isResearchKnown(research);
    }

    public static boolean isComplete(Player player, Identifier research) {
        return KnowledgeAccess.of(player).isResearchComplete(research);
    }

    public static int stage(Player player, Identifier research) {
        return KnowledgeAccess.of(player).researchStage(research);
    }

    public static boolean hasReachedStage(Player player, Identifier research, int stage) {
        return KnowledgeAccess.of(player).isResearchKnown(research, stage);
    }

    public static int stageCount(Player player, Identifier research) {
        return player.registryAccess()
                .lookupOrThrow(IResearchEntry.REGISTRY_KEY)
                .get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, research))
                .map(entry -> entry.value().stages().size())
                .orElse(0);
    }

    public static List<Identifier> known(Player player) {
        return List.copyOf(KnowledgeAccess.of(player).researchList());
    }

    public static List<Identifier> completed(Player player) {
        IPlayerKnowledge knowledge = KnowledgeAccess.of(player);
        return knowledge.researchList().stream()
                .filter(knowledge::isResearchComplete)
                .toList();
    }

    public static boolean unlock(ServerPlayer player, Identifier research) {
        return ResearchManager.unlock(player, research);
    }

    public static boolean advance(ServerPlayer player, Identifier research) {
        return advance(player, research, true);
    }

    public static boolean advance(ServerPlayer player, Identifier research, boolean checkRequirements) {
        return ResearchManager.advanceStage(player, research, checkRequirements);
    }

    public static boolean setStage(ServerPlayer player, Identifier research, int stage) {
        int count = stageCount(player, research);
        if (stage < 1 || stage >= count) {
            throw new IllegalArgumentException("Expected an intermediate stage (0 < stage < " + count + ") for " + research);
        }
        return !isComplete(player, research) && ResearchManager.setStage(player, research, stage);
    }

    public static boolean complete(ServerPlayer player, Identifier research) {
        return ResearchManager.complete(player, research);
    }

    public static boolean forget(ServerPlayer player, Identifier research) {
        IPlayerKnowledge knowledge = KnowledgeAccess.of(player);
        boolean forgotten = knowledge.removeResearch(research);
        if (forgotten) {
            knowledge.sync(player);
        }
        return forgotten;
    }

    public static int grant(ServerPlayer player, Identifier research) {
        return ResearchProgression.grant(player, research);
    }

    public static int prepare(ServerPlayer player, Identifier research) {
        return ResearchProgression.prepare(player, research);
    }

    public static int revoke(ServerPlayer player, Identifier research) {
        return ResearchProgression.revoke(player, research);
    }

    public static int completeCategory(ServerPlayer player, Identifier category) {
        return ResearchProgression.completeCategory(player, categoryKey(category));
    }

    public static int grantAll(ServerPlayer player) {
        return ResearchGrants.grantAll(player);
    }

    public static void reset(ServerPlayer player) {
        ResearchProgression.reset(player);
    }

    public static boolean hasFlag(Player player, Identifier research, ResearchFlag flag) {
        return KnowledgeAccess.of(player).hasResearchFlag(research, flag);
    }

    public static boolean addFlag(ServerPlayer player, Identifier research, ResearchFlag flag) {
        IPlayerKnowledge knowledge = KnowledgeAccess.of(player);
        boolean changed = knowledge.setResearchFlag(research, flag);
        if (changed) {
            knowledge.sync(player);
        }
        return changed;
    }

    public static boolean removeFlag(ServerPlayer player, Identifier research, ResearchFlag flag) {
        IPlayerKnowledge knowledge = KnowledgeAccess.of(player);
        boolean changed = knowledge.clearResearchFlag(research, flag);
        if (changed) {
            knowledge.sync(player);
        }
        return changed;
    }

    public static int knowledge(Player player, KnowledgeType type, @Nullable Identifier category) {
        return KnowledgeAccess.of(player).knowledge(type, categoryKey(category));
    }

    public static int knowledgePoints(Player player, KnowledgeType type, @Nullable Identifier category) {
        return KnowledgeAccess.of(player).rawKnowledge(type, categoryKey(category));
    }

    public static boolean addKnowledge(
            ServerPlayer player, KnowledgeType type, @Nullable Identifier category, int amount) {
        if (type == null) throw new IllegalArgumentException("Expected theory or observation");
        long next = (long) knowledgePoints(player, type, category) + amount;
        if (next < 0 || next > Integer.MAX_VALUE) throw new IllegalArgumentException("Knowledge points out of range: " + next);
        return ResearchManager.gainKnowledge(player, type, categoryHolder(player, category), amount);
    }

    public static boolean setKnowledgePoints(ServerPlayer player, KnowledgeType type, @Nullable Identifier category, int points) {
        if (points < 0) throw new IllegalArgumentException("Knowledge points cannot be negative");
        return addKnowledge(player, type, category, points - knowledgePoints(player, type, category));
    }

    private static IResearchEntry entry(Player player, Identifier id) {
        return player.registryAccess().lookupOrThrow(IResearchEntry.REGISTRY_KEY)
            .get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, id))
            .orElseThrow(() -> new IllegalArgumentException("Unknown research " + id)).value();
    }

    public static boolean canUnlock(ServerPlayer player, Identifier id) {
        var state = KnowledgeAccess.of(player);
        return !isKnown(player, id) && ResearchManager.parentsSatisfied(state, entry(player, id))
            && ResearchUnlockConditions.passes(player, state, id);
    }

    public static boolean canAdvance(ServerPlayer player, Identifier id) {
        return isKnown(player, id) && !isComplete(player, id)
            && ResearchManager.stageRequirementsMet(player, KnowledgeAccess.of(player), entry(player, id), id, stage(player, id));
    }

    // Thaumaturge has no unregister method. Install one permanent dispatcher per research ID.
    // Only the active script generation holds references to JS functions.
    private static final Set<Identifier> INSTALLED = ConcurrentHashMap.newKeySet();
    private static final Map<Identifier, Predicate<ServerPlayer>> RULES = new ConcurrentHashMap<>();

    @HideFromJS
    public static void clear() {
        RULES.clear();
    }

    public static void require(Identifier id, Predicate<ServerPlayer> condition) {
        RULES.merge(id, condition, Predicate::and);
        if (INSTALLED.add(id)) {
            ResearchUnlockConditions.register(id, (player, state) -> {
                var rule = RULES.get(id);
                return rule == null || !(player instanceof ServerPlayer serverPlayer) || rule.test(serverPlayer);
            }, null);
        }
    }
}
