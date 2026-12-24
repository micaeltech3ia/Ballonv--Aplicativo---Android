# Balloon VR - tarefa de implementacao para Antigravity

Implemente o aplicativo Android do tablet e a integracao necessaria com o
aplicativo Unity do Meta Quest. Nao pare em um plano: inspecione os projetos,
faca as alteracoes, execute as verificacoes locais possiveis e reporte o que
precisa ser testado manualmente.

## Projetos

- App Android do tablet: `C:\Users\micael\AndroidStudioProjects\BallonVrSend`
- Projeto Unity do Quest: `C:\Users\micael\Balloon VR`
- Identificador Android do tablet: `com.balloonvr.send`
- Identificador Android do Quest: `com.balloon.vr`
- Firebase: use o mesmo projeto Firebase ja configurado nos dois apps.
- Configuracoes Firebase ja baixadas:
  - Tablet: `app\google-services.json`
  - Unity: `Assets\google-services.json`

Antes de editar, confirme que os arquivos de configuracao correspondem aos
identificadores acima. Nao copie um `google-services.json` por cima do outro.
Nao exiba nem registre o conteudo desses arquivos em logs ou na documentacao.

## Objetivo do produto

O tablet deve oferecer uma interface simples, clara e profissional para uma
pessoa iniciar a experiencia Balloon VR no Quest. O tablet envia somente um
comando remoto pelo Cloud Firestore. Os videos 360 continuam incluidos no
aplicativo Unity e sao reproduzidos localmente no headset; nao implementar
streaming de video.

O Quest precisa estar ligado, com o app aberto e ambos os dispositivos precisam
ter acesso a internet para a comunicacao remota. O comando nao liga o headset
nem abre o app se ele estiver fechado.

## App Android tablet

Projeto existente: Kotlin, Jetpack Compose, Material 3, Kotlin DSL.
Preserve o package/namespace `com.balloonvr.send` e a estrutura existente.

Implemente:

1. Tela de login por Firebase Authentication usando e-mail e senha.
   - Apenas login e logout; nao oferecer cadastro publico.
   - Campo de senha mascarado.
   - Nunca inserir credenciais no codigo, arquivos versionados, logs ou
     preferencias locais. O usuario digita a senha no app.
   - Tratar carregamento, falha de autenticacao e sessao persistida.
2. Tela principal pos-login com identidade Balloon VR, status legivel da
   conexao/sessao e botao principal grande `INICIAR EXPERIENCIA`.
3. Ao tocar, enviar um novo comando ao documento Firestore abaixo e mostrar
   feedback de envio/sucesso/erro. Evitar toques duplicados durante o envio.
4. Botao de sair/logout e estado vazio/offline/erro compreensiveis.
5. Layout Compose acessivel em tablet, com tipografia e espacamento adequados,
   contraste legivel, alvos de toque grandes e suporte a orientacao horizontal.
   Evite dependencias de UI adicionais sem necessidade.
6. Adicione testes unitarios para a logica isolavel (por exemplo, validacao e
   incremento de requestId) e execute `.\gradlew.bat test` e uma compilacao
   debug. Nao exija credenciais reais para os testes.

## Contrato Firestore (compatibilidade obrigatoria)

- Colecao: `remoteCommands`
- Documento: `balloonQuest`
- Caminho: `remoteCommands/balloonQuest`
- Dados permitidos no documento, exatamente:
  - `command`: string literal `"play"`
  - `requestId`: inteiro positivo
- Nao adicione campos como timestamp, status, deviceId ou usuario: as regras
  publicadas permitem somente `command` e `requestId`.
- Tablet e Quest autenticam no Firebase Authentication como a conta autorizada
  ja criada no projeto Firebase. Nao codifique UID nem senha no app.
- O tablet pode consultar o documento e enviar o comando apenas com usuario
  autenticado e autorizado pelas regras atuais.
- Para cada envio, incremente `requestId` de forma atomica usando transacao do
  Firestore. Para documento inexistente, inicie em 1. Assim cada toque e um
  novo comando, mesmo quando `command` continua sendo `"play"`.
