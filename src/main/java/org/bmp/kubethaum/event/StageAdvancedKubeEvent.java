package org.bmp.kubethaum.event;

import dev.latvian.mods.kubejs.event.KubeEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public record StageAdvancedKubeEvent(Player player, Identifier research, int previousStage, int newStage)
        implements KubeEvent {}
