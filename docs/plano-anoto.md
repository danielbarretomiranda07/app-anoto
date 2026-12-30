# Plano do app Anotô

Atualizado em 30 de dezembro de 2026. O que ainda é sugestão está marcado como proposta.

[Telas e logo](telas-anoto.html) (baixe e abra no navegador)

## O que o app resolve

O Anotô ajuda a anotar todo o dinheiro que entra e sai, pelo celular, com o mínimo de esforço. É um app para uso próprio e de pessoas próximas, sem publicação na Play Store por enquanto. O código é público, como portfólio.

O app começa do zero, sem importar dados antigos. Ele precisa evitar dois problemas comuns em apps de finanças: dar trabalho para começar e ter telas difíceis de entender.

## Decidido

- **Nome:** Anotô, por enquanto. A identificação interna é `br.com.anoto.app`.
- **Logo:** o sinal de certo, com um traço vermelho e um azul, em versão grossa.
- **Cores:** gastar é vermelho (#a30000) e receber é azul (#073763). O topo do Início é azul quando há dinheiro livre para gastar e cinza-escuro quando está zerado ou negativo. Se estiver negativo, mostra "Passou R$ X".
- **Celular:** Android 8 ou mais novo.
- **Contas livres:** cada pessoa cadastra as contas que usa. Nenhum banco é fixo no app.
- **Duas partes por conta:** cada conta pode ter uma parte "para gastar" e uma parte "guardado". Assim, quem usa um banco só para tudo é atendido, e quem separa por banco também.
- **Conta principal:** há uma para gastos e uma para rendas, que podem ser a mesma. A primeira conta cadastrada vira a principal das duas. Anotar já vem com ela, e um toque permite trocar.
- **Categorias livres:** algumas já vêm prontas, e cada pessoa pode criar outras de gasto e de renda.
  - Prontas de gasto: Alimentação, Transporte, Casa, Saúde, Educação, Lazer, Pessoal, Compras, Estética, Financeiro, Presente e Outros.
  - Prontas de renda: Trabalho, Extra, Venda, Investimento, Governo, Presente, Reembolso e Outros.
  - Anotar mostra as duas primeiras de cada lista e o botão "Mais", no lugar de "Outras". Ele abre a lista completa, e a categoria escolhida aparece marcada em Anotar.
- **Saldo inicial:** o valor informado no Primeiro uso é o ponto de partida de cada conta. Não é anotação nem renda. No fim de "Ver todas", uma linha "Começou com" mostra esse valor para cada parte de cada conta. Tocar nela permite corrigir o valor, com opção de desfazer, mas não apagar. A correção refaz o saldo e não cria "Gastos sem anotação" nem "Renda sem anotação".
- **Livre para gastar:** a soma das partes "para gastar", menos a fatura aberta do cartão.
- **Compra no cartão:** diminui o livre para gastar na hora. As parcelas futuras aparecem só na tela Cartão.
- **Transferir:** um botão em Contas serve para mover dinheiro entre contas, guardar e resgatar. Anotar mantém a opção Guardar.
- **Acertar saldo:** fica em Contas e no menu lateral. A pessoa informa quanto tem de verdade, e o app registra a diferença: se faltar dinheiro, como "Gastos sem anotação"; se sobrar, como "Renda sem anotação". Esses ajustes não têm categoria nem necessidade ou desejo e aparecem separados na tela Mês.
- **Volta depois de uma pausa:** a tela aparece sozinha após 7 dias sem anotar, sem depender do menu.
- **Repetir com um toque:** mostra até 3 gastos: os mais anotados nos últimos 30 dias, com o mesmo nome e a mesma categoria, a partir de 2 vezes. Em caso de empate, vem primeiro o mais recente. Tocar abre Anotar já preenchido com o valor, a categoria, a conta e a necessidade ou desejo da última vez, e com a data de hoje. Nada é salvo até tocar em Salvar. Enquanto não houver nenhum, a seção não aparece no Início.
- **Avisos do banco:** o app lê a notificação, já lança a transação e pede para confirmar os dados.
- **Navegação:** o menu de baixo tem Início, Anotar, Cartão e Mês. O menu lateral, de três barrinhas, reúne perfil e configurações.
- **Funções que ainda não existem:** aparecem em cinza e, ao tocar, mostram "Em breve".
- **Telas:** o rascunho é o ponto de partida e pode mudar durante a criação.
- **Dados de cada anotação:** cada uma, fora os ajustes de Acertar saldo, tem tipo, categoria, descrição, data, valor, conta e, nos gastos, necessidade ou desejo. A data já vem como hoje e pode ser trocada por um dia anterior, a partir do dia do Primeiro uso. A descrição é opcional; sem ela, aparece o nome da categoria.
- **Origem dos valores e palavras simples:** cada tela mostra de onde veio cada valor importante e usa palavras do dia a dia. No Início, "Não entra no livre para gastar" aparece embaixo de "Guardado".
- **Corrigir e apagar:** toda anotação pode ser editada ou apagada, com opção de desfazer. Tocar em uma anotação abre Anotar preenchido, com a opção Apagar. Depois de editar ou apagar, aparece "Desfazer" por alguns segundos. "Ver todas", no Início, abre uma lista simples com todas as anotações. Apagar uma compra parcelada apaga também as parcelas dela.
- **Virada de mês e de ano:** o saldo continua de um mês para o outro, inclusive na virada do ano. Nada zera.
- **Base do app:** Android nativo (feito só para Android, com as ferramentas do próprio sistema), porque o app precisa de autorização do Android para ler as notificações. Os dados ficam no celular, para funcionar sem internet.
- **Etapa 1 em três partes:** 1A, 1B e 1C. O que entra em cada uma está em "Ordem sugerida".

> ℹ️ Os bancos, nomes e valores das telas são fictícios.

## Telas

| Tela | Pergunta que ela responde | Etapa |
| --- | --- | --- |
| Início | Quanto posso gastar? | 1A |
| Anotar | O que entrou ou saiu agora? | 1A |
| Primeiro uso | Quanto tenho hoje, para começar? | 1A |
| Contas | Onde está o meu dinheiro? | 1B |
| Conta | Para que uso esta conta? | 1B |
| Transferir | De onde sai e para onde vai? | 1B |
| Acertar saldo | Quanto tenho de verdade? | 1B |
| Categorias | Como eu separo gastos e rendas? | 1C |
| Menu lateral | Onde ajusto o app? | 1C |
| Para confirmar | O que o app leu do banco está certo? | 2 |
| Cartão | Quanto devo na fatura e nos próximos meses? | 3 |
| Mês | Para onde foi o dinheiro? | 3 |
| Volta depois de uma pausa | Quanto tenho agora, para continuar? | 1C |

### Menu lateral

| Item | Para que serve | Etapa |
| --- | --- | --- |
| Perfil | Nome da pessoa | 1C |
| Minhas contas | Criar, renomear, esconder e definir as partes e a conta principal | 1C |
| Categorias | Criar, renomear e esconder | 1C |
| Acertar saldo | Corrigir quando o valor não bater | 1C |
| Avisos do banco | Escolher de quais bancos o app lê as notificações | 2 |
| Cartões | Dia de fechamento e de vencimento | 3 |
| Backup | Conta Google e restauração | 4 |

## Regras propostas

- Transferência entre contas próprias não é gasto nem renda. Os dois avisos viram uma só transferência.
- Mandar dinheiro para uma parte "guardado" conta como guardar, no mesmo banco ou em outro.
- Pagar a fatura diminui a conta e zera a fatura, sem contar o gasto de novo.
- O que foi lido do banco entra no saldo na hora, marcado como a confirmar.
- Quando dois avisos parecem ser do mesmo gasto, o app pergunta se é repetido.
- A categoria é sugerida pelo que a pessoa já escolheu antes, sem usar IA.
- **Parcelas:** uma compra parcelada gera uma parcela por mês, cada uma na fatura certa. Os centavos que sobram da divisão entram na última parcela, para a soma bater com o valor da compra.
- **Fatura:** cada cartão tem seu dia de fechamento e de vencimento.
- **Dinheiro guardado:** guardar e resgatar mudam o saldo das partes, mas não contam como gasto nem renda.
- **Restaurar backup:** o app não duplica o que já existe e mostra o que não conseguiu ler, sem apagar nada.

## Como construir (proposta)

Android nativo e dados no celular já estão decididos (veja "Base do app", em "Decidido"). Os itens abaixo ainda são proposta.

- **Privacidade:** o Android libera os avisos de todos os apps, então o que não for dos bancos escolhidos é descartado na hora, sem guardar.
- **Backup:** login com Google e cópia diária no Drive da pessoa quando houver novidade, com acesso só aos arquivos do próprio app.
- **Custo:** a leitura dos avisos e o backup não têm custo de uso. O app é instalado direto nos aparelhos, sem Play Store; a conta gratuita do Google para isso atende até 50 aparelhos.

## Ordem sugerida

A etapa 1 e a divisão dela em 1A, 1B e 1C estão decididas. A ordem das etapas 2 a 5 ainda é sugestão.

1. Base do app, com os dados no celular. O cartão aparece em cinza, e o livre para gastar ainda não desconta a fatura. É feita em três partes:
   - **1A:** Primeiro uso, Anotar (gasto e renda) e Início.
     - Inclui editar, apagar e desfazer anotações, e "Ver todas" no Início, para chegar às mais antigas.
     - Inclui a linha "Começou com", no fim de "Ver todas", para corrigir o saldo inicial.
     - Usa só as categorias que já vêm prontas.
     - Quem cadastrar mais de uma conta no Primeiro uso escolhe entre elas em uma lista simples, no "Trocar" de Anotar.
     - Guardar, Ver contas e o menu lateral aparecem em cinza, com "Em breve", até a parte de cada um.
   - **1B:** Contas, detalhes da conta, Transferir, Guardar e Acertar saldo. Tocar em uma conta na tela Contas abre os detalhes dela.
   - **1C:** Categorias (criar, renomear e esconder), menu lateral e Volta depois de uma pausa.
2. Leitura dos avisos do primeiro banco e tela Para confirmar.
3. Cartão com parcelas e tela Mês.
4. Login com Google, backup e restauração.
5. Avisos dos outros bancos que as pessoas usarem.

Ficam para depois: conexão direta com bancos e metas.

Ideias novas vão para [ideias.md](ideias.md) e só entram neste plano entre uma parte e outra.

## Em aberto

- **Antes de programar Anotar (1A):** a categoria e a opção necessidade ou desejo já vêm marcadas, ou a pessoa precisa escolher?
- **Antes da 1B:** como adicionar uma conta depois do Primeiro uso? Hoje isso só está previsto em Minhas contas, no menu lateral (1C).
- Juntar exemplos de avisos de cada banco, sempre sem nomes nem dados pessoais, para ensinar o app a ler.
- Definir os dias de fechamento e vencimento do cartão, se o app precisa de dinheiro de terceiros e se a reserva de emergência fica separada da de investimento.
