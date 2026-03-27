/**
 * B.N.A. BIO-BRIDGE v1.9 [THE SYMBIOSIS]
 * Maps Heart Rate (BPM) -> Granular Density + Overgrowth Rate
 */
export class BioBridge {
  constructor(pollenEngine, growthManager) {
    this.pollen     = pollenEngine;
    this.growth     = growthManager;
    this.baseBPM    = 70;
    this.currentBPM = 70;
  }
  ingestHeartRate(bpm) {
    this.currentBPM = bpm;
    this.syncEngineToBody();
  }
  syncEngineToBody() {
    const excitation = Math.max(0, Math.min(1, (this.currentBPM - 60) / 60));
    this.pollen.density     = Math.floor(10 + excitation * 90);
    this.growth.growthRate  = 0.0001 + excitation * 0.0005;
    document.documentElement.style.setProperty('--bio-glow', 'rgba(173,255,47,' + (0.2 + excitation * 0.8) + ')');
    console.log('[B.N.A. SYMBIOSIS] BPM: ' + this.currentBPM + ' | Density: ' + this.pollen.density);
  }
}