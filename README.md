<p align="center">
  <img src="assets/strawberry-banner.png" alt="Strawberry Native" width="100%"/>
</p>

<h1 align="center">Strawberry Native</h1>

<p align="center">
  <strong>Fork personalizado do <a href="https://github.com/igawa6/peanuts-native">Peanuts Native</a> com foco em desempenho para GPUs Mali-G57 (Helio G99), interface QLaunch estilo Switch, Menu de Gráficos PC e controles mobile dedicados para Red Dead Redemption 1.</strong>
</p>

---

## Principais Recursos

- **Identidade Própria (`dev.nxnative.android.strawberry`)**: Instala lado a lado com o Peanuts Native original sem substituir seus dados ou saves.
- **Visual Strawberry (Fundo Preto + Morango Estilizado)**: Ícone adaptativo minimalista sobre fundo preto (`#0A0A0C`) e paleta de cores em tons de morango carmesim, rosa suave e verde folha (claro e escuro), 100% em **Português (PT-BR)**.
- **Interface QLaunch Estilo Switch / Eden (`dev.strawberry.qlaunch`)**: Carrossel horizontal focado nos seus jogos recompilados, barra superior com relógio e bateria, e dock inferior circular para acesso rápido a Jogar, Gráficos PC, Controles, Mods PT-BR e Configurações.
- **Menu de Gráficos Estilo PC (`dev.strawberry.gfx`)**:
  - Presets prontos: **Mali-G57 Turbo (30 FPS Estável)**, **Ultra Leve**, **Equilibrado** e **Nativo**.
  - Escala de resolução interna (`50%`–`100%`), Upscaling (**AMD FSR 1** com nitidez RCAS, SGSR 1, Bilinear, Nearest), otimização de RAM para aparelhos de **8 GB**, corte de vegetação/camadas pesadas, pipelines e compute shaders assíncronos e trava de FPS (`30 / 40 / 45 / 60 / Livre`).
  - Perfis prontos em `strawberry-profiles/` para **Red Dead Redemption (`01007820196A6000`)** e **Pokémon: Let's Go, Eevee! (`0100187003A36000`)** usando **Helio G99 + Mali-G57 MC2 + PVK Frost 4.0**.
- **Controles Mobile Estilo RDR1 + Marca d'Água Switch (`dev.strawberry.touch`)**:
  - 3 layouts alternáveis em 1 toque (**A Pé**, **A Cavalo**, **Combate / Dead Eye**).
  - Marca d'água translúcida do botão original do Switch (`A`, `B`, `X`, `Y`, `−`, `+`, `ZL`, `ZR`, `L3`, `R3`) desenhada dentro de cada botão mobile para nunca confundir o mapeamento.
  - Câmera por toque e arrasto direto na metade direita da tela (sem precisar de joystick virtual).

## Como Aplicar no Seu Fork e Compilar o APK na Nuvem (GitHub Actions)

1. Faça um **Fork** de `igawa6/peanuts-native` na sua conta do GitHub e clone o repositório.
2. Extraia o pacote `strawberry-native-fork.zip` e rode o script automático:
   ```bash
   chmod +x apply-strawberry-fork.sh
   ./apply-strawberry-fork.sh /caminho/do/seu/peanuts-native
   ```
3. Faça `git add . && git commit -m "Strawberry Native fork" && git push`.
4. No GitHub, abra a aba **Actions** → **Build Strawberry Native APK** → **Run workflow**.
5. Ao finalizar, baixe o `StrawberryNative-APK` pronto nos **Artifacts** e instale no Android.

## Dica para Mali-G57 + PVK Frost 4.0 e Tradução PT-BR

- **Driver Vulkan (Mali-G57)**: O driver de fábrica da Arm Mali não suporta `placed memory maps`. Instale o driver **PanVK / PVK Frost 4.0** em **Configurações → Driver de GPU → Adicionar driver**.
- **Pokémon: Let's Go, Eevee! em PT-BR**: Por questões legais, o fork não inclui arquivos proprietários de jogos ou patches de terceiros. Importe seu mod RomFS de tradução PT-BR na aba **Mods** do jogo dentro do app.

## Licença

Baseado no projeto open source **Peanuts Native** (`igawa6/peanuts-native`, licença MIT; builds com LSFG/libdmsh_xlate seguem GPL-3.0-or-later conforme `android/NOTICE.md`).
