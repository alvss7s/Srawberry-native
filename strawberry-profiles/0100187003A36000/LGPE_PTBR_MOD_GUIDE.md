# Guia de Tradução PT-BR (RomFS): Pokémon: Let's Go, Eevee! (0100187003A36000)

Este guia ensina como importar e ativar um mod de tradução **PT-BR** (overlay RomFS) no **Pokémon: Let's Go, Eevee!** (atualização `1.0.2` / `v131072`) usando a aba nativa **Mods** do **Strawberry Native** (`dev.nxnative.android.strawberry`), sem precisar modificar o arquivo NSP/XCI original.

---

## 1. Pré-requisitos
- Jogo **Pokémon: Let's Go, Eevee!** preparado no Strawberry Native (Title ID **`0100187003A36000`**, atualização `1.0.2` / `v131072`).
- Pacote da tradução PT-BR (em arquivo `.zip` ou pasta descompactada contendo a pasta `romfs/`).
- Saber **qual idioma original a tradução substitui** (na maioria das traduções de fãs para Switch, o PT-BR substitui **Inglês `en-US`** ou **Espanhol `es`**).

---

## 2. Formatos de pasta / `.zip` aceitos pelo Strawberry Native

O importador nativo (`ModImporter`) reconhece automaticamente **3 estruturas**:

### 1) Layout Atmosphère (mais comum)
```text
Traducao_LGPE_PTBR.zip
└── atmosphere/
    └── contents/
        └── 0100187003A36000/
            └── romfs/
                └── bin/
                    └── ...
```
> **Cuidado com o Title ID:** O importador verifica o Title ID por segurança e **recusa** pacotes feitos para outro jogo.
> - **Let's Go, Eevee!** = `0100187003A36000`
> - **Let's Go, Pikachu!** = `010003F003A34000`
>
> Se o mod que você baixou veio com a pasta `010003F003A34000` (Pikachu), mas o autor informa que ele também serve no Eevee, extraia o `.zip`, renomeie a pasta para `0100187003A36000` e importe a pasta (ou compacte novamente em `.zip`).

### 2) Layout Yuzu / Eden
```text
Traducao_LGPE_PTBR.zip
└── Traducao_LGPE_PTBR/
    └── romfs/
        └── bin/
            └── ...
```

### 3) Layout direto (*Bare*)
```text
Traducao_LGPE_PTBR.zip
└── romfs/
    └── bin/
        └── ...
```

---

## 3. Passo a passo para importar na aba **Mods**

1. Copie o `.zip` (ou a pasta) da tradução PT-BR para o armazenamento interno do celular (por exemplo, na pasta `Downloads`).
2. Abra o **Strawberry Native** e selecione **Pokémon: Let's Go, Eevee!**.
3. Toque em **Mods & Cheats** e abra a aba **Mods**.
4. Toque em **Adicionar** (*Add*) e escolha:
   - **Arquivo** (*A file*) para selecionar o `.zip`, ou
   - **Pasta** (*A folder*) para selecionar a pasta descompactada.
5. Aguarde a cópia e validação. O mod aparecerá na lista de mods do jogo.
6. **Ative o botão (toggle)** do mod de tradução PT-BR.

---

## 4. Configurando o idioma certo (`DM_LANG`)

Como **Pokémon: Let's Go, Eevee!** não possui português brasileiro nativo no console, o jogo abre os textos do idioma selecionado no emulador (e dentro do save):

1. No Strawberry Native, abra **Configurações do jogo › Idioma do jogo** (*Game language*) e selecione o idioma que a sua tradução substitui (normalmente **English (US)** / `en-US`, ou **Español** / `es`).
2. Se você estiver usando o arquivo `profiles/0100187003A36000/env.txt` (em **Ambiente extra** ou `Android/data/dev.nxnative.android.strawberry/files/env-0100187003A36000.txt`), confira a última linha:
   ```ini
   DM_LANG=en-US
   ```
   *(Troque para `DM_LANG=es` caso a sua tradução substitua o espanhol.)*
3. Inicie o jogo. Se estiver criando um save novo, escolha na tela inicial do jogo o mesmo idioma que a tradução substitui.

---

## 5. Solução de problemas rápidos
- **Erro de Title ID na importação:** Verifique se a pasta dentro de `atmosphere/contents/` é `0100187003A36000` (Eevee) e não `010003F003A34000` (Pikachu).
- **O jogo abriu ainda em inglês:**
  1. Confirme se o toggle do mod está **ativado** na aba **Mods**.
  2. Confirme se dentro do mod existe a pasta `romfs/bin/...` (e não uma subpasta duplicada como `romfs/romfs/bin/...`).
  3. Confirme se `DM_LANG` (e o idioma escolhido no save do jogo) coincide com o idioma que o mod traduziu.
- **Queda de FPS ou falta de RAM em 8 GB:** Mantenha o perfil `profiles/0100187003A36000/env.txt` ativo. Se precisar de mais folga na Mali-G57 MC2, altere `DM_RES_SCALE=0.75` para `DM_RES_SCALE=0.5` e `DM_VK_TEX_SOFT=0` para `DM_VK_TEX_SOFT=1`.
