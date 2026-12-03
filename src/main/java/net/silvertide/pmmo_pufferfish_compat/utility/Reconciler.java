package net.silvertide.pmmo_pufferfish_compat.utility;

import harmonised.pmmo.api.APIUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.puffish.skillsmod.api.Category;
import net.puffish.skillsmod.api.Skill;
import net.puffish.skillsmod.api.SkillsAPI;
import net.silvertide.pmmo_pufferfish_compat.PMMOPufferfishCompat;
import net.silvertide.pmmo_pufferfish_compat.config.Award;
import net.silvertide.pmmo_pufferfish_compat.config.SkillMap;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class Reconciler {
    private Reconciler() {}

    public record Plan(int newGranted, boolean refundSpent) {}

    private static final ConcurrentHashMap<String, ResourceLocation> SOURCE_ID_CACHE = new ConcurrentHashMap<>();

    public static void onLevelChange(ServerPlayer player, String skill, int prevLevel, int currLevel) {
        Award[] awards = PMMOPufferfishCompat.skillMap().awardsFor(skill);
        if (awards.length == 0) return;
        ResourceLocation source = sourceIdFor(skill);
        for (Award award : awards) {
            int expected = award.expectedFor(currLevel);
            int delta = expected - award.expectedFor(prevLevel);
            if (delta <= 0 && !award.lockCategoryAtZero()) continue;
            Optional<Category> opt = SkillsAPI.getCategory(award.skillCategory());
            if (opt.isEmpty()) continue;
            Category category = opt.get();
            if (delta > 0) {
                category.addPoints(player, source, delta);
            }
            if (award.lockCategoryAtZero()) {
                applyCategoryLock(category, player, expected);
            }
        }
    }

    public static void reconcileSkill(ServerPlayer player, String skill) {
        Award[] awards = PMMOPufferfishCompat.skillMap().awardsFor(skill);
        if (awards.length == 0) return;
        int pmmoLevel = readPmmoLevel(player, skill);
        for (Award award : awards) {
            if (award.reconcile() == Reconcile.NONE) continue;
            applyAward(player, skill, award, pmmoLevel);
        }
    }

    public static void reconcileAll(ServerPlayer player) {
        SkillMap map = PMMOPufferfishCompat.skillMap();
        for (String skill : map.trackedPmmoSkills()) {
            reconcileSkill(player, skill);
        }
    }

    public static Plan plan(Reconcile mode, int expected, int granted, int spent) {
        int delta = expected - granted;
        if (delta >= 0) {
            return new Plan(expected, false);
        }
        return switch (mode) {
            case NONE, ADDITIVE -> new Plan(granted, false);
            case TRIM_UNSPENT -> new Plan(Math.min(granted, Math.max(expected, spent)), false);
            case STRICT -> new Plan(expected, true);
        };
    }

    private static void applyAward(ServerPlayer player, String skill, Award award, int pmmoLevel) {
        Optional<Category> opt = SkillsAPI.getCategory(award.skillCategory());
        if (opt.isEmpty()) return;
        Category category = opt.get();
        int expected = award.expectedFor(pmmoLevel);
        apply(category, player, sourceIdFor(skill), expected, award.reconcile());
        if (award.lockCategoryAtZero()) {
            applyCategoryLock(category, player, expected);
        }
    }

    // Lock on the category's total, not this award's share: another award (e.g. a subclass feeding the same tree) or a
    // non-strict mode keeping spent points must not hide a tree the player can still use.
    public static void applyCategoryLock(Category category, ServerPlayer player, int expected) {
        boolean isUnlocked = category.isUnlocked(player);
        if (expected > 0) {
            if (!isUnlocked) category.unlock(player);
        } else if (isUnlocked && category.getPointsTotal(player) == 0) {
            category.lock(player);
        }
    }

    public static void apply(Category category, ServerPlayer player, ResourceLocation source, int expected, Reconcile mode) {
        int granted = category.getPoints(player, source);
        int spent = category.getSpentPoints(player);

        Plan plan = plan(mode, expected, granted, spent);

        if (plan.refundSpent()) {
            lockEverySkill(category, player);
        }

        int delta = plan.newGranted() - granted;
        if (delta > 0) {
            category.addPointsSilently(player, source, delta);
        } else if (delta < 0) {
            category.setPointsSilently(player, source, plan.newGranted());
        }
    }

    // Category.resetSkills clears skills without firing SKILL_LOCK, which ability/spell/item-gating compats listen for.
    // Snapshot first: the stream is backed by Pufferfish's live unlocked-skill set.
    private static void lockEverySkill(Category category, ServerPlayer player) {
        List<Skill> unlockedSkills = category.streamUnlockedSkills(player).toList();
        for (Skill skill : unlockedSkills) {
            skill.lock(player);
        }
    }

    private static int readPmmoLevel(ServerPlayer player, String skill) {
        long level = APIUtils.getLevel(skill, player);
        if (level > Integer.MAX_VALUE) return Integer.MAX_VALUE;
        if (level < 0) return 0;
        return (int) level;
    }

    private static ResourceLocation sourceIdFor(String skill) {
        return SOURCE_ID_CACHE.computeIfAbsent(skill,
                s -> ResourceLocation.fromNamespaceAndPath(PMMOPufferfishCompat.MODID, "pmmo/" + s));
    }
}
