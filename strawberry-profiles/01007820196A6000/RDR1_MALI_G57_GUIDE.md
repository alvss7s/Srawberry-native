# Guia de Otimização: Red Dead Redemption (01007820196A6000) na Mali-G57 MC2

Este guia cobre o ajuste fino do **Red Dead Redemption** (versão Switch `1.0.7` / `v458752`, engine RAGE da Rockstar / Double Eleven) no **Strawberry Native** voltado para **MediaTek Helio G99 · Arm Mali-G57 MC2 · 8 GB RAM · Driver PVK Frost 4.0 (PanVK)**.

---

## 1. Como aplicar o `env.txt`

No Strawberry Native (`dev.nxnative.android.strawberry`), existem duas formas recomendadas de aplicar o perfil sem afetar outros jogos:

### Opção A — Pelo próprio app (mais fácil)
1. Abra o **Strawberry Native** e toque em **Red Dead Redemption**.
2. Vá em **Configurações do jogo › Avançado › Ambiente extra** (*Extra environment*).
3. Cole o conteúdo do arquivo `profiles/01007820196A6000/env.txt`.
4. Salve e reinicie o jogo.

### Opção B — Via arquivo `env-01007820196A6000.txt` (por jogo)
1. Copie `profiles/01007820196A6000/env.txt` para:
   ```text
   Android/data/dev.nxnative.android.strawberry/files/env-01007820196A6000.txt
   ```
2. Se quiser aplicar globalmente a todos os jogos, o caminho é `Android/data/dev.nxnative.android.strawberry/files/env.txt` (mas o arquivo com o Title ID `env-01007820196A6000.txt` tem prioridade e não interfere nos demais jogos).

> **Verificação de switches:** O launcher valida cada linha `DM_*` contra a tabela `env_switches.tsv`. Se aparecer uma linha `[RED]` no log do jogo reclamando de variável desconhecida, confira se não há erro de digitação ou espaços extras. Todos os switches presentes neste `env.txt` são oficiais e verificados.

### O que o perfil já faz automaticamente
- **`DM_OPMODE=0` + `DM_RES_SCALE=0.5` + `DM_VK_FSR=1`**: Roda em modo portátil com render targets a 50% de escala (aliviando o gargalo de fillrate da Mali-G57 MC2 de 2 núcleos) e reconstrói a imagem com AMD FSR 1 (`DM_VK_FSR_SHARP=0.25`).
- **`DM_MEM_FILEBACK=1` + `DM_MEM_FILEBACK_KINDS=shader,texture` + `DM_VK_TEX_SOFT=1`**: Evita fechamento por falta de RAM (OOM) em 8 GB movendo pools de shaders e texturas grandes para arquivo esparso em cache e descartando o mipmap mais pesado das texturas comprimidas (`DM_VK_TEX_SOFT_LEVELS=1`; suba para `2` se ainda houver pressão de RAM).
- **`DM_VK_PSO_ASYNC=2` + `PN_SHADERWATCH=1`**: Compila pipelines em segundo plano em 2 threads (equilibrado para os 2 núcleos Cortex-A76 do Helio G99) e grava os pipelines usados na sessão para pré-aquecê-los na próxima abertura.
- **`DM_VK_GPU_FLOOR=100` + `DM_VK_GPU_FLOOR_VIA=adpf`**: Mantém o clock da Mali-G57 elevado via sessão ADPF (já que MediaTek/Mali não usa KGSL da Qualcomm).

---

## 2. Caçando e pulando shaders pesados (grama e sombras) com `DM_VK_BISECT` e `DM_VK_DRAW_SKIP_KEY`

Na engine RAGE do RDR1, passagens de **grama/vegetação densa** e **sombras dinâmicas** consomem grande parte do tempo de GPU na Mali-G57 MC2. O host Vulkan do Strawberry Native possui ferramentas nativas para encontrar exatamente a chave hexadecimal (16 dígitos) desses pixel shaders e pulá-los.

### Passo 1 — Listar os shaders mais usados na cena lenta
1. Adicione temporariamente no `env-01007820196A6000.txt`:
   ```ini
   DM_VK_SHADER_STATS=1
   DM_VK_GPUPROF=60
   ```
2. Carregue uma área aberta com muita grama (ex.: arredores de Armadillo ou Great Plains) e jogue por ~10 segundos.
3. Abra o log do jogo (`Android/data/dev.nxnative.android.strawberry/files/`):
   - Procure linhas **`shader stats:`** (top 14 pares vertex/pixel por número de draws e vértices a cada 2 s).
   - Procure linhas **`gpu prof:`** (tempo de GPU por passo e chaves de shaders mais caras).

### Passo 2 — Busca binária ao vivo com `DM_VK_BISECT`
O formato de `DM_VK_BISECT` é:
```text
DM_VK_BISECT=<stage>:<mask_hex>:<value_hex>
```
Onde `<stage>` é `0` (vertex), `1` (pixel/fragment), `2` (geometry) ou `5` (compute). Ele descarta todos os draws cuja chave do shader satisfaça `(key & mask) == value`.

