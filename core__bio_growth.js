/**
 * B.N.A. BIO-GROWTH v1.7 [THE REBIRTH]
 * Recursive L-System driven by Real-Time FFT Harmonics
 */
export class BioGrowthEngine {
  constructor(canvasCtx, audioAnalyser) {
    this.canvas   = canvasCtx;
    this.analyser = audioAnalyser;
    this.dataArray = new Uint8Array(this.analyser.frequencyBinCount);
    this.maxDepth  = 5;
    this.baseAngle = Math.PI / 4;
  }
  draw(x, y, length, angle, depth) {
    if (depth === 0) return;
    this.analyser.getByteFrequencyData(this.dataArray);
    const lowEnd  = this.dataArray[10]  / 255;
    const highEnd = this.dataArray[200] / 255;
    const endX = x + length * Math.cos(angle);
    const endY = y + length * Math.sin(angle);
    this.canvas.strokeStyle = 'rgba(173,255,47,' + (0.3 + highEnd * 0.7) + ')';
    this.canvas.lineWidth = depth * lowEnd * 2;
    this.canvas.beginPath();
    this.canvas.moveTo(x, y);
    this.canvas.lineTo(endX, endY);
    this.canvas.stroke();
    const nextLength  = length * (0.7 + lowEnd * 0.1);
    const angleJitter = (highEnd - 0.5) * 0.5;
    this.draw(endX, endY, nextLength, angle - this.baseAngle + angleJitter, depth - 1);
    this.draw(endX, endY, nextLength, angle + this.baseAngle - angleJitter, depth - 1);
  }
  update() {
    this.canvas.clearRect(0, 0, this.canvas.canvas.width, this.canvas.canvas.height);
    this.draw(window.innerWidth / 2, window.innerHeight, 100, -Math.PI / 2, this.maxDepth);
  }
}