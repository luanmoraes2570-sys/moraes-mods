# Moraes Mods — Multi-Profile Spoofer (v2.5)

Mod menu com **spoofer de dispositivo real** para Rio Rise (`com.riorise.game`).

Menu flutuante + farm automático + troca de identidade de hardware em 5 camadas,
com **interceptação nativa** de `__system_property_get` dentro do processo do jogo.

---

## Como funciona (arquitetura)

```
┌─────────────────────────────────────────────────────────────────────┐
│  APP (Moraes Mods)                                                  │
│   Spoof.java     → gera o perfil completo (build.prop real)         │
│   SpoofUI.java   → painel das 5 camadas                             │
│   Nativo.java    → ponte JNI                                        │
└───────────────┬─────────────────────────────────────────────────────┘
                │ grava /data/data/com.riorise.game/files/.moraes_spoof
                │ (chown pro uid do jogo)
                ▼
┌─────────────────────────────────────────────────────────────────────┐
│  LSPOSED  (módulo Xposed — escopo: com.riorise.game)                │
│   EntradaModulo.java → entry point                                  │
│   HookJava.java      → Build.*, VERSION.*, Settings.Secure,         │
│                        TelephonyManager, AdvertisingIdClient,         │
│                        SystemProperties                             │
└───────────────┬─────────────────────────────────────────────────────┘
                │ System.load() da lib extraída do APK
                ▼
┌─────────────────────────────────────────────────────────────────────┐
│  LIB NATIVA  (arm64-v8a)  — roda DENTRO do jogo                     │
│   plthook.cpp    → GOT/PLT hook (arm64)                             │
│   moraesspoof.cpp→ __system_property_get                            │
│                    __system_property_read_callback                  │
│                                                                     │
│   Pega as leituras em C++: librio.so (engine), libapp.so (Dart),    │
│   libflutter.so, anti-root (libtoolChecker) e anti-VM (libImmEmu).   │
└─────────────────────────────────────────────────────────────────────┘
```

**Por que duas camadas?**
- O Java não alcança quem lê propriedade em C++.
- O C++ não alcança o `Build.MODEL` que já está em cache na memória do app.
- Juntos, cobrem tudo — e a máscara fica **só dentro do jogo**. Nada fora dele
  enxerga o dispositivo falso.

---

## As 5 camadas trocadas (tudo de uma vez)

| # | Camada | O que muda |
|---|--------|------------|
| 1 | **build.prop** | brand, manufacturer, model, device, product, board, hardware, fingerprint, build.id, display.id, incremental, release, sdk, security_patch, date, date.utc, type, tags, description, abi, density, locale (38 chaves) |
| 2 | **Serial** | `ro.serialno` + `ro.boot.serialno` + `Build.SERIAL` + `Build.getSerial()` |
| 3 | **Android ID** | `settings_ssaid.xml` do pacote + `Settings.Secure.getString(android_id)` |
| 4 | **GAID** | Google Advertising ID (`AdvertisingIdClient.getAdvertisingIdInfo`) |
| 5 | **IMEI / MAC** | `TelephonyManager` (IMEI, MEID, IMSI, linha, serial do SIM) + `WifiInfo.getMacAddress` + `NetworkInterface` |

---

## 16 perfis reais (não inventados)

| Marca | Modelos |
|-------|---------|
| Samsung | Galaxy A15 (SM-A155M), A54 5G (SM-A546E), A14 (SM-A145M), S23 Ultra (SM-S918B) |
| Xiaomi | Redmi Note 12 (23021RAAEG), Poco X5 (22111317PG), Redmi Note 11 (2201117TG) |
| Motorola | moto g84 5G (XT2347-1), moto g73 5G (XT2237-1), moto g22 (XT2231-1) |
| Google | Pixel 7a (GX7AS), Pixel 6 (GQ4YC) |
| realme | C55 (RMX3710), 9 Pro (RMX3393) |
| OPPO | A17 (CPH2477) |
| Infinix | Hot 40i (X6831) |

Cada perfil carrega o **fingerprint no formato que o Android espera**:

```
samsung/a15xmdd/a15xm:14/UP1A.231005.007/A155MUBU2BWL1:user/release-keys
```

E os identificadores no formato certo de cada marca (Samsung `R58N70ABCDE`,
Xiaomi hex 8, Motorola/Pixel 14 alnum, realme/OPPO 16 alnum) + IMEI com
dígito verificador **Luhn válido** + GAID em UUID v4 + MAC localmente
administrado (`02:00:00:xx:xx:xx`).

---

## Instalação

### 1. Pré-requisitos
- Android 8.0+ (minSdk 26), **arm64-v8a**
- **Root** (Magisk / KernelSU) + **LSPosed** instalado
- Rio Rise instalado

### 2. Instalar o APK
```
adb install -r MoraesMods.apk
```
(o APK é assinado com o keystore do projeto — atualiza por cima da versão antiga)

