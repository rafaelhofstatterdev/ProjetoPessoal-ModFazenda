---
navigation:
  title: Mina dos gnomos
  icon: passatempos:mine_controller
  parent: passatempos:index.md
item_ids:
  - passatempos:mine_controller
---

# Mina dos gnomos

Os gnomos moram num morrinho do jardim e buscam o minério que você escolher, um pouco por noite. Não pedem comida, ferramenta nem combustível.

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

## Construir

Use a [Planta da mina](mine_plan.md) ou monte à mão seguindo a cena. São 34 [pedras do morro](gnome_rock.md), 1 placa, 1 [chalezinho](gnome_house.md), 1 [trilho](gnome_cart.md) e 1 [parada do carrinho](gnome_cart.md). A placa fica sobre a entrada, um bloco acima do chão, virada para fora. As pedras tomam a forma da cena em até 10 segundos depois que a placa estiver no lugar.

<Recipe id="passatempos:mine_controller" />

## Escolher o minério

1. Clique na placa com uma amostra: o minério bruto, a barra, a gema ou o bloco de minério. Uma unidade fica exposta e não é gasta.
2. Clique com outra amostra para trocar. A anterior volta para você.
3. Agache e clique com a mão vazia para retirar a amostra e dar folga aos gnomos.

Para pedir diamante, é preciso já ter achado um.

## Rendimento por noite

- **Cobre e carvão:** 6 com 1 gnomo, 24 com 4.
- **Ferro:** 4 com 1 gnomo, 16 com 4.
- **Redstone, lápis-lazúli e quartzo:** 3 com 1 gnomo, 12 com 4.
- **Ouro e metais brutos de outros mods:** 2 com 1 gnomo, 8 com 4.
- **Esmeralda:** 1 a cada 4 noites com 1 gnomo, 1 com 4.
- **Diamante:** 1 a cada 8 noites com 1 gnomo, 1 a cada 2 noites com 4.

Dormir também conta. A produção chega ao [carrinho](gnome_cart.md) ao amanhecer. O metal vem bruto e precisa ser fundido.

## Atrair mais gnomos

Um gnomo se muda quando o morro fica pronto. Enfeites diferentes a até 8 blocos trazem os outros: 4 tipos para o segundo, 8 para o terceiro e 12 para o quarto.

- Contam flores (até 4 tipos), lanternas, velas, vasos, fogueiras, abóboras, colmeias, sino e fardo de feno.
- Do Passatempos contam placa de cultivo, caixa de colheita, espantalho, cerca, caminho, banco, barril, mesa, carroça, almofada, barril de cerveja, banca, composteira, treliça, [quadro de encomendas](order_board.md) as [decorações dele](order_prizes.md) e as [lembranças dos gnomos](gnome_visits.md).
- Repetir o mesmo enfeite não soma. Cores e variações da mesma peça contam como uma só.

## O dia dos gnomos

De manhã o carrinho sai do túnel e os gnomos passeiam pelo jardim e pelo morro. À noite eles entram com lanternas, e dá para ouvir as picaretas. Eles são só moradores: não atacam, não morrem e não atrapalham a passagem. De vez em quando, um deles [visita quem dorme por perto](gnome_visits.md).

## Se não render

- Clique na placa. Ela mostra o minério, o ritmo, os gnomos e os enfeites, ou a posição da peça que falta.
- Confira se há espaço no carrinho. Com ele cheio, os gnomos param e nada se perde.
- A área precisa estar carregada ao amanhecer. Ao voltar de viagem, a mina entrega no máximo três noites de trabalho.
- A primeira entrega vem no amanhecer seguinte ao fim da obra.
