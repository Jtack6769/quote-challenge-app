class SoundEngine {
  private ctx: AudioContext | null = null;
  private muted = false;

  public isMuted(): boolean {
    return this.muted;
  }

  public setMuted(val: boolean): void {
    this.muted = val;
  }

  private getContext(): AudioContext | null {
    if (this.muted || typeof window === 'undefined') return null;
    if (!this.ctx) {
      const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      if (!AudioCtx) return null;
      this.ctx = new AudioCtx();
    }
    if (this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {});
    }
    return this.ctx;
  }

  private playTone(freq: number, duration: number, type: OscillatorType, volume: number, delay = 0): void {
    const ctx = this.getContext();
    if (!ctx) return;

    const now = ctx.currentTime + delay;
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();

    osc.type = type;
    osc.frequency.setValueAtTime(freq, now);

    gain.gain.setValueAtTime(0.0001, now);
    gain.gain.exponentialRampToValueAtTime(volume, now + 0.015);
    gain.gain.exponentialRampToValueAtTime(0.0001, now + duration);

    osc.connect(gain);
    gain.connect(ctx.destination);

    osc.start(now);
    osc.stop(now + duration + 0.02);
  }

  public playCurtainOpen(): void {
    this.playTone(261.63, 0.25, 'triangle', 0.08, 0);
    this.playTone(329.63, 0.25, 'triangle', 0.08, 0.07);
    this.playTone(392.0, 0.35, 'triangle', 0.09, 0.14);
  }

  public playBuzzer(player: 1 | 2): void {
    const base = player === 1 ? 440 : 523.25;
    this.playTone(base, 0.14, 'sawtooth', 0.07, 0);
    this.playTone(base * 1.25, 0.16, 'triangle', 0.08, 0.06);
  }

  public playTick(urgent = false): void {
    this.playTone(urgent ? 880 : 620, 0.045, 'sine', urgent ? 0.05 : 0.025, 0);
  }

  public playCorrect(): void {
    this.playTone(523.25, 0.18, 'sine', 0.09, 0);
    this.playTone(659.25, 0.18, 'sine', 0.09, 0.08);
    this.playTone(783.99, 0.28, 'triangle', 0.1, 0.16);
  }

  public playPartial(): void {
    this.playTone(440, 0.18, 'sine', 0.07, 0);
    this.playTone(554.37, 0.22, 'sine', 0.07, 0.09);
  }

  public playWrong(): void {
    this.playTone(220, 0.22, 'sawtooth', 0.05, 0);
    this.playTone(174.61, 0.28, 'triangle', 0.06, 0.1);
  }

  public playVictory(): void {
    const notes = [523.25, 659.25, 783.99, 1046.5];
    notes.forEach((n, idx) => {
      this.playTone(n, idx === notes.length - 1 ? 0.55 : 0.2, 'triangle', 0.09, idx * 0.11);
    });
  }
}

export const soundEngine = new SoundEngine();