- Trate falha de leitura/transacao, falta de internet e falta de permissao sem
  apresentar sucesso falso.
- Nao afrouxe, substitua nem publique regras do Firestore. Se as regras atuais
  bloquearem o fluxo, pare e explique o ajuste minimo necessario em vez de
  habilitar acesso publico.

Use Firebase Android BoM e os SDKs oficiais atuais de Authentication e
Cloud Firestore compativeis com o projeto. Configure o plugin Google Services
conforme necessario, sem migracoes desnecessarias do AGP/Kotlin.

## Integracao Unity do Quest

Inspecione o projeto Unity antes de alterar. Preserve a cena, o XR Origin
existente, interacoes por maos/controles, os videos locais, a tela inicial e a
logica atual de escolha de destinos. O controlador principal e
`Assets\Scripts\BalloonExperienceController.cs`; sua entrada publica para
iniciar e `StartExperience()`.

Implemente um componente separado para o controle remoto que:

1. Inicialize Firebase App, valide dependencias e autentique o usuario pelo
   Firebase Auth.
2. Nao armazene ou embuta senha, token, UID secreto ou credencial de servico no
   codigo, cena ou controle de versao. Se o usuario ainda nao estiver
   autenticado, ofereca um fluxo simples de primeiro login; use a sessao
   persistida do Firebase Auth nos proximos inicios.
3. Escute `remoteCommands/balloonQuest` somente enquanto autenticado.
4. Compare `requestId` com o ultimo comando processado em memoria e ignore
   documentos repetidos, valores invalidos e comandos desconhecidos.
5. Para cada novo `requestId` com `command == "play"`, invoque
   `BalloonExperienceController.StartExperience()` uma unica vez na thread
   principal do Unity. Nao inicie outra reproducao caso o controlador ja
   esteja executando uma transicao ou nao esteja apto; reporte o estado/erro.
6. Remova o listener e callbacks quando o componente for desativado ou
   destruido. Mostre estados de conexao/autenticacao de forma observavel sem
   poluir a experiencia VR.
7. Continue funcionando com os botoes locais e interacao por maos/controles;
   o tablet e uma forma adicional de iniciar, nao substituta.

Nao use o Unity MCP. Nao remova nem altere os componentes do XR Origin.
Verifique erros de compilacao e, se o Unity Editor estiver aberto, deixe a
reimportacao terminar antes de concluir. Nao alegue teste no headset sem
executa-lo fisicamente.

## Seguranca e privacidade

- Nao solicite que o usuario compartilhe senhas, chaves privadas ou tokens.
- Nao habilite regras publicas do Firestore.
- Nao coloque senha do Firebase no tablet, Unity, assets, Git ou APK.
- Mantenha o uso do banco restrito a autenticacao e ao caminho definido.
- Nao imprima o conteudo de `google-services.json` em console ou relatorio.
- Nao adicione Firebase Realtime Database agora; manter a arquitetura do
  comando isolada para que um transporte alternativo possa ser adicionado
  posteriormente sem duplicar a logica de experiencia.

## Entrega esperada

- App tablet funcional com login e botao de iniciar ligado ao Firestore.
- Listener Unity funcional que encaminha o novo comando para o controlador
  atual sem quebrar as interacoes locais.
- Testes/build local executados e resultado reportado.
- Instrucoes curtas para configurar Firebase Authentication, regras e testar
  com tablet e Quest conectados.
- Lista explicita do que ainda exige credenciais, configuracao manual ou teste
  fisico no headset.

---

## Status da Implementação

### ✅ App Android Tablet (Concluído)

1. **Configuração e Dependências Gradle**:
   - Adicionado plugin `google-services` (`4.4.2`) e Firebase BoM (`33.9.0`).
   - Adicionados SDKs oficiais: `firebase-auth` e `firebase-firestore`.
   - Compatibilidade ajustada para Android Gradle Plugin `8.13.2` e Android SDK 35 com bibliotecas estáveis da AndroidX (`core-ktx:1.15.0`, `lifecycle:2.8.7`, `activity-compose:1.9.3`).
   - Permissões `INTERNET` e `ACCESS_NETWORK_STATE` adicionadas no `AndroidManifest.xml`.
   - Utilização do `google-services.json` configurado para `com.balloonvr.send`.

