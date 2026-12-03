# Project MMO: Pufferfish Compat

Turns Project MMO skill levels into spendable points in Pufferfish Skills categories.

## Skill map

Datapack JSON at `data/<namespace>/pmmo_pufferfish_compat/skill_map/<name>.json`:

```json
{
  "pmmo_skill": "mining",
  "awards": [
    {
      "skill_category": "my_pack:mining_tree",
      "skill_points": 1,
      "every_x_pmmo_levels": 5,
      "starting_pmmo_level": 5,
      "max_skill_points": 20,
      "reconcile": "strict",
      "lock_category_at_zero": false
    }
  ]
}
```

| Field | Default | Meaning |
|---|---|---|
| `skill_category` | required | Pufferfish category id to grant points in. |
| `skill_points` | `1` | Points per milestone. |
| `every_x_pmmo_levels` | `1` | PMMO levels between milestones. |
| `starting_pmmo_level` | `1` | PMMO level of the first milestone. |
| `max_skill_points` | unbounded | Cap on points this award grants. |
| `reconcile` | `strict` | How drift is corrected on login, reload, `/pmmopufferfish resync` and class changes: `none`, `additive`, `trim_unspent`, `strict`. |
| `lock_category_at_zero` | `false` | When `true`, the category (and its tab) is unlocked while this award grants more than 0 points, and locked once the category has 0 points from every source. Pair with `unlocked_by_default: false` in the Pufferfish category to hide a tree until it is earned. With `reconcile: none` it only updates on PMMO level changes, not on login, resync or class changes. |

## PMMO Classes (optional)

With PMMO Classes 2.1.0+ installed, gaining, leveling or losing a class (including ascended classes and
cascaded removals) reconciles that class's PMMO skill immediately. Without it, nothing changes.

A class's PMMO skill is the class id's path (`my_pack:knight` → `knight`), and like any mapped skill it must be
listed in PMMO's skills config (`data/pmmo/config/skills.json`), or the mapping is dropped at load with an
"unknown PMMO skill" warning. That file replaces PMMO's built-in skill list rather than adding to it, so list every
skill your pack uses.

