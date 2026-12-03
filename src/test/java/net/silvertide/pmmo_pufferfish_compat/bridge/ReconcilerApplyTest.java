package net.silvertide.pmmo_pufferfish_compat.bridge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.puffish.skillsmod.api.Category;
import net.puffish.skillsmod.api.Experience;
import net.puffish.skillsmod.api.Skill;
import net.silvertide.pmmo_pufferfish_compat.utility.Reconcile;
import net.silvertide.pmmo_pufferfish_compat.utility.Reconciler;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReconcilerApplyTest {

    private static final ResourceLocation PMMO_SOURCE =
            ResourceLocation.fromNamespaceAndPath("pmmo_pufferfish_compat", "pmmo/mining");
    private static final ResourceLocation OTHER_SOURCE =
            ResourceLocation.fromNamespaceAndPath("ftbquests", "reward");

    @Test
    void strictClawbackZerosOurSourceAndLeavesOthersIntact() {
        FakeCategory category = new FakeCategory();
        category.points.put(PMMO_SOURCE, 5);
        category.points.put(OTHER_SOURCE, 3);
        category.unlockedSkills.addAll(Set.of("a", "b", "c"));

        Reconciler.apply(category, null, PMMO_SOURCE, 0, Reconcile.STRICT);

        assertEquals(0, category.points.get(PMMO_SOURCE));
        assertEquals(3, category.points.get(OTHER_SOURCE));
        assertTrue(category.unlockedSkills.isEmpty());
        assertEquals(Set.of("a", "b", "c"), Set.copyOf(category.lockedSkills));
    }

    @Test
    void strictNoOpWhenExpectedMatchesGranted() {
        FakeCategory category = new FakeCategory();
        category.points.put(PMMO_SOURCE, 5);
        category.points.put(OTHER_SOURCE, 3);
        category.unlockedSkills.addAll(Set.of("a", "b", "c", "d", "e"));

        Reconciler.apply(category, null, PMMO_SOURCE, 5, Reconcile.STRICT);

        assertEquals(5, category.points.get(PMMO_SOURCE));
        assertEquals(3, category.points.get(OTHER_SOURCE));
        assertTrue(category.lockedSkills.isEmpty());
    }

    @Test
    void additiveNeverClawsBackEvenWhenExpectedIsLower() {
        FakeCategory category = new FakeCategory();
        category.points.put(PMMO_SOURCE, 5);
        category.points.put(OTHER_SOURCE, 3);
        category.unlockedSkills.addAll(Set.of("a", "b", "c", "d", "e", "f", "g", "h"));

        Reconciler.apply(category, null, PMMO_SOURCE, 0, Reconcile.ADDITIVE);

        assertEquals(5, category.points.get(PMMO_SOURCE));
        assertEquals(3, category.points.get(OTHER_SOURCE));
        assertTrue(category.lockedSkills.isEmpty());
    }

    @Test
    void trimUnspentDoesNotInflateOurSourceFromOthersSpending() {
        FakeCategory category = new FakeCategory();
        category.points.put(PMMO_SOURCE, 5);
        category.points.put(OTHER_SOURCE, 3);
        category.unlockedSkills.addAll(Set.of("a", "b", "c", "d", "e", "f", "g", "h"));

        Reconciler.apply(category, null, PMMO_SOURCE, 0, Reconcile.TRIM_UNSPENT);

        assertEquals(5, category.points.get(PMMO_SOURCE));
        assertEquals(3, category.points.get(OTHER_SOURCE));
        assertTrue(category.lockedSkills.isEmpty());
    }

    @Test
    void positiveDeltaTopsUpOurSourceOnly() {
        FakeCategory category = new FakeCategory();
        category.points.put(PMMO_SOURCE, 3);
        category.points.put(OTHER_SOURCE, 3);

        Reconciler.apply(category, null, PMMO_SOURCE, 5, Reconcile.STRICT);

        assertEquals(5, category.points.get(PMMO_SOURCE));
        assertEquals(3, category.points.get(OTHER_SOURCE));
        assertTrue(category.lockedSkills.isEmpty());
    }

    @Test
    void categoryLockUnlocksAtPositiveExpectedAndLocksAtZero() {
        FakeCategory category = new FakeCategory();

        Reconciler.applyCategoryLock(category, null, 3);
        assertTrue(category.unlocked);

        Reconciler.applyCategoryLock(category, null, 0);
        assertFalse(category.unlocked);
    }

    @Test
    void categoryLockStaysOpenWhileAnotherSourceStillHasPoints() {
        FakeCategory category = new FakeCategory();
        category.unlocked = true;
        category.points.put(OTHER_SOURCE, 2);

        Reconciler.applyCategoryLock(category, null, 0);

        assertTrue(category.unlocked);
    }

    @Test
    void categoryLockSkipsWhenAlreadyInTargetState() {
        FakeCategory category = new FakeCategory();
        category.unlocked = true;

        Reconciler.applyCategoryLock(category, null, 3);

        assertEquals(0, category.lockToggles);
    }

    private static final class FakeCategory implements Category {
        final Map<ResourceLocation, Integer> points = new HashMap<>();
        final Set<String> unlockedSkills = new HashSet<>();
        final List<String> lockedSkills = new ArrayList<>();
        boolean unlocked = false;
        int lockToggles = 0;

        @Override
        public int getPoints(ServerPlayer player, ResourceLocation source) {
            return points.getOrDefault(source, 0);
        }

        @Override
        public int getSpentPoints(ServerPlayer player) {
            return unlockedSkills.size();
        }

        @Override
        public Stream<Skill> streamUnlockedSkills(ServerPlayer player) {
            return unlockedSkills.stream().map(id -> new FakeSkill(this, id));
        }

        @Override
        public void setPointsSilently(ServerPlayer player, ResourceLocation source, int value) {
            points.put(source, value);
        }

        @Override
        public void addPointsSilently(ServerPlayer player, ResourceLocation source, int delta) {
            points.merge(source, delta, Integer::sum);
        }

        @Override public ResourceLocation getId() { throw new UnsupportedOperationException(); }
        @Override public Optional<Experience> getExperience() { throw new UnsupportedOperationException(); }
        @Override public Optional<Skill> getSkill(String id) { throw new UnsupportedOperationException(); }
        @Override public Stream<Skill> streamSkills() { throw new UnsupportedOperationException(); }
        @Override public void resetSkills(ServerPlayer player) { throw new UnsupportedOperationException("resetSkills skips SKILL_LOCK events"); }
        @Override public void openScreen(ServerPlayer player) { throw new UnsupportedOperationException(); }
        @Override public void unlock(ServerPlayer player) { unlocked = true; lockToggles++; }
        @Override public void lock(ServerPlayer player) { unlocked = false; lockToggles++; }
        @Override public boolean isUnlocked(ServerPlayer player) { return unlocked; }
        @Override public void erase(ServerPlayer player) { throw new UnsupportedOperationException(); }
        @Override public Stream<ResourceLocation> streamPointsSources(ServerPlayer player) { throw new UnsupportedOperationException(); }
        @Override public void setPoints(ServerPlayer player, ResourceLocation source, int value) { throw new UnsupportedOperationException(); }
        @Override public void addPoints(ServerPlayer player, ResourceLocation source, int delta) { throw new UnsupportedOperationException(); }
        @Override public int getPointsTotal(ServerPlayer player) { return points.values().stream().mapToInt(Integer::intValue).sum(); }
        @Override public int getPointsLeft(ServerPlayer player) { throw new UnsupportedOperationException(); }
        @Override public int getExtraPoints(ServerPlayer player) { throw new UnsupportedOperationException(); }
        @Override public void setExtraPoints(ServerPlayer player, int value) { throw new UnsupportedOperationException(); }
        @Override public void addExtraPoints(ServerPlayer player, int delta) { throw new UnsupportedOperationException(); }
    }

    private record FakeSkill(FakeCategory category, String id) implements Skill {
        @Override public Category getCategory() { return category; }
        @Override public String getId() { return id; }
        @Override public State getState(ServerPlayer player) { throw new UnsupportedOperationException(); }
        @Override public void unlock(ServerPlayer player) { throw new UnsupportedOperationException(); }

        @Override
        public void lock(ServerPlayer player) {
            category.unlockedSkills.remove(id);
            category.lockedSkills.add(id);
        }
    }
}
