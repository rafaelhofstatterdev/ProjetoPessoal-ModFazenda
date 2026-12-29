---
navigation:
  title: Gnome Mine
  icon: passatempos:mine_controller
  parent: passatempos:index.md
item_ids:
  - passatempos:mine_controller
---

# Gnome Mine

The gnomes live in a small garden hill and fetch the ore you choose, a little every night. They need no food, tools or fuel.

<GameScene zoom="2" interactive={true}>
  <Block id="passatempos:gnome_cart" p:facing="north" x="0" y="0" z="-2" />
  <Block id="passatempos:gnome_rail" p:facing="north" x="0" y="0" z="-1" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="corner" x="2" y="0" z="0" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="flowers" x="1" y="0" z="0" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="tunnel" x="0" y="0" z="0" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="ledge" x="-1" y="0" z="0" />
  <Block id="passatempos:gnome_rock" p:facing="west" p:form="corner" x="-2" y="0" z="0" />
  <Block id="passatempos:gnome_rock" p:facing="east" p:form="ledge" x="2" y="0" z="1" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="core" x="1" y="0" z="1" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="core" x="0" y="0" z="1" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="core" x="-1" y="0" z="1" />
  <Block id="passatempos:gnome_rock" p:facing="west" p:form="ledge" x="-2" y="0" z="1" />
  <Block id="passatempos:gnome_rock" p:facing="east" p:form="ledge" x="2" y="0" z="2" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="core" x="1" y="0" z="2" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="core" x="0" y="0" z="2" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="core" x="-1" y="0" z="2" />
  <Block id="passatempos:gnome_rock" p:facing="west" p:form="flowers" x="-2" y="0" z="2" />
  <Block id="passatempos:gnome_rock" p:facing="east" p:form="flowers" x="2" y="0" z="3" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="core" x="1" y="0" z="3" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="core" x="0" y="0" z="3" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="core" x="-1" y="0" z="3" />
  <Block id="passatempos:gnome_rock" p:facing="west" p:form="flowers" x="-2" y="0" z="3" />
  <Block id="passatempos:gnome_rock" p:facing="east" p:form="corner" x="2" y="0" z="4" />
  <Block id="passatempos:gnome_rock" p:facing="south" p:form="flowers" x="1" y="0" z="4" />
  <Block id="passatempos:gnome_rock" p:facing="south" p:form="ledge" x="0" y="0" z="4" />
  <Block id="passatempos:gnome_rock" p:facing="south" p:form="ledge" x="-1" y="0" z="4" />
  <Block id="passatempos:gnome_rock" p:facing="south" p:form="corner" x="-2" y="0" z="4" />
  <Block id="passatempos:mine_controller" p:facing="north" x="0" y="1" z="0" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="corner" x="1" y="1" z="1" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="core" x="0" y="1" z="1" />
  <Block id="passatempos:gnome_rock" p:facing="west" p:form="corner" x="-1" y="1" z="1" />
  <Block id="passatempos:gnome_rock" p:facing="east" p:form="flowers" x="1" y="1" z="2" />
  <Block id="passatempos:gnome_rock" p:facing="north" p:form="core" x="0" y="1" z="2" />
  <Block id="passatempos:gnome_rock" p:facing="west" p:form="ledge" x="-1" y="1" z="2" />
  <Block id="passatempos:gnome_rock" p:facing="east" p:form="corner" x="1" y="1" z="3" />
  <Block id="passatempos:gnome_rock" p:facing="south" p:form="flowers" x="0" y="1" z="3" />
  <Block id="passatempos:gnome_rock" p:facing="south" p:form="corner" x="-1" y="1" z="3" />
  <Block id="passatempos:gnome_house" p:facing="north" x="0" y="2" z="2" />
</GameScene>

## Building

Use the [Mine Blueprint](mine_plan.md) or build by hand following the scene. It takes 34 [hill rocks](gnome_rock.md), 1 plaque, 1 [cottage](gnome_house.md), 1 [track](gnome_cart.md) and 1 [cart stop](gnome_cart.md). The plaque sits above the entrance, one block over the ground, facing out. The rocks take the shape shown within 10 seconds once the plaque is in place.

<Recipe id="passatempos:mine_controller" />

## Choosing the ore

1. Right-click the plaque with a sample: the raw ore, ingot, gem or ore block. One unit is displayed and never spent.
2. Click with another sample to swap. The previous one returns to you.
3. Sneak and click empty-handed to take the sample back and give the gnomes time off.

To ask for diamonds you must have found one first.

## Output per night

- **Copper and coal:** 6 with 1 gnome, 24 with 4.
- **Iron:** 4 with 1 gnome, 16 with 4.
- **Redstone, lapis lazuli and quartz:** 3 with 1 gnome, 12 with 4.
- **Gold and raw metals from other mods:** 2 with 1 gnome, 8 with 4.
- **Emerald:** 1 every 4 nights with 1 gnome, 1 with 4.
- **Diamond:** 1 every 8 nights with 1 gnome, 1 every 2 nights with 4.

Sleeping counts too. The output reaches the [cart](gnome_cart.md) at sunrise. Metals come raw and need smelting.

## Attracting more gnomes

One gnome moves in when the hill is complete. Different decorations within 8 blocks bring the others: 4 kinds for the second, 8 for the third and 12 for the fourth.

- Flowers (up to 4 kinds), lanterns, candles, flower pots, campfires, pumpkins, beehives, bells and hay bales count.
- From Passatempos, the crop sign, produce crate, scarecrow, fence, path, bench, barrel, table, cart, cushion, beer barrel, seed stall, composter, trellis, [order board](order_board.md) [its decorations](order_prizes.md) and the [gnome keepsakes](gnome_visits.md) count.
- Repeating a decoration adds nothing. Colors and variants of one piece count once.

## A gnome's day

In the morning the cart leaves the tunnel and the gnomes stroll around the garden and the hill. At night they go in with lanterns, and you can hear their picks. They are only residents: they never attack, die or block your way. Now and then, one of them [visits whoever sleeps nearby](gnome_visits.md).

## If nothing arrives

- Click the plaque. It shows the ore, pace, gnomes and decorations, or the position of a missing piece.
- Check for room in the cart. When it is full the gnomes stop and nothing is lost.
- The area must be loaded at sunrise. After a trip, the mine delivers at most three nights of work.
- The first delivery comes at the sunrise after construction ends.
