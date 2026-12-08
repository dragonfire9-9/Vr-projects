package com.nightmarestorm.injury;

import net.minecraft.world.entity.LivingEntity;

/** Implemented by creatures whose attacks carry injuries. Called on the server after damage lands. */
public interface InjuryInflictor {
    InjuryProfile injuryFor(LivingEntity victim, float damage);
}
