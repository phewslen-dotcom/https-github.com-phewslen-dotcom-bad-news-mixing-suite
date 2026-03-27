/**
 * B.N.A. UI ENCROACHMENT v1.8 [THE OVERGROWTH]
 * Persistent Mycelium Growth — audio = fertilizer
 */
export class OvergrowthManager {
  constructor() {
    this.nutrientLevel = 0;
    this.growthRate    = 0.0001;
    const saved = localStorage.getItem('bna_nutrients');
    if (saved) this.nutrientLevel = parseFloat(saved);
  }
  updateNutrients(audioActive) {
    const boost = audioActive ? 5 : 1;
    this.nutrientLevel = Math.min(1.0, this.nutrientLevel + this.growthRate * boost);
    localStorage.setItem('bna_nutrients', this.nutrientLevel);
    this.syncUItoGrowth();
  }
  syncUItoGrowth() {
    const root = document.documentElement;
    root.style.setProperty('--vine-thickness', (1 + this.nutrientLevel * 5) + 'px');
    root.style.setProperty('--hud-opacity',    (1 - this.nutrientLevel * 0.4) + '');
    if (this.nutrientLevel > 0.7) this.applyUIInterference();
  }
  applyUIInterference() {
    document.querySelectorAll('.bna-control').forEach(btn => {
      btn.style.filter = 'blur(' + this.nutrientLevel + 'px) hue-rotate(' + (this.nutrientLevel * 20) + 'deg)';
      btn.style.pointerEvents = this.nutrientLevel > 0.9 ? 'none' : 'auto';
    });
    if (this.nutrientLevel > 0.95) console.warn('[B.N.A.] CRITICAL OVERGROWTH: UI COMPROMISED.');
  }
  prune() {
    this.nutrientLevel = 0.1;
    localStorage.setItem('bna_nutrients', this.nutrientLevel);
    console.log('[B.N.A.] UI PRUNED. GROWTH RESET.');
  }
}