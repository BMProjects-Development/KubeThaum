package org.bmp.kubethaum;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.labyrinth.LabyrinthEncounter;
import com.leclowndu93150.thaumaturge.api.recipe.Blueprint;
import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanEntry;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanTarget;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanningManager;
import com.leclowndu93150.thaumaturge.api.spell.affinity.AspectAffinity;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.api.taint.TaintApi;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.content.aspect.Aspect;
import com.leclowndu93150.thaumaturge.content.eldritch.labyrinth.definition.LabyrinthDefinition;
import com.leclowndu93150.thaumaturge.content.eldritch.labyrinth.definition.RoomType;
import com.leclowndu93150.thaumaturge.content.eldritch.site.ObeliskSite;
import com.leclowndu93150.thaumaturge.content.infusion.instability.InstabilityOutcome;
import com.leclowndu93150.thaumaturge.content.pech.PechTradeTable;
import com.leclowndu93150.thaumaturge.content.research.ResearchCategory;
import com.leclowndu93150.thaumaturge.content.research.ResearchEntry;
import com.mojang.serialization.Codec;
import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.event.EventGroups;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.plugin.builtin.event.ServerEvents;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentTypeRegistry;
import dev.latvian.mods.kubejs.recipe.schema.RecipeFactoryRegistry;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.registry.BuilderTypeRegistry;
import dev.latvian.mods.kubejs.registry.ServerRegistryRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.latvian.mods.kubejs.script.ScriptManager;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.script.TypeWrapperRegistry;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.bmp.kubethaum.binding.EssentiaWrapper;
import org.bmp.kubethaum.binding.ResearchAccess;
import org.bmp.kubethaum.binding.ThaumData;
import org.bmp.kubethaum.binding.WandVisWrapper;
import org.bmp.kubethaum.builder.CodecRegistryBuilder;
import org.bmp.kubethaum.recipe.ThaumaturgeRecipes;

public final class KubeThaumPlugin implements KubeJSPlugin {
    @Override public void registerRecipeComponents(RecipeComponentTypeRegistry registry) {
        registry.register(ThaumaturgeRecipes.ASPECTS);
        registry.register(ThaumaturgeRecipes.CRYSTALS);
        registry.register(ThaumaturgeRecipes.GATE);
        registry.register(ThaumaturgeRecipes.PATCH);
        registry.register(ThaumaturgeRecipes.ENCHANTMENT);
    }
    @Override public void registerRecipeFactories(RecipeFactoryRegistry registry) { registry.register(ThaumaturgeRecipes.FACTORY); }
    @Override public void registerRecipeSchemas(RecipeSchemaRegistry registry) {
        if (!KubeThaum.hasAddon()) ThaumaturgeRecipes.register(registry);
    }

    @Override public void registerEvents(EventGroupRegistry registry) {
        if (!KubeThaum.hasAddon()) registry.register(ThaumaturgeEvents.GROUP);
    }

    @Override public void beforeScriptsLoaded(ScriptManager manager) {
        if (manager.scriptType != ScriptType.SERVER) return;
        ResearchAccess.clear();
        if (KubeThaum.hasAddon()) {
            // Keep the addon's event group and bus listeners. Attach only our registry-editing event.
            EventGroups.ALL.get().map().get("ThaumaturgeEvents").getHandlers()
                .putIfAbsent("research", ThaumaturgeEvents.RESEARCH);
            // Once all plugins have registered, upgrade the existing schema slots in place.
            ServerEvents.RECIPE_SCHEMA_REGISTRY.listenJava(ScriptType.SERVER, null, event -> {
                ThaumaturgeRecipes.register((RecipeSchemaRegistry) event);
                return null;
            });
        }
    }

    @Override public void registerBindings(BindingRegistry bindings) {
        bindings.add("Thaumaturge", ThaumaturgeBinding.class);
        bindings.add("ThaumProgress", ResearchAccess.class);
        bindings.add("ThaumData", ThaumData.class);
        if (!KubeThaum.hasAddon()) {
            bindings.add("Aura", AuraHelper.class);
            bindings.add("Warp", WarpHelper.class);
            bindings.add("Taint", TaintApi.class);
            bindings.add("WandVis", WandVisWrapper.class);
            bindings.add("Essentia", EssentiaWrapper.class);
            bindings.add("Scanning", ScanningManager.class);
        }
    }

