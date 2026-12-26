![Caduco Music](documentacao/imagens/capa.png)

# Caduco Music

Toca as músicas que já estão no celular, com letra, capa e botão para mandar para a TV. Um toque em **Tocar tudo** e pronto.

| | |
| :-- | :-- |
| Aparelho | Android 8 ou mais novo |
| Linguagem | Kotlin e Jetpack Compose |
| Player | Media3 (ExoPlayer) |
| Licença | [MIT](LICENSE) |

<p>
  <img src="documentacao/imagens/tela-1.png" width="250" alt="Lista de músicas">
  <img src="documentacao/imagens/tela-2.png" width="250" alt="Tocando agora">
</p>

## O que faz

| Recurso | Detalhe |
| :-- | :-- |
| Tocar tudo | Todas as músicas do aparelho, em ordem aleatória |
| Segundo plano | Controles na notificação e na tela bloqueada |
| Letras | Baixa sozinho a letra de todas as músicas, sincronizada quando existe |
| Capas | Procura a capa do álbum e guarda para usar sem internet |
| TV | Envia o som para televisões da mesma rede Wi-Fi (DLNA) |
| Arquivos | Compartilha ou exclui a música sem sair do player |

## Como funciona

```text
 músicas do aparelho
        |
        v
 lista e busca ------> toca (Media3) ------> alto-falante, fone ou Bluetooth
        |                   |
        |                   +--------------> TV na mesma rede (DLNA)
        v
 letra: LRCLib, depois lyrics.ovh
 capa:  iTunes, depois Deezer
        |
        v
 guardado no aparelho para usar sem internet
```

Para procurar letra e capa, o aplicativo envia só o nome da música e do artista. A exclusão apaga o arquivo do aparelho e sempre pede confirmação.

## Compilar

Precisa de JDK 21 e do Android SDK 35.

```bash
git clone https://github.com/caducosilva/caduco-music.git
cd caduco-music
./gradlew assembleDebug
```

O instalador sai em `app/build/outputs/apk/debug/`.

## Estrutura

| Pasta | Função |
| :-- | :-- |
| `player/` | Reprodução e fila |
| `lyrics/`, `data/` | Letras, capas e biblioteca |
| `dlna/` | Envio para a TV |
| `ui/` | Telas e tema |

## Histórico

| Versão | Data | Mudança |
| :-- | :-- | :-- |
| 1.1.0 | 26/12/2026 | Visual novo, ícone próprio e o player volta a aparecer ao reabrir o app |
| 1.0.0 | | Primeira versão |

## Apoie

Se ajudou, um Pix é bem-vindo: `f74458dc-2a36-49bd-9250-1cef4365ebb8`

Feito por [Carlos Eduardo](https://github.com/caducosilva), sob licença [MIT](LICENSE).
