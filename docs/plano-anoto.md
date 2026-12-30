# Plano do app Anotô

Atualizado em 30 de dezembro de 2026. O que ainda é sugestão está marcado como proposta.

[Telas e logo](telas-anoto.html) (baixe e abra no navegador)

## O que o app resolve

O Anotô ajuda a anotar todo o dinheiro que entra e sai, pelo celular, com o mínimo de esforço. É um app para uso próprio e de pessoas próximas, sem publicação na Play Store por enquanto. O código é público, como portfólio.

O app começa do zero, sem importar dados antigos. Ele precisa evitar dois problemas comuns em apps de finanças: dar trabalho para começar e ter telas difíceis de entender.

## Decidido

- **Nome:** Anotô, por enquanto. A identificação interna é `br.com.anoto.app`.
- **Logo:** o sinal de certo, com um traço vermelho e um azul, em versão grossa.
- **Cores:** gastar é vermelho (#a30000) e receber é azul (#073763). O topo do Início é azul quando há dinheiro livre para gastar.
- **Celular:** Android 8 ou mais novo.
- **Contas livres:** cada pessoa cadastra as contas que usa. Nenhum banco é fixo no app.
- **Duas partes por conta:** cada conta pode ter uma parte "para gastar" e uma parte "guardado". Assim, quem usa um banco só para tudo é atendido, e quem separa por banco também.
- **Conta principal:** há uma para gastos e uma para rendas, que podem ser a mesma. A primeira conta cadastrada vira a principal das duas. Anotar já vem com ela, e um toque permite trocar.
- **Categorias livres:** algumas já vêm prontas, e cada pessoa pode criar outras de gasto e de renda.
- **Livre para gastar:** a soma das partes "para gastar", menos a fatura aberta do cartão.
- **Compra no cartão:** diminui o livre para gastar na hora. As parcelas futuras aparecem só na tela Cartão.
- **Transferir:** um botão em Contas serve para mover dinheiro entre contas, guardar e resgatar. Anotar mantém a opção Guardar.
- **Acertar saldo:** fica em Contas e no menu lateral. A pessoa informa quanto tem de verdade, e o app registra a diferença.
- **Repetir com um toque:** abre Anotar já preenchido. Nada é salvo até tocar em Salvar.
- **Avisos do banco:** o app lê a notificação, já lança a transação e pede para confirmar os dados.
- **Navegação:** o menu de baixo tem Início, Anotar, Cartão e Mês. O menu lateral, de três barrinhas, reúne perfil e configurações.
- **Funções que ainda não existem:** aparecem em cinza e, ao tocar, mostram "Em breve".
- **Telas:** o rascunho é o ponto de partida e pode mudar durante a criação.

> ℹ️ Os bancos, nomes e valores das telas são fictícios.

## Telas

| Tela | Pergunta que ela responde | Etapa |
| --- | --- | --- |
| Início | Quanto posso gastar? | 1 |
| Anotar | O que entrou ou saiu agora? | 1 |
| Primeiro uso | Quanto tenho hoje, para começar? | 1 |
| Contas | Onde está o meu dinheiro? | 1 |
| Conta | Para que uso esta conta? | 1 |
| Transferir | De onde sai e para onde vai? | 1 |
| Acertar saldo | Quanto tenho de verdade? | 1 |
| Categorias | Como eu separo gastos e rendas? | 1 |
| Menu lateral | Onde ajusto o app? | 1 |
| Para confirmar | O que o app leu do banco está certo? | 2 |
| Cartão | Quanto devo na fatura e nos próximos meses? | 3 |
| Mês | Para onde foi o dinheiro? | 3 |
| Volta depois de uma pausa | Quanto tenho agora, para continuar? | A definir |

### Menu lateral

| Item | Para que serve | Etapa |
| --- | --- | --- |
| Perfil | Nome da pessoa | 1 |
| Minhas contas | Criar, renomear, esconder e definir as partes e a conta principal | 1 |
| Categorias | Criar, renomear e esconder | 1 |
| Acertar saldo | Corrigir quando o valor não bater | 1 |
| Avisos do banco | Escolher de quais bancos o app lê as notificações | 2 |
| Cartões | Dia de fechamento e de vencimento | 3 |
| Backup | Conta Google e restauração | 4 |

## Regras propostas

- Cada anotação tem tipo, categoria, descrição, data, valor, conta e, nos gastos, necessidade ou desejo.
- Transferência entre contas próprias não é gasto nem renda. Os dois avisos viram uma só transferência.
- Mandar dinheiro para uma parte "guardado" conta como guardar, no mesmo banco ou em outro.
- Pagar a fatura diminui a conta e zera a fatura, sem contar o gasto de novo.
- O que foi lido do banco entra no saldo na hora, marcado como a confirmar.
- Quando dois avisos parecem ser do mesmo gasto, o app pergunta se é repetido.
- Ao acertar o saldo, o que falta é registrado como gastos sem anotação.
- A tela de volta aparece sozinha depois de uma pausa, sem depender do menu.
- A categoria é sugerida pelo que a pessoa já escolheu antes, sem usar IA.
- Cada tela mostra de onde veio cada valor importante e usa palavras do dia a dia.
- **Parcelas:** uma compra parcelada gera uma parcela por mês, cada uma na fatura certa. Os centavos que sobram da divisão entram na última parcela, para a soma bater com o valor da compra.
- **Fatura:** cada cartão tem seu dia de fechamento e de vencimento.
- **Corrigir e apagar:** toda anotação pode ser editada ou apagada, com opção de desfazer. Apagar uma compra parcelada apaga também as parcelas dela.
- **Dinheiro guardado:** guardar e resgatar mudam o saldo das partes, mas não contam como gasto nem renda.
- **Virada de ano:** o saldo de dezembro continua em janeiro.
- **Restaurar backup:** o app não duplica o que já existe e mostra o que não conseguiu ler, sem apagar nada.

## Como construir (proposta)

- **App Android nativo**, porque o app precisa de autorização do Android para ler as notificações.
- **Dados no próprio celular**, para funcionar sem internet.
- **Privacidade:** o Android libera os avisos de todos os apps, então o que não for dos bancos escolhidos é descartado na hora, sem guardar.
- **Backup:** login com Google e cópia diária no Drive da pessoa quando houver novidade, com acesso só aos arquivos do próprio app.
- **Custo:** a leitura dos avisos e o backup não têm custo de uso. O app é instalado direto nos aparelhos, sem Play Store; a conta gratuita do Google para isso atende até 50 aparelhos.

## Ordem sugerida

1. Primeiro uso, Anotar, Início, Contas, Transferir, Acertar saldo, Categorias e menu lateral, com os dados no celular. O cartão aparece em cinza, e o livre para gastar ainda não desconta a fatura.
2. Leitura dos avisos do primeiro banco e tela Para confirmar.
3. Cartão com parcelas e tela Mês.
4. Login com Google, backup e restauração.
5. Avisos dos outros bancos que as pessoas usarem.

Ficam para depois: conexão direta com bancos e metas.

## Em aberto

- Qual cor o topo do Início usa quando o livre para gastar está zerado ou negativo.
- Em qual etapa entra a tela Volta depois de uma pausa, e depois de quantos dias sem anotar ela aparece.
- Juntar exemplos de avisos de cada banco, sempre sem nomes nem dados pessoais, para ensinar o app a ler.
- Definir os dias de fechamento e vencimento do cartão, se o app precisa de dinheiro de terceiros e se a reserva de emergência fica separada da de investimento.