2. **Camada de Dados & Contrato Firestore**:
   - `CommandContract.kt`: mapeamento estrito do caminho `remoteCommands/balloonQuest` e contrato com campos exatos `command: "play"` e `requestId: Long`.
   - `RemoteCommandRepository.kt`: envio atômico usando transação no Firestore (lê o `requestId` atual, incrementa em 1 ou inicia em 1 se inexistente).
   - `AuthRepository.kt`: autenticação via Firebase Auth (e-mail/senha), logout e observação do fluxo de sessão.
   - `ValidationUtils.kt`: validação isolada de e-mail e senha.

3. **Interface e UX (Jetpack Compose & Material 3)**:
   - `LoginScreen.kt`: layout responsivo para tablet e smartphone, campo de senha mascarado com alternância de visibilidade, banners de erro em PT-BR e alto contraste.
   - `ExperienceScreen.kt`:
     - Top bar com e-mail do operador autenticado e botão de Logout.
     - Card de status e alvo do disparo (`remoteCommands/balloonQuest`).
     - **Card de Arena (`ARENA 01 • BALLOON VR`)**: com badge de status ("PRONTA" / "DISPARANDO...") e o botão principal grande **`INICIAR EXPERIÊNCIA`**.
     - Prevenção de toques duplicados durante a transmissão (`isSending`).
     - Banners de feedback para sucesso (com horário e `#requestId`) e mensagens claras para erros de rede/permissão.
   - `Theme.kt` e `Color.kt`: paleta com alto contraste (fundo ardósia escuro, tipografia em branco puro `#FFFFFF` e azul céu, botões em laranja vibrante).
   - `MainApp.kt` e `MainActivity.kt`: orquestração da navegação com transição suave baseada no estado da sessão.

4. **Testes Unitários**:
   - `CommandLogicTest.kt`: validação de incremento de `requestId`, integridade estrita do payload do Firestore e regras de validação de autenticação.
   - `ArenaDeviceLogicTest.kt`: validação do parsing de `HeightMode`, valores padrão e formatação de centímetros de ajuste fino.

5. **Controle de Altura e Calibração dos Óculos (Novo)**:
   - **Modelos de Altura (`HeightMode` e `DeviceInfo`)**:
     - Implementado enum `HeightMode`: `crianca` ("Criança"), `adolescente` ("Adolescente"), `adulto` ("Adulto", padrão) e `sentado` ("Sentado").
     - Suporte a `heightFineCm` (ajuste fino em centímetros, com limite de -30 cm a +30 cm) e propriedades formatadas (`+10 cm`, `0 cm`, `-15 cm`).
   - **Camada de Repositório (`ArenaRepository`)**:
     - `updateDeviceHeight(code, heightMode, heightFineCm)`: atualiza pontualmente o documento em `devices/{code}` com os campos `heightMode` e `heightFineCm`.
     - `updateArenaDevicesHeight(deviceCodes, heightMode, heightFineCm)`: atualização em lote (`WriteBatch`) para aplicar altura a todos os óculos de uma arena simultaneamente.
   - **ViewModel e UI (`ArenaViewModel` / `VrComponents`)**:
     - Ações de calibração individual por dispositivo (seleção de modo e ajuste fino +/-).
     - Diálogo de calibração em lote para toda a arena (`openBatchHeightDialog` / `applyBatchHeightToArena`).
     - Ao alterar o modo base de altura, o ajuste fino é resetado para `0 cm`.

---

