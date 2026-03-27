/**
 * B.N.A. ARCHITECT — MASTER BOOT SEQUENCE v1.9 [SYMBIOSIS]
 * Boot Order: Preflight > AudioContext > Analyser > GhostBuffer >
 *   Deconstructor > MeltEngine > BioGrowth > PollenSynth >
 *   OvergrowthManager > BioBridge > UIController > Handshakes
 */
import { BnaDeconstructor }  from './core/deconstructor.js';
import { GhostBuffer }       from './core/ghost_buffer.js';
import { NeuralBleedEngine } from './core/melt_engine.js';
import { BioGrowthEngine }   from './core/bio_growth.js';
import { HarmonicPollen }    from './core/pollen_synth.js';
import { OvergrowthManager } from './core/ui_takeover.js';
import { BioBridge }         from './core/bio_bridge.js';

window.BNA = { ctx: null, analyser: null, deconstructor: null, ghost: null,
  melt: null, growth: null, pollen: null, overgrowth: null, bio: null,
  isBooted: false, phase: 0 };

function log(phase, msg) {
  window.BNA.phase = phase;
  const status = document.getElementById('system-status');
  const bar    = document.getElementById('boot-bar');
  const pct    = Math.round((phase / 11) * 100);
  if (status) status.innerText = '[' + String(phase).padStart(2,'0') + '/11] ' + msg;
  if (bar)    bar.style.width  = pct + '%';
  console.log('[B.N.A. BOOT | Phase ' + phase + '] ' + msg);
}

function preflight() {
  log(0, 'Preflight Check...');
  if (!window.AudioContext && !window.webkitAudioContext) { log(0,'ABORT: Web Audio not supported.'); return false; }
  return true;
}

function bootAudioContext() {
  log(1, 'Booting AudioContext...');
  window.BNA.ctx = new (window.AudioContext || window.webkitAudioContext)();
  if (window.BNA.ctx.state === 'suspended') window.BNA.ctx.resume();
}

function bootAnalyser() {
  log(2, 'Initializing Analyser + Scope...');
  const { ctx } = window.BNA;
  window.BNA.analyser = ctx.createAnalyser();
  window.BNA.analyser.fftSize = 2048;
  window.BNA.analyser.connect(ctx.destination);
  const canvas = document.getElementById('scope');
  const canvasCtx = canvas.getContext('2d');
  const dataArray = new Uint8Array(window.BNA.analyser.frequencyBinCount);
  function drawScope() {
    requestAnimationFrame(drawScope);
    window.BNA.analyser.getByteTimeDomainData(dataArray);
    canvas.width  = canvas.parentElement.clientWidth;
    canvas.height = canvas.parentElement.clientHeight;
    canvasCtx.fillStyle = 'rgba(10,10,11,0.2)';
    canvasCtx.fillRect(0, 0, canvas.width, canvas.height);
    canvasCtx.lineWidth = 2;
    const isMelting = document.body.classList.contains('critical-melt');
    const isReborn  = document.body.classList.contains('bio-active');
    canvasCtx.strokeStyle = isMelting ? '#FF4500' : isReborn ? '#ADFF2F' : '#00F2FF';
    canvasCtx.beginPath();
    const sliceWidth = canvas.width / window.BNA.analyser.frequencyBinCount;
    let x = 0;
    for (let i = 0; i < window.BNA.analyser.frequencyBinCount; i++) {
      const v = dataArray[i] / 128.0, y = v * canvas.height / 2;
      i === 0 ? canvasCtx.moveTo(x, y) : canvasCtx.lineTo(x, y);
      x += sliceWidth;
    }
    canvasCtx.lineTo(canvas.width, canvas.height / 2);
    canvasCtx.stroke();
  }
  drawScope();
}

function bootGhostBuffer() {
  log(3, 'Activating Ghost Buffer...');
  window.BNA.ghost = new GhostBuffer(window.BNA.ctx);
  window.BNA.analyser.connect(window.BNA.ghost.processor);
  window.BNA.ghost.processor.connect(window.BNA.ctx.destination);
  window.BNA.ghost.start();
}

async function bootDeconstructor() {
  log(4, 'Loading Neural Deconstructor (TF.js)...');
  window.BNA.deconstructor = new BnaDeconstructor(window.BNA.ctx);
  await waitFor(() => window.BNA.deconstructor.isModelLoaded, 10000);
  log(4, 'Neural Splitter: ONLINE.');
}

function bootMeltEngine() {
  log(5, 'Wiring Neural Bleed (Critical Melt)...');
  window.BNA.melt = new NeuralBleedEngine(window.BNA.ctx, window.BNA.deconstructor.streams);
  window.BNA.melt.setMeltIntensity(0);
  const meltFader = document.getElementById('fader-melt');
  if (meltFader) meltFader.addEventListener('input', (e) => window.BNA.melt.setMeltIntensity(parseFloat(e.target.value)));
}

function bootBioGrowth() {
  log(6, 'Sprouting L-System Bio Growth...');
  const bioCanvas = document.getElementById('bio-canvas');
  const bioCtx    = bioCanvas.getContext('2d');
  window.BNA.growth = new BioGrowthEngine(bioCtx, window.BNA.analyser);
  document.body.classList.add('bio-active');
  function growLoop() {
    requestAnimationFrame(growLoop);
    bioCanvas.width  = window.innerWidth;
    bioCanvas.height = window.innerHeight;
    window.BNA.growth.update();
  }
  growLoop();
}

