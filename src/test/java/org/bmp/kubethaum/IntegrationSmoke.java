package org.bmp.kubethaum;

import com.leclowndu93150.thaumaturge.api.aspect.AspectDataMaps;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.capability.KnowledgeType;
import com.leclowndu93150.thaumaturge.api.crucible.CrucibleEvent;
import com.leclowndu93150.thaumaturge.api.infusion.InfusionCraftedEvent;
import com.leclowndu93150.thaumaturge.api.labyrinth.LabyrinthEncounter;
import com.leclowndu93150.thaumaturge.api.recipe.ArcaneCraftCost;
import com.leclowndu93150.thaumaturge.api.recipe.ArcaneCraftCostEvent;
import com.leclowndu93150.thaumaturge.api.recipe.Blueprint;
import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.ResearchEvent;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanEntry;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellSummary;
import com.leclowndu93150.thaumaturge.api.spell.affinity.AspectAffinity;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellState;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.api.spell.event.*;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.content.eldritch.labyrinth.definition.LabyrinthDefinition;
import com.leclowndu93150.thaumaturge.content.eldritch.labyrinth.definition.RoomType;
import com.leclowndu93150.thaumaturge.content.eldritch.site.ObeliskSite;
import com.leclowndu93150.thaumaturge.content.infusion.instability.InstabilityOutcome;
import com.leclowndu93150.thaumaturge.content.pech.PechTradeTable;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import org.bmp.kubethaum.binding.ResearchAccess;

public final class IntegrationSmoke {
    private static final Map<String, Integer> calls = new HashMap<>();

