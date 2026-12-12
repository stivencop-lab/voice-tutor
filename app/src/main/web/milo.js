const ICONS = {
  home: 'M3 6l9-4 9 4v13l-9 4-9-4zM12 2v21',
  chat: 'M4 5h16a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H9l-5 3v-3H4a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z',
  stats: 'M4 20v-7m6 7V9m6 11V4m5 16H3',
  settings:
    'M4 6h8m4 0h4M4 12h4m4 0h8M4 18h10m4 0h2M12 6a2 2 0 1 0 4 0 2 2 0 1 0-4 0M8 12a2 2 0 1 0 4 0 2 2 0 1 0-4 0M14 18a2 2 0 1 0 4 0 2 2 0 1 0-4 0',
  mic: 'M9 5a3 3 0 0 1 6 0v6a3 3 0 0 1-6 0zM5 11a7 7 0 0 0 14 0M12 18v3M9 21h6',
  audio: 'M3 9h4l5-5v16l-5-5H3zM16 8.5a4.5 4.5 0 0 1 0 7M19 5.5a8.5 8.5 0 0 1 0 13',
  mute: 'M3 9h4l5-5v16l-5-5H3zM16 9l6 6m0-6l-6 6',
  send: 'M3 11l18-8-8 18-2-8zM11 13L21 3',
  stop: 'M6 6h12v12H6z',
  ok: 'M5 12l5 5L20 7',
  lock: 'M5 11h14v10H5zM8 11V7a4 4 0 0 1 8 0v4',
  back: 'M15 6l-6 6 6 6',
  right: 'M9 6l6 6-6 6',
  arrow: 'M4 12h16m-6-6l6 6-6 6',
  star: 'M12 2l3 6.5 7 1-5 5 1.2 7L12 18l-6.2 3.5L7 14.5l-5-5 7-1z',
  flame: 'M12 2c2 4 6 6 6 11a6 6 0 1 1-12 0c0-3 2-5 3-7 0 2 1 3 2 3-1-3 0-5 1-7z',
  hint: 'M9 21h6M10 17h4c1-3.5 5-4 5-8.5a7 7 0 1 0-14 0c0 4.5 4 5 5 8.5z',
  search: 'M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16zm10 2l-4.3-4.3',
  plus: 'M12 5v14M5 12h14',
  trophy: 'M8 21h8M12 17v4M7 4h10v6a5 5 0 0 1-10 0V4zM7 6H4v2a3 3 0 0 0 3 3M17 6h3v2a3 3 0 0 1-3 3',
  shield: 'M12 2l8 3v6c0 5-3.5 9-8 11-4.5-2-8-6-8-11V5zM9 12l2 2 4-4',
};
const ico = (k) => `<svg class="ico" aria-hidden="true" viewBox="0 0 24 24"><path d="${ICONS[k]}"/></svg>`;

