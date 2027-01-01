# Plano do app Anotô

Atualizado em 1º de janeiro de 2027. O que ainda é sugestão está marcado como proposta.

[Telas e logo](telas-anoto.html) (baixe e abra no navegador). As versões anteriores ficam em [antigo](antigo/).

## O que o app resolve

O Anotô ajuda a anotar todo o dinheiro que entra e sai, pelo celular, com o mínimo de esforço. É um app para uso próprio e de pessoas próximas, sem publicação na Play Store por enquanto. O código é público, como portfólio.

O app começa do zero, sem importar dados antigos. Ele precisa evitar dois problemas comuns em apps de finanças: dar trabalho para começar e ter telas difíceis de entender.

## Decidido

- **Nome:** Anotô, por enquanto. A identificação interna é `br.com.anoto.app`.
- **Logo:** o sinal de certo, com um traço vermelho e um azul, em versão grossa.
- **Cores:** gastar é vermelho (#a30000) e receber é azul (#073763). O topo do Início é azul quando há dinheiro para gastar, cinza-escuro (#4a515b) quando está zerado e terracota (#b5483a) quando está negativo. Na 1A, o app fica sempre claro, mesmo com o celular no modo escuro.
- **Textos do topo do Início:** cada situação tem os seus. O valor negativo aparece com o sinal de menos.
  - Positivo: "Para gastar" e, embaixo do valor, "Soma das suas contas", inclusive na etapa 3, com a fatura do cartão.
  - Zerado: "Para gastar" e "Suas contas estão zeradas".
  - Negativo: "Você está devendo" e "Suas contas estão no vermelho".
- **Celular:** Android 8 ou mais novo.
- **Contas livres:** cada pessoa cadastra as contas que usa. Nenhum banco é fixo no app.
- **Duas partes por conta:** cada conta pode ter uma parte "para gastar" e uma parte "guardado". Assim, quem usa um banco só para tudo é atendido, e quem separa por banco também.
- **Conta principal:** há uma para gastos e uma para rendas, que podem ser a mesma. A primeira conta cadastrada vira a principal das duas. Anotar já vem com ela, e um toque permite trocar.
- **Categorias livres:** algumas já vêm prontas, e cada pessoa pode criar outras de gasto e de renda.
  - Prontas de gasto: Alimentação, Transporte, Casa, Saúde, Educação, Lazer, Pessoal, Compras, Estética, Financeiro, Presente e Outros.
  - Prontas de renda: Trabalho, Extra, Venda, Investimento, Governo, Presente, Reembolso e Outros.
  - Anotar mostra as duas primeiras de cada lista e o botão "Mais", no lugar de "Outras". Ele abre a lista completa, e a categoria escolhida aparece marcada em Anotar.
- **Saldo inicial:** o valor informado no Primeiro uso é o ponto de partida de cada conta. Não é anotação nem renda. Em "Ver todas", no fim de "Já aconteceram", uma linha "Começou com" mostra esse valor para cada parte de cada conta. Tocar nela permite corrigir o valor, com opção de desfazer, mas não apagar. Na parte "para gastar", há a caixa "Estou devendo nesta conta". A pergunta é "Quanto você tinha em 2 de janeiro?", com o dia em que a pessoa começou no app; com a caixa marcada, vira "Quanto você devia em...?", e no guardado, "Quanto estava guardado em...?". Sair sem salvar segue a mesma regra da edição de uma anotação. Depois de corrigir, aparece "Valor corrigido", com "Desfazer" pelo mesmo tempo das anotações. A correção refaz o saldo e não cria "Gastos sem anotação" nem "Renda sem anotação".
- **Dinheiro guardado no Primeiro uso:** é informado separado do valor para gastar, sem mostrar a soma. É reserva: não entra no valor para gastar e aparece à parte, em "Guardado", no Início.
- **Dinheiro guardado não se gasta:** é reserva. Nunca entra no valor para gastar nem aparece como dinheiro disponível. Para usar, a pessoa primeiro resgata, na 1B.
- **Conta só com dinheiro guardado:** a primeira conta precisa ter a parte "para gastar", mesmo com R$ 0,00. As outras podem ter só "guardado" e, nesse caso, não aparecem no "Trocar" de Anotar. Gasto e renda mexem só na parte "para gastar".
- **Começar com a conta negativa:** no Primeiro uso, a opção "Estou devendo nesta conta" torna negativo o valor da parte "para gastar". A parte "guardado" não pode ser negativa.
- **Nome das contas:** duas contas não podem ter o mesmo nome, sem diferenciar maiúsculas de minúsculas.
- **Valor vazio no Primeiro uso:** o app não começa e destaca o campo com "Digite o valor. Pode ser 0".
- **Para gastar:** a soma das partes "para gastar", menos a fatura aberta do cartão.
- **Compra no cartão:** diminui o valor para gastar na hora. As parcelas futuras aparecem só na tela Cartão.
- **Transferir:** um botão em Contas serve para mover dinheiro entre contas, guardar e resgatar. Anotar mantém a opção Guardar.
- **Adicionar conta:** depois do Primeiro uso, é um botão na tela Contas, na 1B.
- **Acertar saldo:** fica em Contas e no menu lateral. A pessoa informa quanto tem de verdade, e o app registra a diferença: se faltar dinheiro, como "Gastos sem anotação"; se sobrar, como "Renda sem anotação". Esses ajustes não têm categoria nem necessidade ou desejo e aparecem separados na tela Mês.
- **Volta depois de uma pausa:** a tela aparece sozinha após 7 dias sem anotar, sem depender do menu.
- **Repetir com um toque:** no Início, abaixo de "Gastei" e "Recebi", mostra os gastos anotados pelo menos 3 vezes nos últimos 30 dias, com o mesmo nome e a mesma categoria. Vêm primeiro os mais anotados e, em caso de empate, o mais recente. Maiúsculas e acentos não diferenciam o nome. Com 1 ou 2, os botões ocupam a largura da tela; com 3 ou mais, o terceiro aparece pela metade, e dá para deslizar para o lado e ver todos. Tocar abre Anotar já preenchido com o valor, a categoria, a conta e a necessidade ou desejo da última vez, e com a data de hoje. Nada é salvo até tocar em Salvar. Enquanto não houver nenhum, a seção não aparece no Início.
- **O que muda em Repetir com um toque:** o valor, a necessidade ou desejo, a conta, o dia e a caixa. O nome e a categoria ficam parados, em uma linha com "Corrigir". Tocar nela abre a última anotação daquele gasto, onde dá para mudar tudo, com um aviso de qual anotação é. Ao mudar o nome ou a categoria por ali, o alfinete passa para o gasto corrigido.
- **Escolher gastos para Repetir com um toque:** em Anotar e ao editar, só em Gasto, a caixa "Sempre mostrar em Repetir com um toque", embaixo do dia, põe o gasto na lista já na primeira vez. Os escolhidos vêm primeiro, com um alfinete no canto e os dados da última vez, e ficam até a pessoa desmarcar a caixa, mesmo depois de 30 dias sem anotar. Se o gasto só estiver agendado, o botão aparece na hora, com os dados da agendada mais próxima. Desmarcar não esconde um gasto que também entra pela regra das 3 vezes.
- **O que está agendado:** tem um calendário pequeno, com o número do dia. Nas listas, o resto da data vem ao lado, como "de janeiro". Em Repetir com um toque, ele fica no canto do botão.
- **Linhas das listas:** cada anotação ocupa três linhas: o nome; o dia; e a categoria com necessidade ou desejo.
- **Avisos do banco:** o app lê a notificação, já lança a transação e pede para confirmar os dados.
- **Avisos de outros apps:** o Android libera os avisos de todos os apps, então o que não for dos bancos escolhidos é descartado na hora, sem guardar nem registrar em log.
- **Gastei e Recebi:** no Início, dois botões do mesmo tamanho, lado a lado, abrem Anotar já em Gasto (vermelho) ou em Renda (azul). O Anotar do menu de baixo abre em Gasto.
- **Navegação:** o menu de baixo tem Início, Anotar, Cartão e Mês. O menu lateral, de três barrinhas, reúne perfil e configurações.
- **Funções que ainda não existem:** aparecem em cinza e, ao tocar, mostram "Em breve".
- **Telas:** o rascunho é o ponto de partida e pode mudar durante a criação.
- **Dados de cada anotação:** cada uma, fora os ajustes de Acertar saldo, tem tipo, categoria, descrição, data, valor, conta e, nos gastos, necessidade ou desejo. A data já vem como hoje e pode ser trocada por qualquer dia. Em um dia anterior ao Primeiro uso, o app pergunta "Muda o valor para gastar?", porque ela pode já estar no valor informado no começo. Na 1B, a pergunta vale também, em uma conta adicionada depois do Primeiro uso, para dias anteriores à criação dela e, em uma conta que passou por Acertar saldo, para dias anteriores ao acerto. Na 1C, a pergunta vale também para os dias do período sem anotar, depois da Volta depois de uma pausa. Em um dia futuro, só muda o valor quando o dia chegar; até lá, aparece no Início em "Agendadas", embaixo de "Últimas anotações", com as 3 mais próximas e, se houver outras, "Ver todas", que abre a tela "Ver todas". A descrição é opcional; sem ela, aparece o nome da categoria.
- **Trocar o tipo em Anotar:** o seletor "Gasto | Renda | Guardar" fica no alto da tela. O tipo escolhido aparece em vermelho ou azul, e o valor acompanha a cor.
- **Escolhas em Anotar:** em uma anotação nova, a categoria e a necessidade ou desejo não vêm marcadas. Salvar sem escolher não salva nem apaga nada: o app destaca o que falta, com uma frase como "Escolha a categoria". Ao trocar entre Gasto e Renda, cada tipo lembra a categoria e a necessidade ou desejo que estavam marcadas nele, e o resto continua. Editar e Repetir com um toque já vêm preenchidos.
- **Botão "i" em Anotar:** abre uma explicação curta ao lado de "Muda o valor para gastar?", do aviso de dia futuro e de necessidade ou desejo. Onde der para escolher mais de uma categoria, como no filtro, há um aviso, também com o "i".
- **Sair de Anotar sem salvar:** em uma anotação nova, "Cancelar" e o voltar do celular fazem o mesmo. Sem nada preenchido, saem direto. Com valor, descrição, categoria ou necessidade ou desejo preenchidos, mesmo que no outro tipo, o app pergunta "Descartar esta anotação?", com "Continuar anotando" e "Descartar". Em "Repetir gasto", só pergunta se o valor ou a necessidade ou desejo mudou, tanto ao sair quanto ao tocar em "Corrigir". Com uma lista ou o teclado de números aberto, o voltar do celular só fecha a lista ou o teclado.
- **Sair da edição sem salvar:** se algo mudou, o app pergunta "Sair sem salvar as mudanças?", com "Continuar editando" e "Sair sem salvar", e a anotação continua como estava. Se nada mudou, sai direto. Apagar é só pelo botão "Apagar", que antes pergunta "Apagar esta anotação?", com "Continuar editando" e "Apagar".
- **Depois de salvar:** o app volta ao Início atualizado e mostra uma mensagem curta, que some sozinha, como "Gasto anotado" ou "Renda anotada". Se o dia não for hoje, a mensagem diz qual é, como "Gasto de ontem anotado" ou "Gasto agendado para 5 de janeiro".
- **Adicionar categoria:** no fim da lista completa de categorias, em Anotar, aparece em cinza, com "Em breve", até a 1C.
- **Teclado de números em Anotar:** em uma anotação nova, abre junto com a tela; ao editar e em Repetir com um toque, começa fechado. Escrever a descrição também fecha, e ele não volta sozinho. Pode ser fechado na setinha acima dos números ou no voltar do celular. Tocar no valor abre de novo.
- **Tecla "OK":** fica embaixo, à direita, no teclado de números. Confirma o valor, mas não salva. Em Anotar, leva à descrição, se ela estiver vazia (em "Repetir gasto", só fecha o teclado), e "Salvar" fica escondido enquanto um teclado está aberto, o de números ou o do celular.
- **Teclado de números no Primeiro uso:** é o mesmo de Anotar, com a setinha para fechar. Abre ao tocar em um campo de dinheiro ou pelo "OK" do campo anterior, que leva ao próximo ainda vazio. O botão "Começar" fica escondido enquanto ele está aberto. Vale também para corrigir "Começou com".
- **Início sem anotações:** a lista mostra "Começou com" e o valor para gastar informado no Primeiro uso, até a primeira anotação que não seja agendada. A linha mostra "Corrigir", e tocar nela abre "Ver todas" já na parte "Começou com", para escolher a conta.
- **Data e Apagar em Anotar:** a data fica em uma linha "Hoje" com "Trocar", junto da conta. Tocar em qualquer lugar da linha da conta ou do dia abre a escolha, regra que vale para todo campo desse tipo. "Trocar" só aparece com algo já escolhido. Com uma opção só, a linha não abre nada e não mostra "Trocar". As linhas com "Inverter", no filtro, e "Alterar", no Primeiro uso, também respondem ao toque inteiras. Em Transferir e Acertar saldo, a caixa da conta é maior, mas segue a mesma regra. Ao trocar o dia, há os atalhos "Ontem", "Hoje" e "Amanhã", nessa ordem, além de "Outro dia". Apagar fica no alto, ao lado de Cancelar, só ao editar. Os dois têm um fundo cinza-claro e contorno fino, desenho que vale para "Voltar", "Cancelar" e "Fechar" no alto de qualquer tela ou lista. A tela rola em celulares pequenos, com Salvar sempre visível quando nenhum teclado está aberto.
- **Origem dos valores e palavras simples:** cada tela mostra de onde veio cada valor importante e usa palavras do dia a dia. No Início, "Reserva, não é para gastar" aparece embaixo de "Guardado".
- **Corrigir e apagar:** toda anotação pode ser editada ou apagada, com opção de desfazer. Tocar em uma anotação abre Anotar preenchido, com a opção Apagar. Depois de editar ou apagar, aparece "Anotação corrigida" ou "Anotação apagada", com "Desfazer", por 5 segundos, ou mais para quem pediu isso nas opções de acessibilidade do Android. Se a anotação foi aberta em "Ver todas", o app volta para a lista, na mesma altura, e a mensagem aparece ali. Sair ou salvar sem mudar nada volta para onde a anotação foi aberta, sem mensagem. "Ver todas", no Início, abre uma lista simples com todas as anotações. Apagar uma compra parcelada apaga também as parcelas dela.
- **Partes de "Ver todas":** a tela tem duas partes, "Já aconteceram" e "Agendadas", com a quantidade no título. A parte por onde a pessoa entrou fica em cima e aberta; a outra, embaixo e fechada. Tocar em um título abre ou fecha só a parte dele, então as duas podem ficar abertas ou fechadas. As duas rolam em uma lista só; enquanto a segunda não aparece, o título dela fica preso embaixo, e tocar nele leva até ela e a abre, se estiver fechada.
- **Filtro em "Ver todas":** um ícone de funil, no alto, abre a tela "Filtrar". Dá para escolher o tipo, uma ou várias categorias, o valor de um limite até outro e a ordem, por dia ou por valor, com "Inverter". Tocar em qualquer lugar da linha "Categorias" abre a lista, e "Trocar" só aparece com alguma escolhida. Na lista de categorias, "Limpar" desmarca todas. Com filtro ligado, o ícone fica escuro, e uma linha resume o que foi escolhido, com "Limpar". Em "Tudo", um nome que existe em gasto e em renda diz o tipo, como "Presente (gasto)". O filtro continua ao abrir uma anotação e voltar, e é limpo ao sair de "Ver todas". Enquanto "Filtrar" está aberta, a contagem do "Desfazer" para.
- **Quando algo falha:** a mensagem é "Não foi possível salvar. Tente de novo", e o mesmo para apagar e desfazer.
- **Valores digitados:** os números entram da direita para a esquerda, como nos apps de banco: "12" vira R$ 0,12, e "1200" vira R$ 12,00. O app coloca a vírgula e os pontos sozinho. Cada valor pode ir até R$ 999.999.999,99; se passar disso, o aviso aparece já ao digitar. Gasto e renda precisam ser maiores que zero; uma conta pode começar com R$ 0,00.
- **Virada de mês e de ano:** o saldo continua de um mês para o outro, inclusive na virada do ano. Nada zera.
- **Base do app:** Android nativo (feito só para Android, com as ferramentas do próprio sistema), porque o app precisa de autorização do Android para ler as notificações. Os dados ficam no celular, guardados com o Room (a ferramenta do próprio Android para isso), para funcionar sem internet. A cópia automática do Android fica desligada; até o backup da etapa 2, quem perder ou trocar o celular perde as anotações.
- **Etapa 1 em três partes:** 1A, 1B e 1C. O que entra em cada uma está em "Ordem das etapas".

> ℹ️ Os bancos, nomes e valores das telas são fictícios.

## Telas

| Tela | Pergunta que ela responde | Etapa |
| --- | --- | --- |
| Início | Quanto posso gastar? | 1A |
| Anotar | O que entrou ou saiu agora? | 1A |
| Repetir gasto | É o mesmo gasto de novo? | 1A |
| Primeiro uso | Quanto tenho hoje, para começar? | 1A |
| Ver todas | O que já anotei e o que está agendado? | 1A |
| Filtrar | Quais anotações quero ver, e em que ordem? | 1A |
| Começou com | Quanto eu tinha quando comecei no app? | 1A |
| Contas | Onde está o meu dinheiro? | 1B |
| Conta | Para que uso esta conta? | 1B |
| Transferir | De onde sai e para onde vai? | 1B |
| Acertar saldo | Quanto tenho de verdade? | 1B |
| Categorias | Como eu separo gastos e rendas? | 1C |
| Menu lateral | Onde ajusto o app? | 1C |
| Para confirmar | O que o app leu do banco está certo? | 4 |
| Cartão | Quanto devo na fatura e nos próximos meses? | 3 |
| Mês | Para onde foi o dinheiro? | 3 |
| Volta depois de uma pausa | Quanto tenho agora, para continuar? | 1C |

### Menu lateral

| Item | Para que serve | Etapa |
| --- | --- | --- |
| Perfil | Nome da pessoa | 1C |
| Minhas contas | Abrir a tela Contas, que já existe desde a 1B | 1C |
| Categorias | Criar, renomear e esconder | 1C |
| Acertar saldo | Corrigir quando o valor não bater | 1C |
| Avisos do banco | Escolher de quais bancos o app lê as notificações | 4 |
| Cartões | Dia de fechamento e de vencimento | 3 |
| Backup | Conta Google e restauração | 2 |

## Regras decididas

- Transferência entre contas próprias não é gasto nem renda. Os dois avisos viram uma só transferência.
- Mandar dinheiro para uma parte "guardado" conta como guardar, no mesmo banco ou em outro.
- Pagar a fatura diminui a conta e zera a fatura, sem contar o gasto de novo.
- O que foi lido do banco entra no saldo na hora, marcado como a confirmar.
- Quando dois avisos parecem ser do mesmo gasto, o app pergunta se é repetido.
- **Parcelas:** uma compra parcelada gera uma parcela por mês, cada uma na fatura certa. Os centavos que sobram da divisão entram na última parcela, para a soma bater com o valor da compra.
- **Fatura:** cada cartão tem seu dia de fechamento e de vencimento.
- **Sugestão nos avisos do banco:** a categoria e, nos gastos, necessidade ou desejo são sugeridos pelo que a pessoa já escolheu antes, sem usar IA.
- **Dinheiro guardado:** guardar e resgatar mudam o saldo das partes, mas não contam como gasto nem renda.

## Regras propostas

- **Restaurar backup:** o app não duplica o que já existe e mostra o que não conseguiu ler, sem apagar nada.

## Como construir (proposta)

Android nativo e dados no celular já estão decididos (veja "Base do app", em "Decidido"). Os itens abaixo ainda são proposta.

- **Backup:** login com Google e cópia diária no Drive da pessoa quando houver novidade, com acesso só aos arquivos do próprio app. Inclui os gastos escolhidos para Repetir com um toque (já decidido, 122).
- **Custo:** a leitura dos avisos e o backup não têm custo de uso. O app é instalado direto nos aparelhos, sem Play Store; a conta gratuita do Google para isso atende até 50 aparelhos.

## Ordem das etapas

A ordem das etapas e a divisão da etapa 1 em 1A, 1B e 1C estão decididas (decisão 114). A meta é terminar as etapas 1 a 4 até 17 de janeiro de 2027; a etapa 5 fica para depois.

1. Base do app, com os dados no celular. O cartão aparece em cinza, e o valor para gastar ainda não desconta a fatura. É feita em três partes:
   - **1A:** Primeiro uso, Anotar (gasto e renda) e Início.
     - Inclui editar, apagar e desfazer anotações, e "Ver todas" no Início, para chegar às mais antigas.
     - Inclui o filtro de "Ver todas".
     - Inclui a linha "Começou com", no fim de "Já aconteceram", em "Ver todas", para corrigir o saldo inicial.
     - Usa só as categorias que já vêm prontas.
     - Quem cadastrar mais de uma conta no Primeiro uso escolhe entre elas em uma lista simples, no "Trocar" de Anotar.
     - Guardar, Ver contas e o menu lateral aparecem em cinza, com "Em breve", até a parte de cada um.
   - **1B:** Contas, detalhes da conta, Transferir, Guardar, Acertar saldo e o botão "Adicionar conta". Tocar em uma conta na tela Contas abre os detalhes dela, onde dá para mudar o nome, esconder e definir as partes e a conta principal.
   - **1C:** Categorias (criar, renomear e esconder), menu lateral e Volta depois de uma pausa.
2. Login com Google, backup e restauração.
3. Cartão com parcelas e tela Mês. O backup passa a incluir os dados do cartão.
4. Leitura dos avisos do primeiro banco e tela Para confirmar.
5. Avisos dos outros bancos que as pessoas usarem.

Ficam para depois: conexão direta com bancos e metas.

Ideias novas vão para [ideias.md](ideias.md) e só entram neste plano entre uma parte e outra.

## Andamento da 1A

Um pedaço por vez, cada um testado no celular antes do próximo.

- [x] 1. **Base:** identificação, Android 8 ou mais novo, cores fixas, letra, logo e cópia automática desligada.
- [x] 2. **Contas de dinheiro:** valores em centavos, formato R$ e cálculo do valor para gastar, com testes automáticos.
- [x] 3. **Dados no celular:** contas, categorias prontas e anotações, com Room e testes automáticos.
- [x] 4. **Primeiro uso:** uma ou mais contas, guardado e conta negativa. Cada conta em um bloco cinza-claro, com avisos simples no que faltar.
- [x] 5. **Início:** topo com uma cor para cada situação, Guardado, botões "Gastei" e "Recebi", menu de baixo e "Em breve".
- [x] 6. **Anotar:** gasto e renda, "Mais", qualquer dia e troca de conta, com teclado de números que fecha e pergunta antes de descartar. As últimas anotações e as agendadas aparecem no Início.
- [x] 7. **Corrigir:** editar, apagar com confirmação e desfazer.
- [x] Antes do 8: **teclado do app no Primeiro uso** (decisão 083), com a tecla "OK" que leva ao próximo campo (decisões 090 e 091).
- [x] Antes do 8: **botão "i" com explicação** (decisão 088).
- [x] 8. **Ver todas**, com o filtro (decisões 098 a 101, 103, 104, 107 a 112), as partes que abrem e fecham (decisões 092, 094, 102, 105 e 106) e a linha "Começou com" (decisões 093 e 095 a 097).
- [x] 9. **Repetir com um toque** (decisões 014, 035 e 117 a 119).
- [x] Antes do 10: **escolher gastos para Repetir com um toque** (decisões 120 a 129). Pronto e testado no celular em 01/01/2027.
- [ ] 10. **Conferência final** da 1A inteira: o revisor e o guardião; depois das correções, o testador; por fim, o último commit da 1A, antes de começar a 1B.

## Em aberto

- **Antes da 1B, na pergunta "Muda o valor para gastar?"** (decisões 115 e 116):
  - No próprio dia da criação da conta ou do acerto, o app pergunta? Um gasto daquele dia pode ter sido antes ou depois de informar o saldo.
  - Ao editar ou apagar uma anotação feita antes do acerto, o saldo acertado muda? E o app pergunta ao trocar o dia ou a conta de uma anotação para um desses casos?
  - Como ficam a frase "Foi antes de você começar no app" e o texto do "i", que só falam do Primeiro uso?
- **Antes da 1B, em Repetir com um toque:** o que acontece se a conta da última vez foi escondida ou ficou só com "guardado"?
- **Antes da 1B, em Acertar saldo:** vale só para a parte "para gastar"? Se valer também para o guardado, como a diferença é registrada?
- **Antes da 1B, ao esconder uma conta ou tirar uma parte dela:** uma conta escondida com dinheiro continua somando em "Para gastar"? Dá para esconder a conta principal ou tirar uma parte que ainda tem dinheiro?
- **Antes da 1B, em transferências, guardar, resgatar e acertos:** podem ser editados e apagados? Aparecem em "Ver todas" ou só em Contas? Podem ter outro dia, inclusive futuro? Dá para resgatar mais do que há guardado?
- **Antes da 1B, em "Começou com":** em uma conta criada depois do Primeiro uso, a pergunta usa o dia em que a conta foi criada?
- **Antes da 1B:** a ideia de sugerir bancos, em [ideias.md](ideias.md), entra agora?
- **Antes da 1C, em Repetir com um toque:** se a categoria de um gasto foi escondida, o botão continua aparecendo?
- **Antes da 1C, na Volta depois de uma pausa:** a pergunta já está decidida para os dias da pausa (decisão 089). Falta decidir quais dias contam como pausa, se ela vale também para dias anteriores à pausa e como fica o texto do "i", que hoje fala de quando a pessoa começou no app.
- **Antes da etapa 2:** validar as propostas de backup e de restauração, em "Regras propostas" e "Como construir (proposta)".
- **Antes da etapa 3:** entre o fechamento e o pagamento, a fatura fechada continua descontada do valor para gastar? Hoje a regra só fala da fatura aberta.
- Juntar exemplos de avisos de cada banco, sempre sem nomes nem dados pessoais, para ensinar o app a ler.
- Definir se o app precisa de dinheiro de terceiros e se a reserva de emergência fica separada da de investimento.