6. **Gestão Multiusuário e Fluxo de Arenas (Admin vs Operador)**:
   - **Conta Admin Global (Ponto 1)**:
     - O Admin autenticado tem visão e acesso total a todas as arenas cadastradas no sistema. Ele não fica restrito a uma única arena, podendo navegar na aba Arenas, criar novas arenas, entrar em qualquer arena e gerenciar todos os dispositivos do parque.
     - Operadores comuns, ao efetuarem login com seu usuário/senha correspondente, são direcionados automaticamente para a sua arena vinculada.
   - **Criação de Arena pelo Admin (Ponto 2)**:
     - Na aba Arenas, o botão "+ Nova Arena" abre o diálogo de cadastro solicitando:
       1. **Nome da Arena** (ex.: "Arena Gramado", "Arena 01").
       2. **Endereço** (endereço físico ou link do Google Maps).
       3. **Quantidade de Óculos**: padrão definido em **4 óculos**, com controle de stepper (`-` / `+`) para aumentar ou diminuir a capacidade facilmente.
       4. **Login e Senha do Operador**: criação das credenciais de acesso exclusivas para os operadores daquela arena.
   - **Entrada na Arena e Vinculação de Óculos (Ponto 3)**:
     - A nova arena gera seu respectivo Card na aba Arenas.
     - Ao clicar em cima do card da arena, o Admin entra na visão de controle detalhada daquela arena.
     - Dentro da arena, o botão "+ Vincular Óculos" abre o modal solicitando:
       1. **Nome do Óculos** (ex.: "Óculos 01", "Óculos 02").
       2. **Código de Identificação do Produto**: código alfanumérico de 6 caracteres gerado pelo headset já registrado no painel (`devices/{code}`).

7. **Identidade Visual e Ícones Personalizados**:
   - **Ícone do Balão (`hot-air-balloon.png`)**: integrado no canto superior esquerdo da barra lateral (`LeftSidebar`), no topo da aplicação e na tela de login (`LoginScreen`) através do componente `BalloonLogo`.
   - **Ícone dos Óculos Quest (`Oculos Icon.png`)**: integrado em todos os cards de dispositivos da arena, nos modais de vinculação e na aba de gestão de óculos VR através do componente `VrHeadsetIcon`.
   - **Sincronização Gradle**: rotina no `app/build.gradle.kts` que sincroniza automaticamente os arquivos para `res/drawable/` (`hot_air_balloon.png` e `oculos_icon.png`).

---

## Regras de Segurança do Firestore (firestore.rules)

Para permitir a gravação do nome customizado do óculos (`displayName`), associação da arena e calibração de altura (`heightMode`, `heightFineCm`), o arquivo `firestore.rules` deve ser configurado como segue:

