---
navigation:
  title: Beer Barrel
  icon: passatempos:beer_barrel
  parent: passatempos:kitchen.md
item_ids:
  - passatempos:beer_barrel
  - passatempos:farm_beer
---

# Beer Barrel

Turn [hops](hops.md) and wheat into beer. Each portion takes 1 hops, 1 wheat and 1 glass bottle. The barrel holds up to four portions.

<Recipe id="passatempos:beer_barrel" />

<GameScene zoom="3">
  <Block id="passatempos:beer_barrel" x="2" y="0" z="0" p:facing="north" p:stage="0" />
  <Block id="passatempos:beer_barrel" x="0" y="0" z="0" p:facing="north" p:stage="1" />
  <Block id="passatempos:beer_barrel" x="-2" y="0" z="0" p:facing="north" p:stage="2" />
</GameScene>

Open, fermenting and ready.

## Fermenting

1. Right-click with hops, wheat and bottles. Each click adds what fits, up to four of each.
2. With four of each, the barrel seals itself. For a smaller batch, right-click empty-handed. Leftovers stay for the next one.
3. Wait one world day. Sleeping speeds it up, and it continues while you are away. Right-click to see the time left.
4. A mug appears under the tap. Collect the beers with an empty hand.

To undo before sealing, sneak and right-click empty-handed. Breaking the barrel returns its contents but ends the batch.

## Farm Beer

Restores 3 hunger points, grants Absorption for 1 minute and returns the bottle. Sell 2 for one emerald in the [sales box](sales_box.md) or serve them on the [farm table](farm_table.md). Drinks do not count in the [food diary](food_diary.md).

## Automation

Hoppers fill it from the top and sides and collect beer from below. With hoppers, a batch only starts with four of each ingredient. If nothing happens, check all three ingredients and that the daylight cycle rule is on.
