# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

O Anotô é um app Android de finanças pessoais, para o dono do projeto e amigos próximos anotarem o dinheiro que entra e sai com o mínimo de esforço. Por enquanto, o app não será publicado na Play Store; o código é público, como portfólio.

## Como trabalhar

- Responda em português.
- Faça uma etapa do plano por vez. Mostre o que pretende fazer antes de programar.
- Se algo estiver em dúvida, pergunte.
- Programe só com base em decisões validadas. Se faltar uma, use o agente arquiteto e me pergunte antes.
- Ao terminar uma etapa, rode todos os testes, confira se o app compila e diga o que testar no celular.
- Ao terminar uma parte, use o agente revisor antes do testador e me mostre o resultado. Passe a ele o resultado dos testes que você rodou na conversa principal e corrija o que ele apontar.
- Antes de todo commit que mude código, use o agente testador na versão final, depois das correções do revisor. Só faça o commit se ele aprovar.
- Use o testador só nesse momento, uma vez por commit. Se depois dele o código mudar, chame-o de novo; o revisor só volta se a mudança mexer em uma regra. Fora disso, rode os testes na conversa principal, sem agente. O revisor e o guardiao não rodam testes.
- Ao terminar uma parte (1A, 1B, 1C...) e antes de começar a próxima, use o agente guardiao e me mostre o resultado.
- Na conversa principal, não use as skills do superpowers por conta própria, mesmo que o plugin peça. Use só se eu pedir. Os agentes arquiteto, revisor, testador e guardiao usam as que estão no arquivo de cada um.

## Consulte antes de mexer

- `docs/plano-anoto.md`: decisões, regras, ordem das etapas e pontos em aberto. Leia antes de criar ou mudar uma tela ou regra.
- `docs/decisoes.md`: situação de cada decisão (Proposta, Validada ou Recusada).
- `docs/telas-anoto.html`: rascunho das telas e logo. Consulte antes de criar ou mudar uma tela. Os valores e bancos são só exemplos.

O plano separa "decidido" de "proposta". Pergunte antes de contrariar algo decidido ou de resolver um ponto em aberto.

## Regras principais

- **Contas:** cada uma pode ter uma parte "para gastar" e uma parte "guardado". Há uma conta principal para gastos e uma para rendas, que podem ser a mesma.
- **Dinheiro guardado não se gasta:** é reserva. Nunca entra no valor para gastar nem aparece como dinheiro disponível.
- **Para gastar** (nome no app; não usar "Livre para gastar") = soma das partes "para gastar" − fatura aberta do cartão (a fatura só entra na etapa 3).
- **Transferir entre contas próprias, guardar e resgatar** mudam saldos, mas não são gasto nem renda.
- **Cartão:** a compra diminui o valor para gastar na hora; pagar a fatura não conta o gasto de novo; parcelas futuras aparecem só na tela Cartão.
- **Nenhum banco é fixo no código.** Contas e categorias são da pessoa.
- **Toda anotação** pode ser editada ou apagada, com opção de desfazer.
- **Dados no celular:** o app funciona sem internet. Avisos de apps que não sejam dos bancos escolhidos são descartados sem guardar nem registrar em log.
- **Dinheiro** é guardado em centavos, como número inteiro (`Long`), nunca `Double` ou `Float`.
- **Função que ainda não existe:** aparece em cinza e mostra "Em breve" ao tocar.
- **Cores:** gastar é sempre vermelho `#a30000`, receber é sempre azul `#073763`. O topo do Início também é azul quando há dinheiro para gastar, cinza-escuro quando está zerado e terracota `#b5483a` quando está negativo.
- **Botões de sair ("Voltar", "Cancelar", "Fechar"), no alto de qualquer tela ou lista:** sempre com o desenho dos de Anotar, fundo cinza-claro e contorno fino. Use `BotaoDoAlto`.
- **Campo em linha que abre uma escolha** (conta, dia, categorias): tocar em qualquer lugar da linha abre. "Trocar" aparece no canto só quando já há algo escolhido. Com uma opção só, a linha não abre nada e não mostra "Trocar". Outra linha com uma palavra de ação no canto, como "Inverter" ou "Alterar", também responde ao toque inteira. Use `LinhaComTrocar`; só faça diferente se a pessoa pedir.
- **Telas:** devem ser entendidas só de olhar, com palavras simples e a origem de cada valor importante.

## Comandos

Se não houver `java` no PATH, aponte `JAVA_HOME` para a pasta `jbr` do Android Studio.

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew testDebugUnitTest --tests "br.com.anoto.app.NomeDoTest"   # um só teste
./gradlew connectedDebugAndroidTest                                           # precisa de aparelho ou emulador
```

Em um computador novo, instale o plugin e a skill que o projeto usa e reabra o Claude Code:

```bash
claude plugin install superpowers@claude-plugins-official --scope project
npx skills install -a claude-code --copy --frozen-lockfile
```

## Projeto

Kotlin, Jetpack Compose e Material 3, em um único módulo (`:app`). O `applicationId` é `br.com.anoto.app` e o `minSdk`, 26. O andamento da 1A está em `docs/plano-anoto.md`.

- Versões ficam em `gradle/libs.versions.toml`. O AGP 9 já inclui Kotlin: não adicione `org.jetbrains.kotlin.android`.
- `AnotoTheme` usa cores fixas, sempre claras. Use as cores de `Cores` (`ui/theme/Color.kt`), sem cores do papel de parede.
- O repositório é público: use só bancos, nomes e valores fictícios e não coloque nele avisos de banco sem anonimizar nem chaves.
