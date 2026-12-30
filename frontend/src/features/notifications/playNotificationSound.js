export function playNotificationSound() {
  try {
    const AudioContextClass = window.AudioContext || window.webkitAudioContext;

    if (!AudioContextClass) {
      return;
    }

    const context = new AudioContextClass();

    const oscillator = context.createOscillator();

    const gain = context.createGain();

    oscillator.connect(gain);

    gain.connect(context.destination);

    const now = context.currentTime;

    oscillator.type = "sine";

    oscillator.frequency.setValueAtTime(880, now);

    oscillator.frequency.setValueAtTime(1175, now + 0.13);

    gain.gain.setValueAtTime(0.0001, now);

    gain.gain.exponentialRampToValueAtTime(0.18, now + 0.02);

    gain.gain.exponentialRampToValueAtTime(0.0001, now + 0.35);

    oscillator.start(now);

    oscillator.stop(now + 0.36);

    oscillator.onended = () => {
      void context.close();
    };
  } catch (error) {
    console.debug("NOTIFICATION SOUND BLOCKED:", error);
  }
}
