# Caduco Music

Player de áudio nativo Android moderno, veloz e focado exclusivamente em música e reprodução local de alta fidelidade, desenvolvido em Kotlin e Jetpack Compose (Material 3) com a stack Media3 (ExoPlayer).

---

## Principais Funcionalidades

- **Tocar Tudo no Aleatório (Shuffle All)**: Botão hero com gradiente neon para carregar e reproduzir instantaneamente todos os arquivos de áudio do dispositivo no modo aleatório.
- **Exclusão Permanente Direta do Player**: Exclua arquivos de áudio indesejados diretamente da tela de reprodução ou da fila com diálogo de confirmação segura (avança automaticamente para a próxima faixa e remove o arquivo físico do armazenamento).
- **Controles de Repetição e Aleatório Completos**:
  - Repetir Desligado
  - Repetir Todas as Faixas
  - Repetir a Mesma Música Atual (Repeat One)
  - Ligar/Desligar Aleatório na fila ativa
- **Transmissão DLNA / UPnP para Smart TVs**:
  - Descoberta automática de renderers e Smart TVs na mesma rede Wi-Fi via protocolo SSDP multicast.
  - Servidor HTTP local embutido (NanoHTTPD) para streaming direto de áudio sem perdas.
  - Controle remoto de reprodução direto pelo aplicativo.
- **Central de Letras e Download Automático em Lote**:
  - Download automático de letras sincronizadas (.lrc) e texto puro via API pública LRCLib e fallback lyrics.ovh.
  - Sincronização em segundo plano para todas as músicas do celular com dashboard de status (Baixadas, Não Achadas, Erros, Pendentes).
  - Navegador web integrado com interceptador inteligente de cópia: ao copiar a letra de qualquer site, o app pergunta se deseja associar o texto à faixa e salva localmente.
- **Download Automático de Capas de Álbum em Alta Resolução**:
  - Busca automática de artes de capa em alta resolução (600x600 / 1000x1000) via iTunes Search API e Deezer API.
  - Cache local persistente para visualização offline.
- **Compartilhamento de Áudios**: Envio do arquivo de áudio original para outros apps (WhatsApp, Drive, Telegram, E-mail) via `FileProvider`.
- **Reprodução em Segundo Plano**: `MediaSessionService` compatível com controles na barra de notificações e tela de bloqueio do Android.

---

## Stack Tecnológica

- **Linguagem**: Kotlin 2.0.21
- **Interface**: Jetpack Compose (BOM 2024.12.01, Material 3, Material Icons Extended)
- **Engine de Áudio**: AndroidX Media3 1.5.1 (ExoPlayer, MediaSession, MediaSessionService)
- **Carregamento de Imagens**: Coil Compose 2.7.0
- **Rede e Streaming**: OkHttp 4.12.0, NanoHTTPD 2.3.1
- **Concorrência**: Kotlin Coroutines e StateFlow
- **Compatibilidade**: Android 8.0 (API 26) até Android 15+ (API 35)

---

## Como Compilar o Projeto

1. Clone o repositório:
   ```bash
   git clone https://github.com/caducosilva/caduco-music.git
   cd caduco-music
   ```

2. Compile o APK de depuração:
   ```bash
   ./gradlew assembleDebug
   ```

3. O arquivo APK será gerado em:
   ```
   app/build/outputs/apk/debug/app-debug.apk
   ```

4. Instale no dispositivo via ADB:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

---

## Licença

Este projeto está licenciado sob os termos da licença [MIT](LICENSE).
