# KORVIL Áudio Virtual

Um fone Bluetooth vira microfone, o outro vira saída de áudio.
Funciona com qualquer um dos dois (Redmi, H'Maston ou outro), com
reconhecimento automático e escolha guardada.

- `index.html` + `manifest.json` + `sw.js` — interface para celular e
  computador (navegador). Procura Bluetooth pelo navegador e testa
  falar/ouvir.
- Aplicativo Android (`app/`, APK `KORVIL-Audio-Virtual.apk`) — procura
  automaticamente ao abrir: Bluetooth pareado e próximo, clássico e BLE (inclusive sem
  nome/oculto), redes Wi-Fi (inclusive ocultas, sem nome) e entradas/
  saídas de áudio. Botões: Procurar tudo, Trocar funções, Conectar
  fones e Testar falar e ouvir.

Limite real: alguns aparelhos Android só aceitam um fone Bluetooth de
áudio por vez. Nesse caso o teste mostra, e o plano B é um fone
Bluetooth para saída + microfone USB ou o celular como microfone.

Cópia também no repositório do Ômega, pasta `audio-virtual/`, para ficar tudo junto nas pastas de cada app. A cópia original na K-ONVERSA continua lá. Sem instalar: abrir `index.html` pelo GitHub Pages.
