# GFN Lounge TV • 0.4.0 experimental

Cliente independente do GeForce NOW para Android TV. Nome de pacote `br.tv.prisma.cloud.regional`. Versão mínima Android 8.0 (API 26). O APK traz ARM de 32 e 64 bits, x86 e x86-64. Use uma TV com Android System WebView atualizado e um controle compatível. A interface local usa recursos modernos do Chromium, inclusive no modo Native.

## Instalação da versão 0.4.0

[Baixar o APK nas Releases](https://github.com/LeuAndrade/GFN-Lounge-TV/releases/tag/v0.4.0) · [Avisos e licenças](assets/NOTICE.txt)

SHA-256 do arquivo `GFN_Lounge_TV_0.4.0.apk`

```text
bede489fe7b588c8588e6cc467bb86203fda90a9c546c0d15fa33dd700fe3167
```

O GFN Lounge TV é o novo nome do Prisma TV. A edição 0.4.0 mantém o pacote e a assinatura das versões 0.2.0, 0.2.1 e 0.3.0. Instale por cima da versão anterior para preservar os dados. A versão 0.1 usa outro pacote.

### Volte a jogar

A fileira reúne até 20 jogos em ordem de atividade mais recente, imediatamente acima de **Quinta GFN**. Quando a região não exibe essa categoria, o histórico aparece na primeira fileira abaixo dos destaques. Se não houver histórico, a fileira fica oculta.

O app combina as datas de jogo disponíveis na conta com as partidas desta TV. O registro local ocorre quando o primeiro quadro chega ao player. Abrir os detalhes ou entrar na fila não conta como partida local. A TV guarda o histórico por conta e provedor e o apaga ao sair da conta. O histórico do serviço pode reaparecer ao entrar de novo.

### Como retomar uma partida

Abra o jogo e aguarde a verificação. Se o provedor informar uma sessão aberta para a versão daquela loja, o botão muda para **Retomar sessão**. A consulta se repete a cada 30 segundos nos detalhes em primeiro plano. O app confere a partida de novo antes de conectar, respeita a região já alocada e não cria outra sessão durante a retomada. Se a partida expirar, selecione **Jogar agora** para solicitar outra.

### Acompanhamento da fila

O app dá prioridade à posição recebida em `seatSetupInfo` e consulta o endereço de controle HTTPS indicado na sessão. A consulta é feita sem cache, normalmente a cada 2,5 segundos ou a cada 1,4 segundo perto da vez de jogar, além do tempo de resposta. O indicador de atualização mostra se o servidor continua respondendo, inclusive quando a posição permanece igual. Um período sem avanço pode refletir a própria fila.

O tempo decorrido começa na primeira confirmação da espera. A previsão ao lado se refere aos minutos restantes. Quando o serviço fornece uma estimativa em unidades reconhecidas, a tela indica a origem. Caso contrário, o app calcula uma aproximação após pelo menos dois avanços e dez segundos de observação, usando posições e tempos reais da sessão. A indicação muda conforme o ritmo e pode aumentar. Se faltar informação ou a fila ficar mais de um minuto sem progredir, a previsão local sai da tela até haver dados suficientes. O app não inventa uma posição nem garante o momento da entrada.

Quando o serviço manda um vídeo da fila, a TV tenta exibi-lo no próprio aplicativo, com som. Mantenha o app aberto. O aplicativo informa os eventos de reprodução do vídeo e continua consultando a sessão. Os formatos aceitos dependem do Android e da disponibilidade de mídia HTTPS. Se o vídeo obrigatório não puder ser reproduzido, a espera poderá ser interrompida.

Voltar ou Cancelar solicita confirmação. Se o serviço indicar que a espera expirou com código 69, o app verifica a lista de sessões antes de desistir. Se encontrar a mesma sessão ativa, consulta o endereço atual dela. Uma vaga já encerrada não pode ser restaurada. Tentar novamente nesse caso inicia uma nova espera.

### Correção de inicialização

Ao solicitar uma partida, o GFN Lounge TV consulta o serviço de teste da região e inclui o identificador do teste quando disponível. O pedido contém a variante numérica da loja e usa o identificador de cliente do serviço de sessões, além do identificador próprio da TV. Se o login fornecer a idade em anos, esse valor é enviado ao provedor no pedido de sessão. Caso contrário, o aplicativo oferece a opção de informar a idade real ou pular. O valor digitado fica apenas na memória da atividade, sem registro adicional em disco, e é descartado ao sair da conta ou encerrar a atividade.

A versão 0.2.0 interrompia a abertura ao ver um identificador em qualquer resposta de erro. Em caso de HTTP 500 e Status 4, a nova versão consulta a sessão indicada, quando possível. Uma sessão compatível e confirmada permite seguir na fila sem criar outra. Se necessário, o app confere a lista da conta antes de tentar outro perfil. Quando a situação continua incerta, ele interrompe o envio automático. O aplicativo não encerra partidas de outros dispositivos para abrir uma vaga.

### Como escolher o servidor

Em **Configurações → Servidor**, nos detalhes do jogo ou em **Teste de rede**, escolha **Automático** ou uma região oferecida pelo provedor. A escolha fica salva por provedor. Use **Atualizar** para consultar a lista e medir a latência TCP novamente. O provedor pode oferecer apenas uma região. A medição até o endereço regional é uma estimativa. O servidor de vídeo pode ser outro.

O app ajusta o pedido inicial para provedores parceiros e informa o controle conectado. Se o serviço responder com Status 4 sem emitir sessão, o app tenta um perfil de compatibilidade limitado a 1080p e 60 FPS. No modo automático, pode depois consultar outra região com latência medida de até 100 ms. A última tentativa, quando aplicável, usa 720p na região inicial. São no máximo quatro pedidos. A resolução escolhida nas preferências continua salva. A escolha manual mantém todas as tentativas na região selecionada.

Uma falha de conexão no envio, um erro de autenticação, um limite HTTP 429 ou uma sessão ainda pendente de verificação impede a repetição automática do pedido. Se o problema ocorrer com uma vaga já na fila, o app tenta consultar a mesma sessão. Se o Status 4 persistir, anote os códigos e a região exibidos na tela. O código sozinho não identifica a causa.

## Como usar

1. Instale o APK na TV e abra **GFN Lounge TV** no launcher.
2. Na primeira tela, selecione o provedor da assinatura, por exemplo ABYA se for o seu caso. A escolha inicial vem do serviço. A troca de provedor gera outro código. Confira no celular o endereço e o dispositivo indicados antes de autorizar a conta. Se o QR não preencher o código, use o código exibido na TV.
3. Para navegar sem login, escolha **Explorar sem entrar**. O modo visitante usa a lista pública da NVIDIA. As fileiras são agrupadas por gênero, e os destaques priorizam títulos com mais variantes e imagem disponível. A arte complementar da Steam vem do identificador contido no link da NVIDIA. Nessa lista, alguns jogos não têm imagem ou descrição.
4. Com a conta conectada, a tela inicial solicita os painéis MARQUEE e MAIN e a biblioteca regional. O conteúdo depende do que o provedor envia. Se os painéis estiverem vazios, o aplicativo tenta obter uma página do catálogo. O catálogo é atualizado ao entrar, periodicamente em primeiro plano e ao sair da partida. A interface mantém até 20 jogos por página da grade. Nas fileiras da página inicial, o carregamento das imagens acompanha a área visível.
5. Use a barra lateral para abrir **Lojas** e vincular uma loja compatível pelo celular. A TV consulta o serviço para confirmar a vinculação. Se a loja negar o vínculo, o login pode precisar ser realizado no próprio jogo. O perfil dá acesso à saída da conta local.
6. Escolha o jogo e a loja. **Adicionar à biblioteca** muda a indicação de propriedade no GeForce NOW e depende de confirmação da plataforma. A compra e a licença continuam com a loja. **Jogar agora** solicita a sessão para a variante selecionada.
7. A tela de fila mostra a posição recebida do servidor. Um traço indica que o servidor ainda não informou a posição. Confirme a saída somente se quiser cancelar a espera.

## Durante o jogo

- Aperte **Voltar** para abrir o menu no alto à esquerda. O botão de menu do controle também pode abri-lo.
- **Teclado** abre o teclado da TV. A digitação remota usa o mapeamento físico americano. Letras acentuadas e alguns símbolos não são enviados.
- **Mouse** usa o analógico esquerdo ou o direcional. OK ou A faz o clique principal, B faz o secundário. Voltar desativa esse modo.
- Em **•••**, ative as estatísticas para acompanhar FPS, ping, bitrate, jitter, espera no buffer, perdas de áudio e vídeo, quadros descartados e travamentos. **Decode** é o tempo médio de decodificação por quadro em milissegundos. A cada intervalo, o app divide o aumento do tempo total de decodificação pelo número de novos quadros decodificados. O painel depende das métricas disponíveis no motor e no dispositivo. As amostras são solicitadas a cada segundo com o painel ligado.
- Em **••• → Sair da partida**, escolha **Voltar** para continuar, **Desconectar e manter sessão** para sair desta TV ou **Fechar sessão** para solicitar o encerramento ao provedor. A desconexão não envia um pedido de encerramento. O provedor determina por quanto tempo a partida ficará disponível. Salve o progresso no jogo antes de sair.
- O programa agrupa deslocamentos do mouse e estados analógicos, interrompe as consultas regulares de catálogo e limpa o cache próprio de capas ao iniciar o player. Há suporte para um jogador por vez.

## Reprodução e rede

O ponto de partida é Native, Compatível, 1080p, 60 FPS, codec automático e limite de 35 Mbps. O serviço decide o formato negociado junto com as capacidades da TV.

| Opção | Implementação |
| --- | --- |
| Native • Compatível | WebRTC para Android com preferência pelo decodificador de hardware. H.264 pode recorrer à implementação de software do WebRTC. |
| Native • Baixa latência própria | FastDecoder compartilha o controle de MediaCodec com SurfaceDecoder e usa uma SurfaceTexture em TextureView. O suporte a baixa latência depende do fabricante. |
| Native • Saída direta | MediaCodec apresenta o vídeo na SurfaceView. |
| WebView | Player WebRTC local incluído no APK. Usa os formatos de vídeo do componente do sistema. Os seletores de MediaCodec pertencem ao motor Native. |

O teste de rede calcula a média de seis conexões TCP com a porta 443 do provedor e a variação entre amostras sucessivas. O download de teste usa até 10 MB da Cloudflare. A medição é uma referência para a conexão. A latência da partida usa o transporte WebRTC e pode ser diferente.

## Integração e limitações

O aplicativo não abre o portal do GeForce NOW nem inicia navegador externo na TV. A interface HTML, CSS e JavaScript é empacotada no aplicativo, servida por uma origem local interceptada pelo Android. O login usa autorização de dispositivo. A confirmação do usuário e da loja ocorre no celular. Tokens persistidos usam Android Keystore com AES-GCM. A opção de sair apaga a sessão salva nesta instalação.

As integrações são comunitárias e podem parar de funcionar quando houver mudanças no provedor. O protocolo reaproveitado dos projetos de origem usa identificadores de cliente e perfis de compatibilidade de outras plataformas. A lista de dispositivos da conta pode exibir outra plataforma. O aplicativo não é oficial da NVIDIA. Uma assinatura, região ou dispositivo pode não aceitar o fluxo de login ou de transmissão. As filas com publicidade dependem de o serviço enviar um vídeo compatível e aceitar os eventos de reprodução.

A busca autenticada consulta o serviço. Os filtros de gênero são reunidos a partir dos dados carregados, e o filtro selecionado é aplicado sobre lotes de resultados. A interface oferece português brasileiro e inglês. Algumas mensagens técnicas do servidor e das bibliotecas podem vir em inglês.

## Verificações desta versão

- Histórico, ordem, seleção de loja e remoção de duplicatas. Testes com serviço simulado para sessões em fila, ativas, pausadas, expiradas, com outro identificador e de outro jogo. Verificação das três opções de saída no Chromium, inclusive foco com o controle.
- Testes com contadores WebRTC simulados nos dois motores, incluindo média de 4 ms por quadro e 3 ms de buffer. O ambiente de teste não forneceu candidatos ICE. A retomada e as métricas durante uma transmissão real ainda precisam de validação em uma TV com conta ativa.

- Teste HTTP local de fila com a posição inicial fixa em um campo e atualizações de 96 até 13 no campo da vaga. O teste simula pausa por anúncio, entrega de eventos, troca de endereço, recuperação após o código 69, chegada ao estado pronto e um segundo cenário com encerramento definitivo. O teste usou um único pedido de criação.
- Testes da previsão por ritmo e do valor informado pelo provedor. Na interface, foram verificados os estados de cálculo, previsão em minutos, reconexão, vídeo e encerramento. A reprodução do anúncio em Android e a chegada a uma partida real ainda precisam de validação em TV.

- Consulta dos diretórios públicos da ABYA e da NVIDIA. Na consulta de teste a ABYA informou LATAM South e a NVIDIA retornou 24 regiões. As respostas podem variar.
- Testes de seleção manual, modo automático, lista longa, navegação pelo direcional e diagnóstico de falha. O teste de criação de sessão intercepta o pedido localmente, simula Status 4 e depois confirma a entrada em fila com o segundo perfil. Também verifica a interrupção das tentativas em casos de sessão emitida, cancelamento, erro de rede, autorização negada ou limite de pedidos. A suíte também simula respostas da região Florida (USA) com HTTP 500, Status 4 e 8A8C0000. As respostas simuladas usam identificadores fictícios para cobrir recuperação, ausência confirmada, outra sessão ativa, resposta incompleta e erro persistente. A foto não contém a resposta completa do servidor. Não foi possível reproduzir a falha numa conta real de Genshin Impact.

- Compilação Kotlin, montagem e alinhamento do APK, assinaturas v2 e v3 verificadas. Conferidos o manifesto, o launcher Leanback, as quatro arquiteturas e as classes de reprodução.
- Consulta à lista pública brasileira, com 1.239 nomes distintos e 1.532 variantes disponíveis na resposta usada no teste. A contagem muda com o catálogo. O APK não inclui uma base fixa de jogos.
- Testes de leitura de metadados, codificação dos comandos, filtragem de codecs e composição dos parâmetros de transmissão.
- Navegação em Chromium com dados públicos e eventos de teste isolados do aplicativo. Inclui foco, paginação, alternância de decodificador, detalhes, tela da fila e menu de estatísticas.
- A troca local de oferta e resposta WebRTC chegou ao estado de sinalização estável. O ambiente não forneceu candidatos ICE. O canal de entrada ficou em conexão e não houve quadro remoto.
- Sem execução em TV física ou emulador Android. Ainda exigem teste real o pareamento de conta e lojas, alterações de biblioteca, a posição de fila, a transmissão, os controles remotos, o áudio e o desempenho do MediaCodec.

## Compilação

Em Linux x86-64, use Java 21 com keytool, Bash, curl, unzip, zip e OpenSSL. Dentro da pasta GFN_Lounge_TV, execute

```bash
bash fetch.sh
bash build.sh
```

Os scripts usam o diretório irmão sdk para o Android SDK 35, o compilador Kotlin e as dependências. O APK é escrito no diretório pai. A compilação cria um par de chaves de desenvolvimento e um arquivo de senha local se não houver chave. Mantenha ambos privados. Para assinar com outra chave, defina PRISMA_KEYSTORE com um caminho absoluto e PRISMA_PASS no ambiente. O código-fonte distribuído não contém a chave da versão fornecida. Builds com assinaturas distintas requerem desinstalar a versão anterior, o que apaga a sessão local.

## Testes reproduzíveis

Depois de compilar, use os comandos abaixo. Os testes visuais usam Python 3, Playwright e Chromium. Defina CHROMIUM com o executável local ou instale o Chromium do Playwright.

```bash
bash tests/check.sh
bash tests/servers.sh
bash tests/queue.sh
bash tests/resume.sh
bash tests/stats.sh
FETCH_ART=1 python3 tests/fixture.py
python3 tests/ui.py
```

O teste de interface usa uma ponte de teste, uma posição de fila de exemplo e a lista baixada. O teste de mídia registra SKIP se não houver candidatos ICE. Os dados de exemplo dos testes ficam fora do APK.

## Origem do código

As pastas src/data e src/stream adaptam o núcleo Kotlin do [Kumori](https://github.com/miirys/Kumori), sob licença MIT. A consulta de vínculos, a atualização da biblioteca e o tratamento da lista pública também se baseiam em [Valkyr Play Android / OpenNOW](https://github.com/isaidj/valkyr-play-android), sob licença MIT. Os avisos e licenças estão em assets. A aplicação inclui uma interface própria, telas de TV, integração dos controles, saída por textura e um player WebRTC local alternativo.

A lógica de fila e as mensagens de reprodução de anúncios foram conferidas com o [OpenNOW](https://github.com/OpenCloudGaming/OpenNOW/blob/main/native/opennow-core/src/cloudmatch.rs). A sequência de teste de rede e os campos do pedido de sessão foram comparados com a implementação pública do [OpenNOW-PS5](https://github.com/OpenCloudGaming/OpenNOW-PS5/blob/main/src/cloud.cpp) e seu [registro de testes](https://github.com/OpenCloudGaming/OpenNOW-PS5/blob/main/docs/PORT_STATUS.md).

Os serviços consultados incluem [provedores](https://pcs.geforcenow.com/v1/serviceUrls), [catálogo público](https://static.nvidiagrid.net/supported-public-game-list/locales/gfnpc-pt-BR.json), [login NVIDIA](https://login.nvidia.com/), [catálogo da conta](https://games.geforce.com/graphql) e os servidores de sessão informados pelo provedor.
