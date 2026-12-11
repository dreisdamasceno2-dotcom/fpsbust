# FPS Turbo (v0.1.1) - Minecraft 26.3 (Fabric)

Mod **só de cliente** com uma tela de desempenho própria, dentro do jogo, para você conseguir mais FPS sem ficar caçando opção por opção.

> **Atenção:** este projeto é para o **Minecraft Java 26.3**. A 26.4 (Deep Freeze) saiu em 8/12/2026, mas este mod ainda **não** funciona nela. No launcher, crie/use uma instalação da **26.3** com o Fabric.

---

## Novidades da 0.1.1

* **Corrigido o travamento ao abrir a tela** (`Can only blur once per frame`). A tela desenhava o fundo desfocado duas vezes.
* O botão **FPS Turbo...** agora aparece também em **Opções > Configurações de vídeo** (canto superior direito), além da tela de Opções.
* **Aplica a otimização sozinho:** na primeira vez que você entra em um mundo, o mod aplica o preset **Máximo FPS** e avisa no chat. Para voltar ao que era antes: Shift direito > aba Resumo > **Desfazer último preset**.
* Cliques e desenho da tela agora são protegidos: se algo der errado, o erro vai para o log em vez de fechar o jogo.

## O que a v0.1.1 faz

Abra a tela com **Shift direito** (dá para trocar em Opções > Controles) ou em **Opções > botão "FPS Turbo..." no canto superior direito**.

| Aba | O que tem |
|---|---|
| **Resumo** | Medidor de FPS real (agora / média / piores) e 3 presets: **Máximo FPS**, **Equilibrado** e **Qualidade**, com botão **Desfazer último preset**. |
| **Vídeo** | 14 opções de vídeo do Minecraft que mais pesam no FPS (renderização, simulação, entidades, partículas, nuvens, sombras, folhas, transparência...). Cada botão tem uma dica explicando o impacto. |
| **Otimizações** | **Limitar FPS sem foco** (poupa placa de vídeo e bateria quando você troca de janela) e **FPS dinâmico** (ajusta a distância de renderização sozinho para manter a meta de FPS). |
| **Shaders** | Ponte com o **Iris**: abre a tela de shaders dele, liga/desliga shaders, lista os packs da pasta `shaderpacks` e abre a pasta para você. |

## O que ele ainda NÃO faz (leia isto)

* **Não troca o renderizador de chunks** como o Sodium faz. O ganho de FPS desta versão vem de configurar melhor o jogo (presets, FPS dinâmico, limite sem foco), não de um motor novo. Para o máximo de FPS, use **junto com o Sodium** (não há conflito: o FPS Turbo só mexe nas opções do jogo).
* **Não tem motor de shaders próprio.** Shader packs (BSL, Complementary etc.) precisam do **Iris**. A aba Shaders funciona como painel de controle dele e avisa quando ele não está instalado.
* **Ainda está em teste.** A 0.1.0 compilou no GitHub e abriu no jogo, mas fechava ao abrir a tela (corrigido na 0.1.1). Cada versão nova precisa do seu teste no jogo. Se algo falhar, mande o log para o Claude.

---

## Tutorial: compilar no GitHub (não precisa instalar nada no PC)

O GitHub compila o mod para você, de graça. Siga na ordem:

### 1. Criar a conta
1. Entre em **github.com** e clique em **Sign up**.
2. Preencha e-mail, senha e nome de usuário, confirme o e-mail.

### 2. Criar o repositório (a "pasta" do projeto na internet)
1. Logado, clique no **+** (canto superior direito) > **New repository**.
2. Em **Repository name** escreva `fpsturbo`.
3. Deixe **Public** marcado.
4. **Não** marque "Add a README file".
5. Clique em **Create repository**.

### 3. Preparar os arquivos
1. Extraia o ZIP do projeto no seu PC (botão direito > Extrair tudo).
2. Abra a pasta `fpsturbo` que apareceu. Dentro dela estão `build.gradle`, `gradlew`, a pasta `src` e a pasta **`.github`** (que começa com ponto).
3. No Mac, aperte **Cmd + Shift + .** para ver pastas que começam com ponto. No Windows ela já aparece.

