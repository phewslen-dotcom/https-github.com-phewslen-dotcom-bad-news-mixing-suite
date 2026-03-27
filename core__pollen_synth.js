/**
 * B.N.A. HARMONIC POLLEN v1.7 [GRANULAR SWARM]
 * Shatters Melted audio into ambient grain clouds
 */
export class HarmonicPollen {
  constructor(audioCtx, meltedBuffer) {
    this.ctx    = audioCtx;
    this.buffer = meltedBuffer;
    this.isSwarming = false;
    this.grainSize = 0.15;
    this.overlap   = 0.5;
    this.density   = 20;
  }
  triggerSwarm(x, y) {
    if (!this.isSwarming) return;
    for (let i = 0; i < this.density; i++) {
      const now         = this.ctx.currentTime;
      const grainOffset = (x * this.buffer.duration) + (Math.random() * 0.1);
      const pitchShift  = 1.0 + (y * (Math.random() - 0.5) * 0.2);
      this.createPollenGrain(grainOffset, pitchShift, now + (i * 0.05));
    }
  }
  createPollenGrain(offset, pitch, time) {
    const source   = this.ctx.createBufferSource();
    const envelope = this.ctx.createGain();
    source.buffer             = this.buffer;
    source.playbackRate.value = pitch;
    envelope.gain.setValueAtTime(0, time);
    envelope.gain.linearRampToValueAtTime(0.3, time + this.grainSize / 2);
    envelope.gain.linearRampToValueAtTime(0,   time + this.grainSize);
    source.connect(envelope);
    envelope.connect(this.ctx.destination);
    source.start(time, offset, this.grainSize);
    source.stop(time  + this.grainSize);
  }
}