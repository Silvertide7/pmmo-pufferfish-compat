package net.silvertide.pmmo_pufferfish_compat.utility;

import harmonised.pmmo.config.Config;
import net.minecraft.resources.ResourceLocation;
import net.puffish.skillsmod.api.SkillsAPI;
import net.silvertide.pmmo_pufferfish_compat.PMMOPufferfishCompat;
import net.silvertide.pmmo_pufferfish_compat.config.Award;
import net.silvertide.pmmo_pufferfish_compat.config.SkillMap;
import net.silvertide.pmmo_pufferfish_compat.config.SkillMapping;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class BridgeValidator {
    private BridgeValidator() {}

    public static void validateAndPurge(Logger logger) {
        SkillMap original = PMMOPufferfishCompat.skillMap();
        if (original.isEmpty()) {
            logger.info("Skill map validation skipped: no mappings loaded");
            return;
        }

        Set<String> knownPmmoSkills = Config.skills().skills().keySet();
        List<SkillMapping> kept = new ArrayList<>();
        int unknownSkills = 0;
        int unknownCategories = 0;

        for (String pmmoSkill : original.trackedPmmoSkills()) {
            if (!knownPmmoSkills.contains(pmmoSkill)) {
                logger.warn("Removing mapping for unknown PMMO skill '{}'", pmmoSkill);
                unknownSkills++;
                continue;
            }
            List<Award> validAwards = new ArrayList<>();
            for (Award award : original.awardsFor(pmmoSkill)) {
                ResourceLocation categoryId = award.skillCategory();
                if (SkillsAPI.getCategory(categoryId).isPresent()) {
                    validAwards.add(award);
                } else {
                    logger.warn("Removing award for PMMO skill '{}' targeting unknown Pufferfish category '{}'",
                            pmmoSkill, categoryId);
                    unknownCategories++;
                }
            }
            if (!validAwards.isEmpty()) {
                kept.add(new SkillMapping(pmmoSkill, validAwards));
            }
        }

        if (unknownSkills == 0 && unknownCategories == 0) {
            logger.info("Skill map validation passed: {} PMMO skill(s), {} award(s)",
                    original.trackedPmmoSkills().size(), original.totalAwards());
            return;
        }

        SkillMap purged = new SkillMap(kept);
        PMMOPufferfishCompat.skillMapListener().installSkillMap(purged);
        logger.warn("Skill map validation purged {} unknown PMMO skill(s) and {} unknown Pufferfish category reference(s); {} PMMO skill(s) / {} award(s) remain",
                unknownSkills, unknownCategories, purged.trackedPmmoSkills().size(), purged.totalAwards());
    }
}