### 4. Enviar os arquivos
1. Na página do repositório vazio, clique no link **uploading an existing file**.
2. Selecione **tudo que está dentro da pasta `fpsturbo`** (inclusive `.github`) e arraste para a página.
   * Arraste o **conteúdo** da pasta, não a pasta `fpsturbo` em si.
3. Espere o envio terminar e clique no botão verde **Commit changes**.

### 5. Conferir se a pasta `.github` subiu
Na lista de arquivos do repositório deve aparecer `.github`. Se **não** apareceu, crie o arquivo na mão:
1. Clique em **Add file** > **Create new file**.
2. No campo do nome digite exatamente `.github/workflows/build.yml` (ao digitar a barra `/` ele cria as pastas sozinho).
3. Cole dentro o texto abaixo e clique em **Commit changes**.

```yaml
# Compila o mod automaticamente no GitHub.
# Roda sozinho a cada envio de arquivos (push) e tambem pelo botao "Run workflow".

name: Compilar mod
on:
  push:
  pull_request:
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-24.04
    steps:
      - name: baixar o codigo
        uses: actions/checkout@v6
      - name: validar o gradle wrapper
        uses: gradle/actions/wrapper-validation@v6
      - name: instalar o Java 25
        uses: actions/setup-java@v5
        with:
          java-version: '25'
          distribution: 'microsoft'
          cache: gradle
      - name: permitir executar o gradlew
        run: chmod +x ./gradlew
      - name: compilar (tenta de novo sozinho se o servidor de bibliotecas recusar)
        run: |
          for tentativa in 1 2 3; do
            ./gradlew build --stacktrace && exit 0
            echo "Tentativa $tentativa falhou. Esperando 45 segundos para tentar de novo..."
            sleep 45
          done
          exit 1
      - name: guardar o mod compilado (.jar)
        uses: actions/upload-artifact@v7
        with:
          name: fpsturbo-mod
          path: build/libs/*.jar
          if-no-files-found: error
```

### 6. Acompanhar a compilação
1. Clique na aba **Actions** (no topo do repositório).
2. Se aparecer um aviso pedindo para habilitar os workflows, clique em **I understand my workflows, go ahead and enable them**.
3. Clique em **Compilar mod**. Uma execução aparece com uma bolinha amarela (rodando). Demora uns 3 a 8 minutos na primeira vez.
4. Quando virar um **✔ verde**, deu certo. Se ficar **✖ vermelho**, vá para a seção "Se deu erro".

Para rodar de novo sem mudar nada: Actions > Compilar mod > **Run workflow**.

### 7. Baixar o mod
1. Clique na execução com o ✔ verde.
2. Role a página até o final, na parte **Artifacts**.
3. Clique em **fpsturbo-mod** para baixar um ZIP.
4. Extraia o ZIP: dentro está o arquivo **`fpsturbo-0.1.1.jar`**. Esse é o mod.

---

## Atualizar o projeto que já está no GitHub

1. Extraia o ZIP novo e abra a pasta `fpsturbo`.
2. No seu repositório, clique em **Add file** > **Upload files**.
3. Selecione tudo o que está **dentro** da pasta `fpsturbo` (Ctrl+A) e arraste para a página. Os arquivos com o mesmo nome são substituídos.
4. Clique em **Commit changes**. A compilação começa sozinha na aba **Actions**.
5. Baixe o novo `.jar` (veja o passo 7 do tutorial), **apague o `fpsturbo-0.1.0.jar` antigo da pasta `mods`** e coloque o novo. Dois arquivos do mesmo mod na pasta fazem o jogo reclamar.

## Instalar no Minecraft

