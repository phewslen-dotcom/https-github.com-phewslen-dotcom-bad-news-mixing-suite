/**
 * B.N.A. NEURAL BLEED v1.6 [CRITICAL MELT]
 * Cross-Stream Modulation & Recursive Feedback
 */
export class NeuralBleedEngine {
  constructor(audioCtx, deconstructorStreams) {
    this.ctx = audioCtx;
    this.streams = deconstructorStreams;
    this.feedbackLoop = this.ctx.createDelay(1.0);
    this.feedbackGain = this.ctx.createGain();
    this.initMeltLogic();
  }
  initMeltLogic() {
    this.streams.glitch.connect(this.feedbackLoop);
    this.feedbackLoop.connect(this.feedbackGain);
    this.feedbackGain.connect(this.streams.metallic);
    this.feedbackGain.gain.value = 0;
    this.feedbackLoop.delayTime.value = 0.05;
  }
  setMeltIntensity(value) {
    const now = this.ctx.currentTime;
    this.feedbackGain.gain.setTargetAtTime(value * 0.8, now, 0.1);
    this.feedbackLoop.delayTime.setTargetAtTime(0.01 + (value * 0.2), now, 0.2);
    if (value > 0.8) {
      console.warn('[B.N.A.] CRITICAL TEMPERATURE: NEURAL WEIGHTS DECAYING.');
      window.dispatchEvent(new CustomEvent('bna_melt_visual', { detail: { intensity: value } }));
    }
  }
}