function renderMilo(size = '', state = 'idle') {
  return `
  <div class="milo-wrap ${size} state-${state}" data-milo="1" aria-hidden="true">
    <svg class="milo-svg" viewBox="0 0 120 120">
      <!-- Ground Shadow -->
      <ellipse cx="60" cy="110" rx="28" ry="5" fill="#1B2320" opacity="0.1"/>
      <!-- Sparkles (Happy) -->
      <g class="milo-sparkles" fill="#E5A232">
        <path d="M18 24l2.5 5 5 2.5-5 2.5-2.5 5-2.5-5-5-2.5 5-2.5z"/>
        <path d="M102 20l2 4 4 2-4 2-2 4-2-4-4-2 4-2z"/>
        <circle cx="96" cy="46" r="3" fill="#D95B38"/>
      </g>
      <!-- Thought Bubbles (Thinking) -->
      <g class="milo-thoughts" fill="#FFFFFF" stroke="#144E40" stroke-width="2">
        <circle cx="92" cy="30" r="3.5"/>
        <circle cx="101" cy="21" r="5"/>
        <circle cx="111" cy="12" r="6.5"/>
      </g>
      <!-- Sound Waves (Speaking) -->
      <g class="milo-waves" fill="none" stroke="#D95B38" stroke-width="2.5" stroke-linecap="round">
        <path d="M14 54c-4 4-4 12 0 16"/>
        <path d="M8 49c-6 7-6 19 0 26"/>
        <path d="M106 54c4 4 4 12 0 16"/>
        <path d="M112 49c6 7 6 19 0 26"/>
      </g>
      <!-- Animated Body -->
      <g class="milo-body">
        <!-- Studio Headphones Band -->
        <path d="M25 60C25 32 95 32 95 60" fill="none" stroke="#1B2320" stroke-width="5.5" stroke-linecap="round"/>
        <!-- Ear Tufts -->
        <path d="M35 39l-5-13 15 8zM85 39l5-13-15 8z" fill="#144E40"/>
        <!-- Main Owl Torso -->
        <rect x="28" y="34" width="64" height="66" rx="31" fill="#144E40"/>
        <!-- Warm Belly -->
        <path d="M40 72c0-11 40-11 40 0v18c0 9-40 9-40 0z" fill="#FAF7F2"/>
        <path d="M51 77c2 2 5 2 7 0m4 0c2 2 5 2 7 0M56 85c2 2 6 2 8 0" stroke="#D2C8B8" stroke-width="2" stroke-linecap="round" fill="none"/>
        <!-- Wings -->
        <path d="M28 64c-7 6-7 20 2 24" fill="#0D382D"/>
        <path d="M92 64c7 6 7 20-2 24" fill="#0D382D"/>
        <!-- Headphones Cups -->
        <rect x="20" y="51" width="11" height="22" rx="5.5" fill="#D95B38"/>
        <rect x="89" y="51" width="11" height="22" rx="5.5" fill="#D95B38"/>
        <rect class="milo-hp-glow" x="18" y="49" width="15" height="26" rx="7.5" fill="none" stroke="#D95B38" stroke-width="3"/>
        <rect class="milo-hp-glow" x="87" y="49" width="15" height="26" rx="7.5" fill="none" stroke="#D95B38" stroke-width="3"/>
        <!-- Face Discs & Round Glasses -->
        <circle cx="47" cy="56" r="12.5" fill="#FAF7F2" stroke="#E5A232" stroke-width="2.6"/>
        <circle cx="73" cy="56" r="12.5" fill="#FAF7F2" stroke="#E5A232" stroke-width="2.6"/>
        <line x1="59.5" y1="56" x2="60.5" y2="56" stroke="#E5A232" stroke-width="3"/>
        <!-- Pupils -->
        <g class="milo-pupils">
          <circle cx="48" cy="56" r="5" fill="#1B2320"/>
          <circle cx="49.8" cy="54" r="1.8" fill="#FFFFFF"/>
          <circle cx="72" cy="56" r="5" fill="#1B2320"/>
          <circle cx="73.8" cy="54" r="1.8" fill="#FFFFFF"/>
        </g>
        <!-- Blinking Eyelids -->
        <g class="milo-eyelids" fill="#144E40">
          <rect x="35" y="44" width="24" height="24" rx="12"/>
          <rect x="61" y="44" width="24" height="24" rx="12"/>
        </g>
        <!-- Beak (Closed & Speaking) -->
        <path d="M56 64h8l-4 7z" fill="#E5A232"/>
        <ellipse class="milo-beak-open" cx="60" cy="69" rx="4.2" ry="4.5" fill="#B04325"/>
        <!-- Feet -->
        <path d="M46 100v4m4-4v4m20-4v4m4-4v4" stroke="#E5A232" stroke-width="3" stroke-linecap="round"/>
      </g>
    </svg>
  </div>`;
}

Object.assign(ICONS, {
  home: 'M3 5q5-2 9 1 4-3 9-1v14q-5-2-9 1-4-3-9-1zM12 6v14',
  chat: 'M4 4h16q2 0 2 2v10q0 2-2 2H9l-5 3v-3q-2 0-2-2V6q0-2 2-2ZM8 10v2m4-5v8m4-5v2',
  moon: 'M20 15A9 9 0 0 1 9 4a9 9 0 1 0 11 11Z',
  sun: 'M12 7a5 5 0 1 1 0 10 5 5 0 1 1 0-10M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1 1m12 12 1 1M5 19l1-1M18 6l1-1',
  train: 'M3 6h3q3 0 6 6t6 6h3m-3-3 3 3-3 3M3 18h3q2 0 4-3m4-6q2-3 4-3h3m-3-3 3 3-3 3',
  play: 'M7 4l13 8-13 8Z',
  profile: 'M12 3a4 4 0 1 1 0 8 4 4 0 0 1 0-8M4 21v-2q0-5 8-5t8 5v2',
  map: 'M3 6l6-3 6 3 6-3v15l-6 3-6-3-6 3zM9 3v15m6-12v15',
  sql: 'M3 6a9 3 0 1 0 18 0 9 3 0 1 0-18 0M3 6v12a9 3 0 0 0 18 0V6M3 12a9 3 0 0 0 18 0',
  py: 'M7 7l-5 5 5 5M17 7l5 5-5 5M14 4l-4 16',
  math: 'M3 6h7M6.5 3v6m7-3h7M4 14l6 6m-6 0 6-6m4 1h7m-7 4h7',
  fin: 'M20 8H5a2 2 0 0 1 0-4h13v4M3 6v12q0 2 2 2h15V8M21 12h-5v4h5z',
});
function courseArt(k) {
  const flags = {
    en: '<rect width="36" height="24" fill="#224780"/><path d="M0 0l36 24M0 24L36 0" stroke="white" stroke-width="6"/><path d="M0 0l36 24M0 24L36 0" stroke="#cd4743" stroke-width="2"/><path d="M18 0v24M0 12h36" stroke="white" stroke-width="9"/><path d="M18 0v24M0 12h36" stroke="#cd3d43" stroke-width="5"/>',
    de: '<path fill="#202326" d="M0 0h36v8H0z"/><path fill="#d63f30" d="M0 8h36v8H0z"/><path fill="#ffcc41" d="M0 16h36v8H0z"/>',
    ja: '<circle fill="#ce3350" cx="18" cy="12" r="7"/>',
    fr: '<path fill="#294c97" d="M0 0h12v24H0z"/><path fill="#ed524c" d="M24 0h12v24H24z"/>',
    pt: '<rect width="36" height="24" fill="#22834d"/><path fill="#ffda59" d="M3 12 18 2l15 10-15 10z"/><circle fill="#21428c" cx="18" cy="12" r="6"/><path d="M12 11q6-2 12 3" fill="none" stroke="white" stroke-width="1.5"/>',
  };
  const c = CATALOG[k];
  const img = flags[k] ? `<svg class="flag" viewBox="0 0 36 24">${flags[k]}</svg>` : ico(k);
  return `<span aria-hidden="true" class="course-icon cat-${c.cat}">${img}</span>`;
}