    @Override public void registerBuilderTypes(BuilderTypeRegistry registry) {
        if (KubeThaum.hasAddon()) return;
        codecDefault(registry, IAspect.REGISTRY_KEY, Aspect.CODEC);
        codecDefault(registry, IResearchCategory.REGISTRY_KEY, ResearchCategory.CODEC);
        codecDefault(registry, IResearchEntry.REGISTRY_KEY, ResearchEntry.CODEC);
        codecDefault(registry, ScanEntry.REGISTRY_KEY, ScanEntry.CODEC);
        codecDefault(registry, Blueprint.REGISTRY_KEY, Blueprint.CODEC);
        codecDefault(registry, PechTradeTable.REGISTRY_KEY, PechTradeTable.CODEC);
        codecDefault(registry, SpellPart.REGISTRY_KEY, SpellPart.CODEC);
        codecDefault(registry, AspectAffinity.REGISTRY_KEY, AspectAffinity.CODEC);
        codecDefault(registry, LabyrinthEncounter.REGISTRY_KEY, LabyrinthEncounter.DIRECT_CODEC);
        codecDefault(registry, RoomType.REGISTRY_KEY, RoomType.CODEC);
        codecDefault(registry, LabyrinthDefinition.REGISTRY_KEY, LabyrinthDefinition.CODEC);
        codecDefault(registry, ObeliskSite.REGISTRY_KEY, ObeliskSite.CODEC);
        codecDefault(registry, InstabilityOutcome.REGISTRY_KEY, InstabilityOutcome.CODEC);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> void codecDefault(
            BuilderTypeRegistry registry, ResourceKey<Registry<T>> key, Codec<? extends T> codec) {
        registry.addDefault(key, (Class) CodecRegistryBuilder.class, id -> new CodecRegistryBuilder<>(id, codec));
    }

    @Override
    public void registerServerRegistries(ServerRegistryRegistry registry) {
        if (KubeThaum.hasAddon()) return;
        registry.register(IAspect.REGISTRY_KEY, Aspect.CODEC, IAspect.class);
        registry.register(IResearchCategory.REGISTRY_KEY, ResearchCategory.CODEC, IResearchCategory.class);
        registry.register(IResearchEntry.REGISTRY_KEY, ResearchEntry.CODEC, IResearchEntry.class);
        registry.register(ScanEntry.REGISTRY_KEY, ScanEntry.CODEC, ScanEntry.class);
        registry.register(Blueprint.REGISTRY_KEY, Blueprint.CODEC, Blueprint.class);
        registry.register(PechTradeTable.REGISTRY_KEY, PechTradeTable.CODEC, PechTradeTable.class);
        registry.register(SpellPart.REGISTRY_KEY, SpellPart.CODEC, SpellPart.class);
        registry.register(AspectAffinity.REGISTRY_KEY, AspectAffinity.CODEC, AspectAffinity.class);
        registry.register(LabyrinthEncounter.REGISTRY_KEY, LabyrinthEncounter.DIRECT_CODEC, LabyrinthEncounter.class);
        registry.register(RoomType.REGISTRY_KEY, RoomType.CODEC, RoomType.class);
        registry.register(LabyrinthDefinition.REGISTRY_KEY, LabyrinthDefinition.CODEC, LabyrinthDefinition.class);
        registry.register(ObeliskSite.REGISTRY_KEY, ObeliskSite.CODEC, ObeliskSite.class);
        registry.register(InstabilityOutcome.REGISTRY_KEY, InstabilityOutcome.CODEC, InstabilityOutcome.class);
    }

    @Override
    public void registerTypeWrappers(TypeWrapperRegistry registry) {
        if (KubeThaum.hasAddon()) return;
        registry.registerCodec(AspectList.class, AspectList.CODEC);
        registry.register(ScanTarget.class, (TypeWrapperRegistry.ContextFromFunction<ScanTarget>) (cx, o) -> {
            if (o instanceof ScanTarget target) {
                return target;
            }
            if (o instanceof Entity entity) {
                return ScanTarget.entity(entity);
            }
            if (o instanceof BlockPos pos) {
                return ScanTarget.block(pos);
            }
            if (o instanceof ItemStack stack) {
                return ScanTarget.stack(stack);
            }
            return ScanTarget.stack((ItemStack) cx.jsToJava(o, TypeInfo.of(ItemStack.class)));
        });
    }
}