function bootPollenSynth() {
  log(7, 'Initializing Harmonic Pollen Swarm...');
  const silentBuffer = window.BNA.ctx.createBuffer(1, window.BNA.ctx.sampleRate * 30, window.BNA.ctx.sampleRate);
  window.BNA.pollen = new HarmonicPollen(window.BNA.ctx, silentBuffer);
  window.BNA.pollen.isSwarming = true;
  const bioCanvas = document.getElementById('bio-canvas');
  bioCanvas.style.pointerEvents = 'auto';
  bioCanvas.addEventListener('pointermove', (e) => {
    window.BNA.pollen.triggerSwarm(e.clientX / window.innerWidth, e.clientY / window.innerHeight);
  });
}

function bootOvergrowthManager() {
  log(8, 'Activating Overgrowth Manager...');
  window.BNA.overgrowth = new OvergrowthManager();
  const loop = () => {
    requestAnimationFrame(loop);
    window.BNA.overgrowth.updateNutrients(window.BNA.ctx?.state === 'running');
  };
  loop();
  const pruneBtn = document.getElementById('btn-prune');
  if (pruneBtn) pruneBtn.addEventListener('click', () => window.BNA.overgrowth.prune());
}

function bootBioBridge() {
  log(9, 'Bridging Bio-Electric Link...');
  window.BNA.bio = new BioBridge(window.BNA.pollen, window.BNA.overgrowth);
  const connectBtn = document.getElementById('btn-biometric');
  if (connectBtn) {
    connectBtn.addEventListener('click', async () => {
      try {
        if (!navigator.bluetooth) throw new Error('Bluetooth not supported.');
        const device      = await navigator.bluetooth.requestDevice({ filters: [{ services: ['heart_rate'] }] });
        const server      = await device.gatt.connect();
        const service     = await server.getPrimaryService('heart_rate');
        const measurement = await service.getCharacteristic('heart_rate_measurement');
        await measurement.startNotifications();
        measurement.addEventListener('characteristicvaluechanged', (e) => window.BNA.bio.ingestHeartRate(e.target.value.getUint8(1)));
        log(9, 'Bio-Link: ACTIVE');
      } catch (err) { simulateBPM(); }
    });
  } else { simulateBPM(); }
}

function simulateBPM() {
  let tick = 0;
  setInterval(() => {
    tick += 0.05;
    if (window.BNA.bio) window.BNA.bio.ingestHeartRate(70 + Math.round(Math.sin(tick) * 20));
  }, 1000);
}

function bootUIController() {
  log(10, 'Syncing UI Controller...');
  window.addEventListener('bna_melt_visual', (e) => {
    const intensity = e.detail.intensity;
    document.documentElement.style.setProperty('--melt-factor', intensity);
    if (intensity > 0.8) {
      document.body.classList.add('critical-melt');
      document.querySelectorAll('.status-text').forEach(t => t.classList.add('overclocked'));
    } else {
      document.body.classList.remove('critical-melt');
      document.querySelectorAll('.status-text').forEach(t => t.classList.remove('overclocked'));
    }
  });
}

function bootHandshakes() {
  log(11, 'System: ONLINE | Architect Active');
  window.addEventListener('keydown', (e) => {
    switch(e.key.toLowerCase()) {
      case 't': triggerThermalPulse(); break;
      case 'd': triggerDeconstruct(); break;
      case 'p': window.BNA.overgrowth?.prune(); break;
      case 'r': triggerGhostRecall(); break;
      case 'm':
        const cur = parseFloat(document.documentElement.style.getPropertyValue('--melt-factor') || 0);
        window.BNA.melt?.setMeltIntensity(cur > 0.5 ? 0 : 0.9);
        break;
    }
  });
  if ('NDEFReader' in window) {
    const reader = new NDEFReader();
    reader.scan().then(() => reader.addEventListener('reading', () => triggerThermalPulse())).catch(()=>{});
  }
  window.BNA.isBooted = true;
  document.body.classList.add('bna-booted');
}

function waitFor(condition, timeoutMs = 5000) {
  return new Promise((resolve, reject) => {
    const start = Date.now();
    const check = () => {
      if (condition()) return resolve();
      if (Date.now() - start > timeoutMs) return reject(new Error('Timeout'));
      setTimeout(check, 100);
    };
    check();
  });
}

window.triggerThermalPulse = function() {
  document.body.classList.add('bna-thermal-active');
  document.getElementById('system-status').innerText = 'Handshake: Kinetic Gear Detected';
  if (navigator.vibrate) navigator.vibrate([100, 50, 200]);
  if (window.BNA.melt) window.BNA.melt.setMeltIntensity(0.4);
};

window.triggerDeconstruct = async function() {
  if (!window.BNA.ghost || !window.BNA.deconstructor) return;
  const recalled = window.BNA.ghost.recall();
  await window.BNA.deconstructor.split(recalled);
  window.BNA.pollen.buffer = recalled;
};

window.triggerGhostRecall = function() {
  if (!window.BNA.ghost) return;
  const recalled = window.BNA.ghost.recall();
  console.log('[B.N.A. GHOST] Recalled:', recalled.duration.toFixed(1), 'seconds');
};

export async function bootBNA() {
  if (window.BNA.isBooted) return;
  try {
    if (!preflight()) return;
    bootAudioContext();
    bootAnalyser();
    bootGhostBuffer();
    await bootDeconstructor();
    bootMeltEngine();
    bootBioGrowth();
    bootPollenSynth();
    bootOvergrowthManager();
    bootBioBridge();
    bootUIController();
    bootHandshakes();
  } catch(err) {
    console.error('[B.N.A. BOOT ERROR]', err);
    document.getElementById('system-status').innerText = 'BOOT FAILED: ' + err.message;
  }
}