const soundNotes = {
  open: [440, 660],
  right: [525, 660, 790],
  again: [330, 278],
  success: [523, 659, 784, 1047],
  listen: [520],
  send: [670],
  select: [420],
  practice: [392, 523, 659],
};
let synthFx;
function chime(name) {
  if (!store.sfx) return;
  try {
    synthFx ||= new (window.AudioContext || window.webkitAudioContext)();
    if (synthFx.state === 'suspended') synthFx.resume().catch(() => {});
    const ctx = synthFx;
    soundNotes[name].forEach((hz, i) => {
      const o = ctx.createOscillator(),
        g = ctx.createGain(),
        t = ctx.currentTime + i * 0.085;
      o.frequency.value = hz;
      g.gain.setValueAtTime(0, t);
      g.gain.linearRampToValueAtTime(0.06, t + 0.008);
      g.gain.exponentialRampToValueAtTime(0.0001, t + (name === 'listen' ? 0.07 : 0.22));
      o.connect(g);
      g.connect(ctx.destination);
      o.start(t);
      o.stop(t + 0.24);
    });
  } catch {
    /* La actividad continúa aunque el dispositivo no tenga audio. */
  }
}

// An Andean valley, drawn locally so first launch also works offline.
function scenery() {
  return `<svg class="valley" viewBox="0 0 510 220" preserveAspectRatio="xMidYMax slice" role="img" aria-label="Valle de montañas con palmas y un río">
 <rect width="510" height="220" fill="#ffdf9c"/>
 <path fill="#ffc577" d="M0 0h510v42q-232 29-510 5z"/>
 <circle cx="346" cy="64" r="41" fill="#fff4c9"/>
 <path fill="#fff4cf" d="M50 54q18-10 34-6 17-23 40 0 21-4 32 6zM350 55q19-6 32-3 22-16 36 0 22-1 31 3z"/>
 <path stroke="#774729" stroke-width="2" fill="none" stroke-linecap="round" d="M173 39q7-2 11 5 2-8 10-9m-4-15q5-1 9 4 3-5 7-5m171 8q6 0 10 4 2-6 8-7"/>
 <path fill="#d59758" d="M0 58l42-8 51 28 26-6 75 30 111-30 11 5 20-2 39 17 56-36 26 17 53-26v173H0z"/>
 <path fill="#769777" d="M0 82l32-14 68 45 39-19 150 42 85-43 21 7 115-48v168H0z"/>
 <path fill="#377b64" d="M0 60q73 12 162 78 159 26 348-50v132H0z"/>
 <path fill="#aace98" d="M0 160q145-27 398-19l112 79H0z"/>
 <path fill="#fff2bf" d="M176 147q215 8 103 23-65 4-46 20l-62 30h202q-168-34-63-52t-134-21"/>
 <path fill="#fcbd63" d="M337 129h41v22h-41z"/><path fill="#b54826" d="M331 130l12-13h31l10 13z"/><path fill="#085345" d="M349 136h9v15h-9zm15 0h8v8h-8z"/>
 <path fill="#1c5846" d="M0 112q134 19 235 108H0zm510 9Q426 150 317 220h193z"/>
 <g fill="#103f36">${[
   [-15, 4, 1.7],
   [90, 31, 1.15],
   [132, 65, 0.87],
   [458, 22, 1.24],
   [422, 62, 0.78],
   [507, 5, 1.7],
 ]
   .map(
     ([x, y, z]) =>
       `<path transform="translate(${x} ${y})scale(${z})" d="M-4 150Q10 21 0 13q-7 1-20 19 1-12 12-20-8 1-22 11 8-15 22-15-5-4-15-3 14-6 22 1 6-9 21-6-10 1-14 8 18-2 24 12-13-9-22-7 8 7 8 18L2 14q14 35 2 145z"/>`,
   )
   .join('')}</g>
 <path fill="#103f36" d="M0 163q100-20 202 57H0zm510-9q-75 10-133 66h133z"/>
 </svg>`;
}
