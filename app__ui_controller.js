/**
 * B.N.A. STUDIO: UI MELT SYNC CONTROLLER
 * Listens for bna_melt_visual events -> updates CSS variables
 */
window.addEventListener('bna_melt_visual', (e) => {
  const intensity = e.detail.intensity;
  document.documentElement.style.setProperty('--melt-factor', intensity);
  const body = document.body;
  if (intensity > 0.8) {
    body.classList.add('critical-melt');
    document.querySelectorAll('.status-text').forEach(t => t.classList.add('overclocked'));
  } else {
    body.classList.remove('critical-melt');
    document.querySelectorAll('.status-text').forEach(t => t.classList.remove('overclocked'));
  }
});