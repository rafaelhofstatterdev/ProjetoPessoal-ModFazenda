# Regras permanentes de colaboração — Passatempos

Estas regras se aplicam a todas as tarefas neste repositório.

## Antes de desenvolver

- Sempre que Rafael fizer uma solicitação, realize uma etapa inicial de perguntas interativas sobre as decisões relevantes, utilizando o recurso de perguntas de múltipla escolha quando disponível.
- Aguarde as respostas antes de iniciar o desenvolvimento. Use-as para definir o escopo, o comportamento esperado e as decisões de design.
- Durante a fase de planejamento do mod, mantenha o trabalho em discussão, análise crítica e definição de requisitos até que Rafael autorize explicitamente o desenvolvimento.

## Ao concluir uma tarefa

- Trabalhe em uma branch específica para cada tarefa de desenvolvimento ou documentação.
- Verifique as alterações e execute os testes pertinentes, quando aplicável.
- Em toda entrega, mantenha o perfil local do CurseForge “Passatempos — Testes” atualizado com o último JAR validado. Execute `./gradlew build` com o caminho da instância em `.curseforge-profile` e confira se `mods/passatempos.jar` corresponde ao build. Preserve os mundos, configurações, JEI e GuideME. Reinicie o jogo para validar alterações no mod.
- Sempre envie ao Rafael capturas reais do que foi feito, de preferência dentro do mundo criativo de testes. Verifique se mostram a mudança e omita dados pessoais. Se a captura estiver bloqueada, explique o motivo e indique o que falta validar.
- Faça commit, publique a branch e abra um pull request no GitHub ao concluir cada entrega com alterações versionáveis. Informe o link ao Rafael.
- Em discussões exclusivamente conceituais, sem arquivos alterados, mantenha a discussão no chat até que Rafael solicite registrar uma decisão no repositório.
- Ao concluir qualquer tarefa ou etapa de planejamento, apresente cinco opções distintas, concretas e relevantes de próximos passos para o projeto. Antes de desenvolver a opção escolhida, faça perguntas interativas sobre as decisões necessárias.
- Utilize o GitHub CLI (`gh`) para operações no GitHub.

## GuideME como wiki completa do Passatempos

- Toda entrega que adicionar, alterar ou remover conteúdo deve atualizar o GuideME na mesma branch, em português do Brasil e inglês. Documente inclusive mecânicas sem item ou receita, controles, requisitos, obtenção, fabricação, montagem, funcionamento, usos, bônus, limitações, automação e solução de problemas aplicáveis.
- Mantenha os primeiros passos e os capítulos por tema. Cada cultivo, equipamento e estrutura deve ter página própria, ícone, vínculos de itens e links relacionados. Inclua receitas visuais para todas as receitas e cenas 3D para montagens quando aplicáveis. Explique processos especiais passo a passo.
- Execute GuideCoverageTest pelo build e confira no jogo as páginas afetadas. Atualize as verificações ao introduzir novos formatos de itens ou receitas. Revise a precisão dos dois textos mesmo quando os testes passarem.
