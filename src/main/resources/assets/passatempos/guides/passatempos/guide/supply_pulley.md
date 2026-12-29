---
navigation:
  title: Barn Supply
  icon: passatempos:supply_pulley
  parent: passatempos:barn_controller.md
item_ids:
  - passatempos:supply_pulley
---

# Barn Supply

A complete [barn](barn_controller.md) brings food to your animals. Once per world day, it tops up each [trough](cattle_trough.md) and [coop feeder](coop_feeder.md) in range to 16 units.

## What leaves the barn

- **Trough:** wheat from the [silos](grain_silo.md).
- **Feeder:** corn, rice or soybeans from the silos.
- **Both:** [soy feed](soy_feed.md) stored in the [crates](storage_crate.md). It goes first.

Nothing else leaves the crates, so stored seeds and other items stay safe. Anything already holding 16 units or more is skipped.

## Range

The range is a square reaching 32 blocks to each side of the controller, within 16 blocks of height. Right-click the controller to see the range and how many troughs and feeders it serves.

<Recipe id="passatempos:supply_pulley" />

Right-click the controller with the pulley to extend it. The first reaches 48 blocks and the second 64, the maximum. Breaking the controller returns the pulleys.

## If food does not arrive

- Right-click the controller and check for missing parts.
- Check that the silos hold wheat, corn, rice or soybeans.
- The animal, trough and barn must be in a loaded area.
- Each trough or feeder is served once per day. If it runs out early, wait for the next morning.

The barn does not check ownership: in multiplayer, it also supplies neighbors' troughs in range.
