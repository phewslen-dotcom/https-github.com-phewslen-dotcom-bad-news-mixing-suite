/**
 * B.N.A. RECALL GHOST v1.5 [SHADOW CAPTURE]
 * 30-Second Rolling Circular Buffer
 * Double-tap NFC patch -> recall last 30 seconds
 */
export class GhostBuffer {
  constructor(audioCtx, sampleRate = 44100) {
    this.ctx = audioCtx;
    this.seconds = 30;
    this.bufferSize = sampleRate * this.seconds;
    this.memory = new Float32Array(this.bufferSize);
    this.writeIndex = 0;
    this.isCapturing = false;
    this.processor = this.ctx.createScriptProcessor(4096, 1, 1);
    this.processor.onaudioprocess = (e) => this.record(e);
  }
  record(e) {
    if (!this.isCapturing) return;
    const input = e.inputBuffer.getChannelData(0);
    for (let i = 0; i < input.length; i++) {
      this.memory[this.writeIndex] = input[i];
      this.writeIndex = (this.writeIndex + 1) % this.bufferSize;
    }
  }
  start() {
    this.isCapturing = true;
    console.log('[GHOST] Shadow Capture: ACTIVE.');
  }
  recall() {
    const ghostBuffer = this.ctx.createBuffer(1, this.bufferSize, this.ctx.sampleRate);
    const output = ghostBuffer.getChannelData(0);
    for (let i = 0; i < this.bufferSize; i++) {
      output[i] = this.memory[(this.writeIndex + i) % this.bufferSize];
    }
    console.log('[GHOST] 30 Seconds Recalled from the Void.');
    return ghostBuffer;
  }
}