# Mapa Vet: mapa de execução para internação veterinária

App Android nativo (WebView + SQLite) com interface pensada primeiro para celular.

## Funcionalidades
- **Mapa de execução** por dia (grade de 24 h por paciente) com cores: realizado, parcial, atrasado, agora, programado e não realizado. Também tem uma visão em **Lista** para o plantão.
- Toque num horário para abrir a **Programação**: marque como realizado com um toque, ou abra o **Agendamento** (situação, realizado em, hora, botão Agora, observações).
- Na Programação também ficam os botões **+ Parâmetros clínicos**, **Ocorrência**, **Peso**, **Avulso** e **Abrir prontuário**.
- **Pacientes** com foto (câmera ou galeria), nº de prontuário, espécie, sexo, raça, idade, peso, tutor, motivo e alertas. Dar alta ou reinternar.
- **Prontuário / histórico** em linha do tempo: execuções, relatórios médicos (com modelo), ocorrências, peso e parâmetros clínicos. Tem filtros e ordenação.
- **Prescrição**: dose, unidade, via, frequência (1 h a 72 h ou dose única), início e duração. Os horários entram no mapa sozinhos. Dá para editar, suspender e excluir.
- **Persistência**: SQLite no aparelho (`mapavet.db`). Backup e restauração em arquivo `.txt` (JSON), salvo em `Download/MapaVet`.

## Como gerar o APK

### Opção A: GitHub (sem instalar nada)
1. Crie um repositório no GitHub e envie esta pasta (o arquivo `.github/workflows/build-apk.yml` já está incluído).
2. Abra a aba **Actions**. O build "Build APK" roda sozinho a cada push e leva uns 3 minutos.
3. Abra a execução concluída e baixe o artefato **MapaVet-apk** (um .zip com o `app-debug.apk`).
4. No celular, abra o APK e permita "instalar apps desconhecidos".

### Opção B: Android Studio
Abra a pasta no Android Studio, espere o Gradle sincronizar e use **Build > Build APK(s)**.

### Opção C: linha de comando (com o Android SDK instalado)
```
./gradlew assembleDebug
# APK em app/build/outputs/apk/debug/app-debug.apk
```

## Estrutura
- `app/src/main/assets/index.html`: a interface inteira (HTML/CSS/JS, sem dependências).
- `app/src/main/java/br/vet/mapa/MainActivity.java`: WebView, câmera/galeria e botão voltar.
- `app/src/main/java/br/vet/mapa/DbBridge.java`: SQLite exposto ao JavaScript como `window.AndroidDB`.

O mesmo `index.html` também roda no navegador. Nesse caso os dados ficam no IndexedDB.
