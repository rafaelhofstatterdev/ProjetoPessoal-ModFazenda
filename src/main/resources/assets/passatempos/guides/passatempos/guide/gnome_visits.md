---
navigation:
  title: Gnome Visits
  icon: passatempos:painted_mushroom
  parent: passatempos:mine_controller.md
item_ids:
  - passatempos:painted_mushroom
  - passatempos:wooden_gnome
  - passatempos:gnome_door
  - passatempos:gnome_note
  - passatempos:gnome_table
---

# Gnome Visits

About once a week, a gnome from the [mine](mine_controller.md) leaves a parcel with a note beside your bed. Nobody sees the visit.

<GameScene zoom="4" interactive={true}>
  <Block id="minecraft:red_bed" p:facing="north" p:part="foot" x="0" y="0" z="1" />
  <Block id="minecraft:red_bed" p:facing="north" p:part="head" x="0" y="0" z="0" />
  <Block id="passatempos:gnome_parcel" p:facing="east" x="1" y="0" z="0" />
</GameScene>

## Getting a visit

1. Have a finished [Gnome Mine](mine_controller.md) within 64 blocks of the bed. One gnome is enough.
2. Sleep until morning. The night of the visit is drawn for each player every 7-day week.
3. Right-click the parcel to receive the present and read the note.

If you do not sleep on the drawn night, the gnome comes on the next night you sleep in the same week. The parcel waits until opened. Breaking it also drops the present, but the note is lost.

## Presents

Each parcel holds one of these:

- **Seeds, the most common:** one or two for the season, sometimes with a yellow star and rarely a purple one.
- **Flowers:** three different ones. Planted near the mine, they count as decorations.
- **Mine leftovers:** what one gnome digs in a night of the ore on the plaque. With diamond, emerald or an empty plaque, seeds come instead.
- **Keepsake:** one of the three decorations below. None repeats while you are missing another.

## Keepsakes

<GameScene zoom="4" interactive={true}>
  <Block id="passatempos:painted_mushroom" p:facing="north" x="1" y="0" z="0" />
  <Block id="passatempos:wooden_gnome" p:facing="north" x="0" y="0" z="0" />
  <Block id="minecraft:oak_log" x="-1" y="0" z="1" />
  <Block id="passatempos:gnome_door" p:facing="north" x="-1" y="0" z="0" />
</GameScene>

- **Painted Mushroom:** gives a soft light of level 7.
- **Little Wooden Gnome:** a decoration for a table, garden or shelf.
- **Tiny Gnome Door:** hangs on the side of a block, such as a log, and needs backing.

They only come from the gnomes and have no recipe. Each one also counts as a decoration for the mine.

They say gnomes can smell good cooking from far away, even more so when the table is set in the garden.

## If nobody comes

- Click the mine's plaque. If it points to a missing piece, the gnomes have not moved in yet.
- Sleep through the whole night. Leaving the bed early does not count.
- Keep a free space with firm floor beside the bed. Without one, the present goes straight to your inventory and the note opens right away.
