# Changelog

## 1.1.0

### Added
- PMMO Classes support (optional, 2.1.0+). Gaining, leveling or losing a class, including ascended classes and
  cascaded removals, reconciles that class's PMMO skill immediately.
- `lock_category_at_zero` award option. The category (and its tab) is unlocked while the award grants points and
  locked once the category has 0 points from every source. Pair with `unlocked_by_default: false` to hide a tree
  until it is earned.
- Skill map validation at server start and on `/reload`. Mappings for PMMO skills missing from PMMO's skills config,
  and awards targeting unknown Pufferfish categories, are dropped with a warning instead of silently doing nothing.

### Changed
- `reconcile` now defaults to `strict` (was `additive`). Awards that don't set `reconcile` will now take back points
  when the PMMO level drops.
- Strict reconcile locks skills one at a time instead of resetting the category, so `SKILL_LOCK` fires for mods
  that grant abilities, spells or items from Pufferfish skills.
- Clients without the mod can join servers that have it.

### Fixed
- `trim_unspent` could grant extra points when the player had spent more than the expected total; it now never grants
  more than it already had.
