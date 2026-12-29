---
navigation:
  title: Cotton Fabric
  icon: passatempos:cotton_fabric
  parent: passatempos:rural.md
item_ids:
  - passatempos:cotton_fabric
  - passatempos:cotton_curtain
  - passatempos:cotton_cushion
  - passatempos:tablecloth
---

# Cotton Fabric

Four [cotton](cotton.md) make two pieces of fabric. Use them to dress the house.

<Recipe id="passatempos:cotton_fabric" />

<GameScene zoom="2">
  <Block id="passatempos:farm_path" x="0" y="0" z="0" />
  <Block id="passatempos:farm_path" x="1" y="0" z="0" />
  <Block id="passatempos:farm_path" x="-1" y="0" z="0" />
  <Block id="minecraft:oak_planks" x="-1" y="1" z="1" />
  <Block id="minecraft:glass_pane" x="0" y="1" z="1" p:east="true" p:west="true" />
  <Block id="minecraft:glass_pane" x="0" y="2" z="1" p:east="true" p:west="true" />
  <Block id="minecraft:oak_planks" x="1" y="1" z="1" />
  <Block id="minecraft:oak_planks" x="1" y="2" z="1" />
  <Block id="minecraft:oak_planks" x="-1" y="2" z="1" />
  <Block id="passatempos:cotton_curtain" x="0" y="2" z="0" p:facing="north" p:open="true" p:rod="true" p:hem="false" />
  <Block id="passatempos:cotton_curtain" x="0" y="1" z="0" p:facing="north" p:open="true" p:rod="false" p:hem="true" />
  <Block id="passatempos:farm_table" x="1" y="1" z="0" p:facing="north" p:cloth="true" />
  <Block id="passatempos:cotton_cushion" x="-1" y="1" z="0" p:facing="north" />
</GameScene>

## Curtain

<Recipe id="passatempos:cotton_curtain" />

Place it on a wall or in front of a window. Stack curtains facing the same way to cover tall windows: only the top one shows the rod. Right-click to open or close the whole column. Without backing or a curtain above, it falls.

## Tablecloth

<Recipe id="passatempos:tablecloth" />

Right-click the [farm table](farm_table.md) with it. All four corners still serve food. To remove it, sneak and right-click empty-handed.

## Cushion

<Recipe id="passatempos:cotton_cushion" />

Place it on the floor and right-click to sit. Sneak to stand up. It needs free space above.
