---
navigation:
  title: Visitas dos gnomos
  icon: passatempos:painted_mushroom
  parent: passatempos:mine_controller.md
item_ids:
  - passatempos:painted_mushroom
  - passatempos:wooden_gnome
  - passatempos:gnome_door
  - passatempos:gnome_note
  - passatempos:gnome_table
---

# Visitas dos gnomos

Cerca de uma vez por semana, um gnomo da [mina](mine_controller.md) deixa um embrulho com um bilhete ao lado da sua cama. Ninguém vê a visita.

<GameScene zoom="4" interactive={true}>
  <Block id="minecraft:red_bed" p:facing="north" p:part="foot" x="0" y="0" z="1" />
  <Block id="minecraft:red_bed" p:facing="north" p:part="head" x="0" y="0" z="0" />
  <Block id="passatempos:gnome_parcel" p:facing="east" x="1" y="0" z="0" />
</GameScene>

## Receber uma visita

1. Tenha uma [mina dos gnomos](mine_controller.md) pronta a até 64 blocos da cama. Um gnomo já basta.
2. Durma até amanhecer. A noite da visita é sorteada para cada jogador a cada semana de 7 dias.
3. Clique no embrulho para receber o presente e ler o bilhete.

Se você não dormir na noite sorteada, o gnomo vem na próxima noite que você dormir na mesma semana. O embrulho espera até ser aberto. Quebrar também solta o presente, mas o bilhete se perde.

## Presentes

Cada embrulho traz um destes:

- **Sementes, o mais comum:** uma ou duas da estação, às vezes com estrela amarela e, raramente, roxa.
- **Flores:** três diferentes. Plantadas perto da mina, contam como enfeite.
- **Miudezas da mina:** o que um gnomo consegue em uma noite do minério exposto na placa. Com diamante, esmeralda ou placa vazia, vêm sementes no lugar.
- **Lembrança:** uma das três decorações abaixo. Enquanto faltar alguma, ela não se repete.

## Lembranças

<GameScene zoom="4" interactive={true}>
  <Block id="passatempos:painted_mushroom" p:facing="north" x="1" y="0" z="0" />
  <Block id="passatempos:wooden_gnome" p:facing="north" x="0" y="0" z="0" />
  <Block id="minecraft:oak_log" x="-1" y="0" z="1" />
  <Block id="passatempos:gnome_door" p:facing="north" x="-1" y="0" z="0" />
</GameScene>

- **Cogumelo pintado:** ilumina de leve, no nível 7.
- **Gnominho de madeira:** enfeite para mesa, jardim ou prateleira.
- **Portinha de gnomo:** vai na lateral de um bloco, como um tronco, e precisa de apoio atrás.

Elas só vêm dos gnomos e não têm receita. Cada uma também conta como enfeite para a mina.

Dizem que os gnomos sentem de longe o cheiro de comida bem-feita, ainda mais quando a mesa está posta no jardim.

## Se ninguém aparecer

- Clique na placa da mina. Se ela apontar uma peça que falta, os gnomos ainda não moram lá.
- Durma a noite inteira. Sair da cama antes não conta.
- Deixe um espaço livre com piso firme ao lado da cama. Sem espaço, o presente vai direto para o inventário e o bilhete abre na hora.