### 3. Ativar o módulo
1. Abre o **LSPosed Manager**
2. Módulos → **Moraes Mods** → ativa
3. **Escopo** → marca só `com.riorise.game` (já vem pré-selecionado)
4. Força a parada do Rio Rise e abre de novo

### 4. Gerar e aplicar
1. Abre o app → **🎭 SPOOF** (fica do lado do DISCORD 2)
2. **🆕 GERAR NOVO** (aleatório) ou **🎛 ESCOLHER MODELO** (escolhe a dedo)
3. **🥷 MODO STEALTH** → grava o perfil pro módulo ler dentro do jogo
   - não mexe no sistema, não precisa reboot, invisível fora do jogo
4. Ou **✅ APLICAR NO SISTEMA** → resetprop global + `settings_ssaid`
   - pega qualquer app, mas o Android ID só vale depois de reiniciar

---

## Os dois modos

### 🥷 MODO STEALTH (recomendado)
- Grava o perfil em `/data/data/com.riorise.game/files/.moraes_spoof`
- O módulo lê e aplica **dentro do processo do jogo**
- **Não altera nada no sistema** — pra qualquer outro app ou pro Play Services,
  o aparelho continua original
- **Não precisa reboot**
- Precisa do LSPosed com o escopo certo

### ✅ MODO SISTEMA
- `resetprop` em todas as 38 propriedades (property service)
- Edita `settings_ssaid.xml` do pacote (android_id)
- Pega **qualquer** app, mas suja o sistema
- **android_id só vale depois de reiniciar o aparelho**
- Faz backup `.moraesbak` do XML — **↩ RESTAURAR ORIGINAL** volta tudo

---

## O que é real e o que não é

### ✅ Funciona
- Trocar build.prop / fingerprint / modelo / serial / android_id / GAID / IMEI / MAC
- Interceptar `__system_property_get` e `__system_property_read_callback` (C++)
- Rotação automática (30 / 60 / 15 min) — troca sozinho
- Os hooks Java (Build, Settings, Telephony, GAID)
- Farm automático por gravação de gestos
- Anti-ban (ritmo variado, hesitadas, descanso automático)

### ❌ Não dá (e nenhum app faz)
- **Sem root**: um app comum não escreve o que outro app lê. É limite do kernel.
  Sem root, o spoof vale só pro próprio app.
- **IP**: o servidor vê o IP da tua conexão. Não existe "inventar IP" dentro do
  app — só VPN/proxy troca de verdade.
- **Grana / gemas**: server-side, não fica no cliente.
- **Aimbot / ESP / NoClip**: o Rio Rise é Flutter (Dart AOT) + C++ nativo.
  Isso exige engenharia reversa pesada da snapshot Dart — não é switch.

---

## Compilar

### Opção A — script manual (funciona neste ambiente)
```bash
export MORAES_NDK=/caminho/do/android-ndk-r27c
bash build-manual.sh
# → MoraesMods.apk
```

### Opção B — Gradle
```bash
export MORAES_NDK=/caminho/do/android-ndk-r27c   # ou instala o NDK 27.2 pelo sdkmanager
./gradlew assembleRelease
# → app/build/outputs/apk/release/app-release.apk
```

### Opção C — GitHub Actions
Push na branch → o workflow `Build APK` instala SDK 35 + NDK 27.2 e sobe o
artefato `MoraesMods-apk`.

---

## Estrutura

```
app/src/main/
├── java/com/moraes/mods/
│   ├── MainActivity.java        tela principal + botão SPOOF
│   ├── SpoofUI.java             painel Multi-Profile (5 camadas)
│   ├── Spoof.java               motor: 16 perfis + build.prop + root
│   ├── Nativo.java              ponte JNI
│   ├── FloatingMenuService.java menu flutuante
│   ├── KeeperService.java       mantém o serviço vivo
│   ├── KeyCheck.java            key system
│   ├── ApkProvider.java         updater
│   └── hook/
│       ├── EntradaModulo.java   entry point Xposed
│       └── HookJava.java        hooks Java (Build/Settings/Telephony/GAID)
├── cpp/
│   ├── CMakeLists.txt
│   ├── moraesspoof.cpp          hooks nativos (__system_property_*)
│   └── plthook.cpp/.h           GOT/PLT hook arm64
├── assets/xposed_init
└── AndroidManifest.xml          + meta-data xposed
```

---

## Aviso

Farm automatizado e spoof de dispositivo **podem** ser detectados pelo servidor
do jogo. Ninguém pode prometer risco zero. O que reduz de verdade:

- não usar em PvP / ranking / evento competitivo
- rodar 40–60 min e parar 10–20 (o app já faz sozinho)
- testar num secundário antes de levar pra conta principal

O spoof mexe em propriedades do sistema no MODO SISTEMA. Se algo der errado,
**↩ RESTAURAR ORIGINAL** volta tudo — ou um reboot limpa as propriedades
(resetprop é memória).
