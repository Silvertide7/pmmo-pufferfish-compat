package net.silvertide.pmmo_pufferfish_compat.compat;

import net.neoforged.bus.api.SubscribeEvent;
import net.silvertide.pmmo_classes.api.ClassEvent;
import net.silvertide.pmmo_pufferfish_compat.utility.Reconciler;

// pmmo_classes writes PMMO levels with setLevel, which skips PMMO's XpEvent, so class changes need their own listener.
// Every Post fires after the PMMO level is written (removals clear the skill first), so reconcile reads the new level.
public final class PmmoClassesEvents {
    private PmmoClassesEvents() {}

    @SubscribeEvent
    public static void onClassGained(ClassEvent.Gained.Post event) {
        reconcile(event);
    }

    @SubscribeEvent
    public static void onClassLeveled(ClassEvent.Leveled.Post event) {
        reconcile(event);
    }

    @SubscribeEvent
    public static void onClassRemoved(ClassEvent.Removed.Post event) {
        reconcile(event);
    }

    private static void reconcile(ClassEvent event) {
        Reconciler.reconcileSkill(event.getServerPlayer(), event.getClassSkill().getSkillName());
    }
}