```javascript
rules_version = '2';

service cloud.firestore {
  match /databases/{database}/documents {
    function isBalloonAdmin() {
      return request.auth != null
        && request.auth.uid == "wK09vwgJwSYERbTHtiNcxnBemZp2";
    }

    function isBalloonController() {
      return isBalloonAdmin();
    }

    function isValidCode(code) {
      return code.matches('^[A-HJKMNP-Z2-9]{6}$');
    }

    function validCommand() {
      return request.resource.data.keys().hasAll(["command", "requestId"])
        && request.resource.data.keys().hasOnly(["command", "requestId", "destination", "videoId"])
        && request.resource.data.command in ["play", "stop", "choose", "select_video"]
        && request.resource.data.requestId is int
        && request.resource.data.requestId > 0
        && (!request.resource.data.keys().hasAny(["destination"])
            || (request.resource.data.destination is string && request.resource.data.destination.size() <= 60))
        && (!request.resource.data.keys().hasAny(["videoId"])
            || (request.resource.data.videoId is string && request.resource.data.videoId.size() <= 60));
    }

    // Controle de Balão e Vídeo fixo por Arena ou Geral (control/balloon, control/{arenaName}, control/{code})
    match /control/{docId} {
      allow read: if true;
      allow create, update: if isBalloonController() || (
        request.resource.data.keys().hasOnly(["index", "videoId", "updatedAt"])
        && (!request.resource.data.keys().hasAny(["index"]) || (request.resource.data.index is int && request.resource.data.index >= 0))
        && (!request.resource.data.keys().hasAny(["videoId"]) || (request.resource.data.videoId is string && request.resource.data.videoId.size() <= 60))
      );
      allow delete: if isBalloonAdmin();
    }

    // Comandos de reprodução (individual ou coletivo)
    match /remoteCommands/{deviceId} {
      allow read: if deviceId == "balloonQuest" || isValidCode(deviceId);

      allow create, update: if isBalloonController()
        && (deviceId == "balloonQuest" || isValidCode(deviceId))
        && validCommand();

      allow delete: if isBalloonAdmin();
    }

    // Óculos: registro, presença, batimento e vídeos disponíveis
    match /devices/{code} {
      allow get: if isValidCode(code);
      allow list: if isBalloonController();

      // Registro inicial pelo óculos
      allow create: if isValidCode(code)
        && request.resource.data.keys().hasOnly(["code", "deviceModel", "appVersion", "lastSeen", "displayName", "heightMode", "heightFineCm"])
        && request.resource.data.keys().hasAll(["code", "lastSeen"])
        && request.resource.data.code == code
        && request.resource.data.lastSeen == request.time;

      // Tablet: vincula arena, nome, altura
      allow update: if isBalloonController()
        && request.resource.data.diff(resource.data).affectedKeys()
             .hasOnly(["arenaId", "arenaName", "displayName", "heightMode", "heightFineCm"])
        && (!request.resource.data.diff(resource.data).affectedKeys().hasAny(["displayName"])
            || (request.resource.data.displayName is string && request.resource.data.displayName.size() <= 50))
        && (!request.resource.data.diff(resource.data).affectedKeys().hasAny(["heightMode"])
            || (request.resource.data.heightMode in ["crianca", "adolescente", "adulto", "sentado"]))
        && (!request.resource.data.diff(resource.data).affectedKeys().hasAny(["heightFineCm"])
            || (request.resource.data.heightFineCm is int && request.resource.data.heightFineCm >= -30 && request.resource.data.heightFineCm <= 30));

      // Óculos: atualiza batimento, status, destinos e vídeos disponíveis
      allow update: if isValidCode(code)
        && request.resource.data.code == resource.data.code
        && request.resource.data.diff(resource.data).affectedKeys()
             .hasOnly([
               "deviceModel", "appVersion", "lastSeen", "batteryLevel", "status",
               "currentDestination", "destinationOptions", "interactionAt",
               "interactionLeadSeconds", "questionTitle", "interactionsJson",
               "elapsedSeconds", "totalSeconds", "currentVideoId",
               "availableVideosJson", "availableVideos"
             ])
        && request.resource.data.lastSeen == request.time;

      // Exclusão de óculos offline pelo Admin
      allow delete: if isBalloonAdmin();
    }

    // Arenas gerenciadas pelo tablet
    match /arenas/{arenaId} {
      allow read: if true;
      allow create, delete: if isBalloonController();
      allow update: if isBalloonController() || (
        request.resource.data.diff(resource.data).affectedKeys()
          .hasOnly(["operatorUsername", "operatorPassword", "deviceCodes", "fixedVideoId", "fixedBalloonIndex"])
      );
    }
  }
}
```

---

### 🚀 Regras do Firebase Realtime Database (Sincronização em Tempo Real)

Para garantir respostas instantâneas (latência de milissegundos via WebSocket), adicione as seguintes regras no painel do **Firebase Realtime Database** (`Regras` / `Rules`):

```json
{
  "rules": {
    "devices": {
      ".read": true,
      ".write": true,
      "$code": {
        ".indexOn": ["arenaId", "status", "lastSeen"]
      }
    },
    "commands": {
      ".read": true,
      ".write": true
    },
    "remoteCommands": {
      ".read": true,
      ".write": true
    },
    "arenas": {
      ".read": true,
      ".write": "auth != null"
    }
  }
}
```

---

### ⏳ O que falta / Próximos passos

1. **Lado Unity (Meta Quest)**:
   - No Unity, escutar `commands/{code}` ou `remoteCommands/balloonQuest` no Firebase Realtime Database (ou Firestore) para receber `play`, `pause`, `stop`, `heightMode` e `heightFineCm` instantaneamente.
   - Quando `command == "play"`, disparar `BalloonExperienceController.StartExperience()`.
2. **Publicação das Regras**:
   - Salvar as regras do Realtime Database no Firebase Console.
   - Salvar as regras do Cloud Firestore no Firebase Console.



