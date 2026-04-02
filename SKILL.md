---
name: bna-architect-studio
description: B.N.A. Architect Studio v1.9 Symbiosis — hybrid streetwear + Web Audio DSP engine. NFC/bio-sensor apparel bridges physical garments to a real-time audio pipeline running in Android WebView via Capacitor.
license: MIT
metadata:
  project: BAD NEWS MIXING SUITE
  version: "1.9"
  codename: Symbiosis
  author: BAD NEWS ARCHITECT
  stack: [Web Audio API, TensorFlow.js, WaveSurfer.js, Capacitor, Android, Node.js, Express]
---

# B.N.A. Architect Studio — Knowledge Base

## Project Overview

B.N.A. (Building a New Architect) Studio is a hybrid streetwear + audio production ecosystem.
Physical garments embedded with NFC patches, haptic motors, and bio-sensors connect to a
real-time Web Audio engine running in an Android WebView via Capacitor.

Each monthly drop introduces new hardware and a matching DSP software module, building toward
full bio-electric symbiosis between the Founder, their apparel, and the studio.

---

## Architecture

### Boot Sequence (`boot.js`)
Phases 0–11 initialize in strict order:
```
Preflight → AudioContext → Analyser/Scope → GhostBuffer →
Deconstructor → MeltEngine → BioGrowth → PollenSynth →
OvergrowthManager → BioBridge → UIController → Handshakes
```
All modules mount onto `window.BNA` global namespace.

### Core DSP Modules (`core/`)

| Module | Class | Purpose |
|--------|-------|---------|
| `ghost_buffer.js` | `GhostBuffer` | 30-second rolling circular buffer. Double-tap NFC → recall last 30s. Uses `ScriptProcessorNode` at 4096 frames, 44100 Hz. |
| `deconstructor.js` | `BnaDeconstructor` | TensorFlow.js 4-stream neural splitter. Separates audio into stems (kick, melodic, glitch, metallic). |
| `melt_engine.js` | `NeuralBleedEngine` | Cross-stream modulation + recursive feedback delay. `setMeltIntensity(0–1)` — above 0.8 triggers `critical-melt` CSS class + `bna_melt_visual` event. |
| `bio_growth.js` | `BioGrowthEngine` | Recursive L-System fractal HUD driven by real-time FFT harmonics. Low-end → branch width; high-end → angle jitter. Canvas-rendered in lime (`rgba(173,255,47,...)`). |
| `pollen_synth.js` | `HarmonicPollen` | Granular synthesis — harmonic pollen particles driven by frequency data (Month 07). |
| `ui_takeover.js` | `OvergrowthManager` | Persistent UI encroachment — progressive organic overlay that grows over the interface (Month 08). |
| `bio_bridge.js` | `BioBridge` | Bio-electric heart rate bridge — reads sensors from Symbiote Suit (liquid-knit sensors, Month 09). |

### App Layer (`app/`)
- `review_room.js` — Client-side Alpha Wave upload logic (tags waves for master forge)
- `ui_controller.js` — Melt visual event sync (listens for `bna_melt_visual`, toggles CSS states)

### Backend (`backend/server.js`)
- Express.js Review Room server
- `POST /api/review-room/tag` — tags an Alpha Wave `{ waveId, status: 'TAGGED_FOR_MASTER' }`
- Serves audio files from `/vault/alpha_waves/`

### Dashboard (`dashboard.html`)
- B.N.A. Command panel — WaveSurfer.js waveform feed
- Founder leaderboard + thermal activity map
- Color system: `--golden-hour:#FFB347`, `--cyan-pulse:#00F2FF`, `--infra-red:#FF4500`

### Android / Capacitor
- `capacitor.config.json` — WebView config, app ID `com.badnews.architect`
- `AndroidManifest.xml` — NFC intent filters (`nfc_tech_filter.xml`), permissions
- `MainActivity.java/kt` — Capacitor bridge entry point
- `GhostBufferService.java/kt` — Android foreground service for background audio capture
- `BootReceiver.java/kt` — Auto-start on device boot
- CI/CD via `.github/workflows/build.yml` + `google-play-release.yml`

---

## Monthly Drop Timeline

| Month | Name | Hardware | DSP Module |
|-------|------|----------|------------|
| 04 | Thermal Layer | Kinetic Compression Top (NFC sleeve) | Heat-Sink Saturation DSP |
| 05 | Deconstructor | Modular Utility Vest (NTAG424 DNA) | Neural Splitter (TF.js 4-stream) |
| 06 | Critical Melt | Ghost Hoodie (Thermochromic ink) | Neural Bleed + Overclock Engine |
| 07 | Rebirth | Symbiote Shell (Photochromic thread) | L-System HUD + Harmonic Pollen |
| 08 | Overgrowth | Root-Lock Vest (12 haptic motors) | Persistent UI Encroachment |
| 09 | Symbiosis | Symbiote Suit (Liquid-knit sensors) | Bio-Electric Heart Rate Bridge |

---

## Key Patterns & Conventions

### CSS / Visual States
- `body.critical-melt` — activated at melt intensity > 0.8; turns scope stroke `#FF4500`
- `body.bio-active` — activated on rebirth; turns scope stroke `#ADFF2F`
- Default scope stroke: `#00F2FF`

### Events
- `bna_melt_visual` — dispatched by `NeuralBleedEngine` with `{ detail: { intensity } }`
- NFC double-tap — triggers `GhostBuffer.recall()`

### BNA Global Object
```js
window.BNA = {
  ctx,        // AudioContext
  analyser,   // AnalyserNode (fftSize 2048, connects to destination)
  deconstructor, ghost, melt, growth, pollen, overgrowth, bio,
  isBooted,   // bool
  phase       // 0–11 boot phase
}
```

### Gradle / Android Build
- `compileSdk 34`, `minSdk 26`, `targetSdk 34`
- Signing via `KEYSTORE_*` GitHub secrets
- Release track: `internal` → Google Play

---

## RAG Query Guide

**"How does the ghost buffer work?"**
→ See `GhostBuffer` in `core/ghost_buffer.js` — circular Float32Array, ScriptProcessorNode, NFC double-tap triggers recall.

**"What happens at critical melt?"**
→ `NeuralBleedEngine.setMeltIntensity()` above 0.8 → fires `bna_melt_visual` event + `critical-melt` CSS class.

**"How does bio data get into the audio?"**
→ `BioBridge` (Month 09) reads heart rate from liquid-knit sensors on the Symbiote Suit and bridges to the Web Audio pipeline via `boot.js`.

**"What is the boot order?"**
→ 11-phase sequence in `boot.js`. Never skip phases — each module depends on the previous.

**"How do I add a new DSP module?"**
→ Create class in `core/`, import in `boot.js`, add boot phase, mount to `window.BNA`, wire to analyser chain.