1. Instale o **Fabric Loader** para a **26.3** (fabricmc.net/use) e crie/abra a instalação da 26.3 com Fabric no launcher.
2. Baixe o **Fabric API** para a **26.3** (versão `0.169.0+26.3` ou mais nova para 26.3) no Modrinth ou CurseForge.
3. Coloque os dois arquivos `.jar` (Fabric API e `fpsturbo-0.1.1.jar`) na pasta `mods`:
   * Windows: aperte **Win + R**, digite `%appdata%\.minecraft\mods` e Enter.
   * Mac: `~/Library/Application Support/minecraft/mods`
   * Linux: `~/.minecraft/mods`
4. Abra o jogo com o perfil Fabric da 26.3.
5. Dentro do jogo aperte **Shift direito**, ou vá em **Opções** e clique em **FPS Turbo...** (canto superior direito).

Opcional (mais FPS e shaders): instale também **Sodium** e **Iris** para a 26.3.

O arquivo de configuração fica em `config/fpsturbo.json`.

---

## Se deu erro

* **Build vermelho no GitHub:** abra a execução, clique em **build**, abra o passo que está com ✖ (normalmente "compilar") e copie as últimas ~60 linhas. Mande para o Claude junto com a mensagem "deu erro ao compilar".
* **O jogo não abre / fecha ao iniciar:** pegue o arquivo `logs/latest.log` (ou `crash-reports`) na pasta do Minecraft e mande para o Claude.
* **A aba Resumo diz "Medidor de FPS indisponível":** o jogo mudou algo interno. O mod continua funcionando (nenhum recurso opcional derruba o jogo), mas avise para ajustarmos.
* **O mod nem aparece:** confira se está usando a instalação **26.3** (e não a 26.4) e se o Fabric API está na pasta `mods`.

## Atualizar para outra versão do Minecraft

As versões ficam em `gradle.properties` (`minecraft_version`, `loader_version`, `loom_version`, `fabric_api_version`) e em `src/main/resources/fabric.mod.json` (linha `"minecraft": "~26.3"`). Confira os valores certos em **fabricmc.net/develop**. A cada versão nova do Minecraft (principalmente quando mexem em renderização) pode haver nomes que mudam, então pode aparecer erro de compilação: é normal, mande o log para o Claude.

Para suportar várias versões (por exemplo da 1.16 até a última) o caminho recomendado é manter **uma branch por versão** do Minecraft, porque as APIs mudam muito entre versões antigas e novas.

## Estrutura do projeto

```
fpsturbo/
  .github/workflows/build.yml      compila o mod no GitHub
  build.gradle, gradle.properties  configuração da compilação e das versões
  src/main/resources/              fabric.mod.json, ícone e traduções (pt_br, en_us)
  src/client/resources/            configuração dos mixins
  src/client/java/com/fpsturbo/client/
    FpsTurboClient.java            ponto de entrada (tecla, botão em Opções)
    gui/FpsTurboScreen.java        a tela com as abas
    core/                          presets, FPS dinâmico, medidor de FPS, ponte com o Iris
    mixin/                         2 ganchos opcionais (limite sem foco e contador de frames)
    config/TurboConfig.java        config/fpsturbo.json
```

Os dois mixins são opcionais: se uma versão futura do jogo mudar o ponto onde eles se encaixam, eles simplesmente não são aplicados e o jogo abre normalmente.

## Próximos passos sugeridos

1. **Testar a v0.1.1 no jogo** e me contar o que aparece/ não aparece.
2. **v0.2:** limites por distância para entidades e blocos animados, e limite de partículas (cada ponto precisa ser testado no jogo).
3. **Porte para a 26.4** (o Fabric avisou que ela mexe bastante em renderização e registros do cliente).
4. **Longo prazo:** motor próprio de renderização/shaders. São projetos grandes (o Sodium e o Iris levaram anos e equipes), então o caminho realista é crescer por etapas e continuar compatível com eles.

## Licença

MIT (arquivo `LICENSE`). Este projeto não é afiliado à Mojang nem à Microsoft. Não contém código do Sodium nem do Iris.
