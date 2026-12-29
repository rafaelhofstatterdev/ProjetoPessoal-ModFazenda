---
navigation:
  title: Barril de cerveja
  icon: passatempos:beer_barrel
  parent: passatempos:kitchen.md
item_ids:
  - passatempos:beer_barrel
  - passatempos:farm_beer
---

# Barril de cerveja

Transforme [lúpulo](hops.md) e trigo em cerveja. Cada porção usa 1 lúpulo, 1 trigo e 1 frasco de vidro. O barril recebe até quatro porções.

<Recipe id="passatempos:beer_barrel" />

<GameScene zoom="3">
  <Block id="passatempos:beer_barrel" x="2" y="0" z="0" p:facing="north" p:stage="0" />
  <Block id="passatempos:beer_barrel" x="0" y="0" z="0" p:facing="north" p:stage="1" />
  <Block id="passatempos:beer_barrel" x="-2" y="0" z="0" p:facing="north" p:stage="2" />
</GameScene>

Aberto, fermentando e pronto.

## Fermentação

1. Clique com lúpulo, trigo e frascos. Cada clique coloca o que couber, até quatro de cada.
2. Com quatro de cada, o barril fecha sozinho. Para uma leva menor, clique com a mão vazia. O que sobrar fica para a próxima.
3. Espere um dia do mundo. Dormir adianta a fermentação, que também avança longe dali. Clique para ver quanto falta.
4. Uma caneca aparece sob a torneira. Retire as cervejas com a mão vazia.

Para desfazer antes de fechar, agache e clique com a mão vazia. Quebrar o barril devolve o que estiver dentro, mas interrompe a leva.

## Cerveja da fazenda

Recupera 3 pontos de fome, dá Absorção por 1 minuto e devolve o frasco. Venda 2 por uma esmeralda na [caixa de vendas](sales_box.md) ou sirva na [mesa rural](farm_table.md). Bebidas não contam no [diário alimentar](food_diary.md).

## Automação

Funis abastecem por cima e pelos lados e retiram a cerveja por baixo. Com funis, a leva só começa com quatro de cada ingrediente. Se nada acontecer, confira os três ingredientes e se a regra do ciclo do dia está ativa.