Para isolar o pixel shader (`stage = 1`) da grama ou das sombras por bisseção:
1. Comece dividindo o bit mais significativo (bit 63):
   - Teste `DM_VK_BISECT=1:8000000000000000:0` (descarta metade dos pixel shaders).
   - Se a grama/sombra sumiu, o bit 63 da chave é `0`. Se continuou na tela, teste `DM_VK_BISECT=1:8000000000000000:8000000000000000` (o bit 63 é `1`).
2. A cada confirmação, adicione mais 1 bit na máscara (ex.: `c000000000000000`, `e000000000000000`, `f000000000000000`, `f800000000000000`...) mantendo o `<value_hex>` correspondente até restar apenas o shader desejado — ou cruze o prefixo hexadecimal encontrado com as chaves de 16 dígitos já listadas em `shader stats:`.
   - **Dica rápida:** Como `shader stats:` já mostra as chaves exatas de 16 hex dos shaders mais frequentes da cena, normalmente 4 a 8 bits de `DM_VK_BISECT` já apontam diretamente qual chave da lista é a da grama ou sombra!
   - Para testar uma chave candidata específica ao vivo (até 8 chaves), você também pode usar `DM_VK_SKIP_FS=<chave_hex>`.

### Passo 3 — Fixar as chaves em `DM_VK_DRAW_SKIP_KEY`
Depois de confirmar as chaves hexadecimais de 16 dígitos dos shaders pesados que você quer desativar (sem quebrar HUD nem personagens):
1. Remova `DM_VK_BISECT`, `DM_VK_SHADER_STATS` e `DM_VK_GPUPROF` (para não gastar CPU com logs).
2. Adicione a linha com as chaves separadas por vírgula:
   ```ini
   DM_VK_DRAW_SKIP_KEY=0123456789abcdef,fedcba9876543210
   ```
   *(Substitua pelos hashes reais encontrados na sua build `1.0.7` / `v458752`.)*
3. Reinicie o jogo (`DM_VK_DRAW_SKIP_KEY` é lido uma vez na inicialização para pixel shaders).

---

## 3. Como criar e importar um mod RomFS de `visualsettings.dat` (LOD / Grama / Sombras) para a engine RAGE

No Red Dead Redemption (engine RAGE), grande parte das distâncias de renderização (LOD), qualidade de sombras, pós-processamento, neblina e vegetação é controlada por arquivos de configuração como `visualsettings.dat` (e arquivos de tempo/clima em `common/data/` ou dentro dos arquivos `.rpf` do RomFS).

### Passo 1 — Extrair e editar o `visualsettings.dat`
1. No PC (ou via ferramentas de extração de `.rpf` da engine RAGE / Switch, como MagicRPF ou RPF Explorer compatível com RDR1 Switch), localize o arquivo `visualsettings.dat` dentro do dump RomFS da atualização `v458752` (`1.0.7`).
2. Faça uma cópia de segurança e abra `visualsettings.dat` em um editor de texto simples.
3. Ajuste os parâmetros de distância e peso gráfico para aliviar a Mali-G57 MC2 (reduzindo os valores em 30% a 50% gradualmente):
   - **Distância de LOD de objetos e vegetação**: reduza multiplicadores de `lod.*`, `grass.*` e distâncias de fade de folhagem/detalhes de terreno.
   - **Sombras e iluminação**: reduza distâncias de `shadow.*` / `cascade` e intensidades pesadas de pós-processamento (`bloom`, `dof`, `motionblur`), mantendo o contraste legível.
   - Salve preservando quebras de linha padrão e sem alterar o nome do arquivo.

### Passo 2 — Montar a estrutura de pastas RomFS
O importador nativo de mods do Strawberry Native (`ModImporter`) aceita **três formatos** (em pasta solta ou compactado em `.zip`):

**Formato recomendado (Atmosphère):**
```text
RDR1_Mali_LOD_Mod.zip
└── atmosphere/
    └── contents/
        └── 01007820196A6000/
            └── romfs/
                └── <caminho_relativo_exato_do_arquivo_no_RomFS>
```
*(Também funcionam os formatos `RDR1_Mali_LOD_Mod/romfs/...` ou `romfs/...` direto na raiz do `.zip`.)*

> **Atenção:** Se o `visualsettings.dat` no RDR1 Switch viver dentro de um arquivo `.rpf` (por exemplo `content/rpf` ou similar no dump `1.0.7`), o override no RomFS precisa respeitar exatamente o caminho que o jogo abre (ou conter o `.rpf` reempacotado no mesmo caminho relativo dentro de `romfs/`). Para conferir qual caminho exato o jogo abre durante o boot, habilite temporariamente `DM_FS=1` no `env-01007820196A6000.txt` e veja as aberturas de arquivo no log.

### Passo 3 — Importar na aba **Mods** do Strawberry Native
1. Transfira o `.zip` (ou a pasta) do mod para o armazenamento do celular (ex.: pasta `Downloads`).
2. No **Strawberry Native**, toque em **Red Dead Redemption › Mods & Cheats › aba Mods**.
3. Toque em **Adicionar** (*Add*) e selecione o arquivo `.zip` ou a pasta do mod.
4. O Strawberry Native validará o Title ID `01007820196A6000`, copiará o overlay para a pasta interna de mods e o exibirá na lista.
5. Ative a chave do mod e inicie o jogo — o launcher monta automaticamente `DM_ROMFS_OVERLAY` sem alterar seu dump original.