    public static void hit(String name) { calls.merge(name, 1, Integer::sum); }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError("KubeThaum 1.4 " + label + " " + calls);
    }

    private static <T> void verifyMap(ServerPlayer player, net.neoforged.neoforge.registries.datamaps.DataMapType<T, ?> map, String target) {
        var registry = player.registryAccess().lookupOrThrow(map.registryKey());
        var holder = registry.getOrThrow(ResourceKey.create(map.registryKey(), ResourceLocation.parse(target)));
        check(holder.getData(map) != null, "missing " + map.id() + " for " + target);
    }

    private static void verifyMap(ServerPlayer player, String name, String target) {
        var id = ResourceLocation.fromNamespaceAndPath("thaumaturge", name);
        var map = net.neoforged.neoforge.registries.RegistryManager.getDataMaps().values().stream()
            .filter(types -> types.containsKey(id)).findFirst().orElseThrow().get(id);
        verifyMap(player, map, target);
    }

    static void verify(ServerPlayer player) {
        calls.clear();
        var registries = player.registryAccess();
        var ice = ResourceLocation.parse("pack:glacies");
        registries.lookupOrThrow(IAspect.REGISTRY_KEY).getOrThrow(ResourceKey.create(IAspect.REGISTRY_KEY, ice));
        var scan = registries.lookupOrThrow(ScanEntry.REGISTRY_KEY)
            .getOrThrow(ResourceKey.create(ScanEntry.REGISTRY_KEY, ResourceLocation.parse("pack:ice")));
        check(scan.value().key().toString().equals("pack:scanned_ice"), "scan");
        var frost = ResourceLocation.parse("pack:frost");
        for (var key : List.of(IResearchCategory.REGISTRY_KEY, IResearchEntry.REGISTRY_KEY, Blueprint.REGISTRY_KEY,
                PechTradeTable.REGISTRY_KEY, SpellPart.REGISTRY_KEY, LabyrinthEncounter.REGISTRY_KEY, RoomType.REGISTRY_KEY,
                LabyrinthDefinition.REGISTRY_KEY, ObeliskSite.REGISTRY_KEY, InstabilityOutcome.REGISTRY_KEY)) {
            check(registries.registryOrThrow(key).containsKey(frost), "registry " + key);
        }
        check(registries.registryOrThrow(AspectAffinity.REGISTRY_KEY).containsKey(ice), "spell affinity");
        var aspects = Items.BLUE_ICE.builtInRegistryHolder().getData(AspectDataMaps.BASE_ASPECTS);
        check(aspects != null && aspects.entries().getFirst().amount() == 6, "aspect map");
        var warp = com.leclowndu93150.thaumaturge.registry.TTDataMaps.ITEM_WARP;
        check(Items.BLUE_ICE.builtInRegistryHolder().getData(warp).amount() == 3, "warp replacement");
        check(Items.STONE.builtInRegistryHolder().getData(warp) == null, "warp removal");

        check(Items.AMETHYST_SHARD.builtInRegistryHolder().getData(warp).amount() == 4, "validation completed");
        verifyMap(player, "entity_aspects", "minecraft:cow");
        verifyMap(player, "aura_modifier", "minecraft:plains");
        verifyMap(player, "biome_aspects", "minecraft:plains");
        verifyMap(player, "champion_whitelist", "minecraft:zombie");
        verifyMap(player, "tainted_profile", "minecraft:cow");
        verifyMap(player, "spell_focus", "minecraft:emerald");
        verifyMap(player, "trim_bonus", "minecraft:iron");
        verifyMap(player, "trim_material", "thaumaturge:aer");
        verifyMap(player, "smelter_stats", "thaumaturge:smelter_basic");
        verifyMap(player, "infusion_matrix_upgrade", "minecraft:gold_block");
        verifyMap(player, "infusion_pedestal", "thaumaturge:pedestal_ancient");
        verifyMap(player, "infusion_pillar_set", "thaumaturge:pillar_ancient");
        verifyMap(player, "golem_accessory", "minecraft:feather");
        var bus = NeoForge.EVENT_BUS;
        var blocked = ResourceLocation.parse("pack:blocked");
        check(!ResearchAccess.unlock(player, blocked), "cancel unlock");
        check(bus.post(new ResearchEvent.Completed(player, blocked)).isCanceled(), "cancel completion");
        check(bus.post(new ResearchEvent.StageAdvanced(player, blocked, 0, 1)).isCanceled(), "cancel stage");
        var category = ResourceLocation.parse("thaumaturge:alchemy");
        var type = KnowledgeType.OBSERVATION;
        check(!ResearchAccess.addKnowledge(player, type, category, 77), "cancel gain");
        ResearchAccess.setKnowledgePoints(player, type, category, 4);
        check(ResearchAccess.addKnowledge(player, type, category, 2)
            && ResearchAccess.knowledgePoints(player, type, category) == 6, "knowledge");
        check(!ResearchAccess.canUnlock(player, ResourceLocation.parse("pack:copy_source")), "access requirement");
        var entry = ResourceLocation.parse("kubejs:basic_metallurgy");
        ResearchAccess.forget(player, entry);
        check(ResearchAccess.unlock(player, entry) && ResearchAccess.isKnown(player, entry), "unlock");
        check(!ResearchAccess.canAdvance(player, entry) && !ResearchAccess.advance(player, entry), "requirements");
        check(ResearchAccess.setStage(player, entry, 1) && ResearchAccess.stage(player, entry) == 1, "set stage");
        check(ResearchAccess.complete(player, entry) && ResearchAccess.isComplete(player, entry), "complete");
        check(ResearchAccess.forget(player, entry) && !ResearchAccess.isKnown(player, entry), "forget");

        var stack = new ItemStack(Items.STICK);
        var pos = BlockPos.ZERO;
        var block = Blocks.CAULDRON.defaultBlockState();
        var infusion = bus.post(new InfusionCraftedEvent(player.serverLevel(), pos, player, stack, stack));
        check(infusion.getResult().is(Items.DIAMOND), "infusion result");
        bus.post(new CrucibleEvent.Crafted(player, pos, block, null, stack, AspectList.EMPTY));
        check(bus.post(new CrucibleEvent.Dissolve(player, pos, block, null, stack, AspectList.EMPTY)).isCanceled(), "dissolve");
        var cost = new ArcaneCraftCost(false, Map.of(), AspectList.EMPTY, 8, false);
        check(bus.post(new ArcaneCraftCostEvent(null, null, player, cost)).getCost().auraVis() == 0, "cost");

        var spell = Spell.empty();
        var pre = bus.post(new SpellCastEvent.Pre(player, stack, spell, 1, 3));
        check(pre.isCanceled() && pre.power() == 4, "pre cast");
        bus.post(new SpellCastEvent.Post(player, stack, spell));
        var context = (CastContext) Proxy.newProxyInstance(CastContext.class.getClassLoader(),
            new Class<?>[]{CastContext.class}, (proxy, method, args) -> switch (method.getName()) {
                case "state" -> SpellState.DEFAULT;
                case "caster" -> player;
                case "level" -> player.level();
                default -> throw new UnsupportedOperationException(method.getName());
            });
        var target = SpellTarget.origin(player);
        var effect = bus.post(new SpellEffectEvent(context, target, 1));
        check(effect.isCanceled() && effect.power() == 2, "effect");
        var node = bus.post(new SpellNodeEvent(context, List.of(target)));
        check(node.isCanceled() && node.targets().isEmpty(), "node cancellation and target filtering");
        check(bus.post(new ScriptedSpellEvent("pack:ice", context, List.of(target), 1)).stopped(), "scripted");
        check(!bus.post(new ScriptedSpellEvent("pack:other", context, List.of(target), 1)).stopped(), "target");
        var summary = new SpellSummary(1, 1, 1, 1, Map.of(), 1, 0, 0, 1, 1, 1, List.of());
        check(bus.post(new SpellInscribeEvent(player, pos, stack, spell, summary)).isCanceled(), "inscribe");
        check(calls.size() == 14 && calls.values().stream().allMatch(n -> n == 1), "dispatch count");
        System.out.println("KubeThaum 1.4 verified registries, data maps, progress and events " + calls);
    }
}
