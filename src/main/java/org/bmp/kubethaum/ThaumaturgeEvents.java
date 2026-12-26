package org.bmp.kubethaum;

import dev.latvian.mods.kubejs.event.EventGroup;
import dev.latvian.mods.kubejs.event.EventHandler;
import dev.latvian.mods.kubejs.event.EventTargetType;
import dev.latvian.mods.kubejs.event.TargetedEventHandler;
import org.bmp.kubethaum.event.*;
import org.bmp.kubethaum.event.spell.ScriptedSpellKubeEvent;
import org.bmp.kubethaum.event.spell.SpellCastKubeEvent;
import org.bmp.kubethaum.event.spell.SpellEffectKubeEvent;
import org.bmp.kubethaum.event.spell.SpellInscribeKubeEvent;
import org.bmp.kubethaum.event.spell.SpellNodeKubeEvent;
import org.bmp.kubethaum.event.spell.SpellPreCastKubeEvent;
import org.bmp.kubethaum.research.ResearchEventJS;

public final class ThaumaturgeEvents {
    public static final EventGroup GROUP = EventGroup.of("ThaumaturgeEvents");
    public static final EventHandler RESEARCH = GROUP.server("research", () -> ResearchEventJS.class)
        .exceptionHandler((event, handler, error) -> {
            ((ResearchEventJS)event).scriptFailed(error);
            return error;
        });
    private ThaumaturgeEvents() {}

    public static final EventHandler RESEARCH_UNLOCKED =
            GROUP.server("researchUnlocked", () -> ResearchKubeEvent.class).hasResult();
    public static final EventHandler RESEARCH_COMPLETED =
            GROUP.server("researchCompleted", () -> ResearchKubeEvent.class).hasResult();
    public static final EventHandler STAGE_ADVANCED = GROUP.server("researchStageAdvanced", () -> StageAdvancedKubeEvent.class)
            .hasResult();
    public static final EventHandler KNOWLEDGE_GAINED = GROUP.server("knowledgeGained", () -> KnowledgeGainedKubeEvent.class)
            .hasResult();
    public static final EventHandler INFUSION_CRAFTED = GROUP.server("infusionCrafted", () -> InfusionCraftedKubeEvent.class);
    public static final EventHandler CRUCIBLE_CRAFTED = GROUP.server("crucibleCrafted", () -> CrucibleCraftedKubeEvent.class);
    public static final EventHandler CRUCIBLE_DECOMPOSE = GROUP.server("crucibleDecompose", () -> CrucibleDecomposeKubeEvent.class)
            .hasResult();
    public static final EventHandler ARCANE_CRAFT_COST = GROUP.common("arcaneCraftCost", () -> ArcaneCraftCostKubeEvent.class);
    public static final EventHandler SPELL_CAST =
            GROUP.server("spellCast", () -> SpellPreCastKubeEvent.class).hasResult();
    public static final EventHandler SPELL_CASTED = GROUP.server("spellCasted", () -> SpellCastKubeEvent.class);
    public static final EventHandler SPELL_EFFECT =
            GROUP.server("spellEffect", () -> SpellEffectKubeEvent.class).hasResult();
    public static final EventHandler SPELL_NODE =
            GROUP.server("spellNode", () -> SpellNodeKubeEvent.class).hasResult();
    public static final TargetedEventHandler<String> SCRIPTED_SPELL =
            GROUP.server("scriptedSpell", () -> ScriptedSpellKubeEvent.class).requiredTarget(EventTargetType.STRING);
    public static final EventHandler SPELL_INSCRIBE =
            GROUP.server("spellInscribe", () -> SpellInscribeKubeEvent.class).hasResult();
}
