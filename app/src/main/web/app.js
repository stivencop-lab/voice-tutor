const totalDone = () => KEYS.reduce((s, k) => s + count(k), 0);
const $ = (id) => document.getElementById(id);
const esc = (s) =>
  String(s).replace(
    /[&<>"']/g,
    (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[c],
  );
const norm = (s) =>
  s
    .trim()
    .toLowerCase()
    .normalize('NFC')
    .replace(/[¿?!¡.,、。;:“”"'’]/g, '')
    .replace(/\s+/g, ' ');
const plain = (s) =>
  norm(s)
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '');

const TABS = { home: 'Aprender', chat: 'Conversar', stats: 'Progreso', settings: 'Ajustes' };
let page = 'home',
  course = store.recent,
  lastMap = 'home',
  quiz = null,
  returnTo = null;
let filterCat = 'all',
  searchTerm = '';
let thread = [],
  context = null,
  draft = '',
  cloud = false,
  credentials = null;
if (device && store.cloud && device.provider()) {
  cloud = true;
  store.voice = device.provider();
}
let miloState = 'idle',
  toastTimer = null;

function toast(msg = '', kind = '') {
  clearTimeout(toastTimer);
  const el = $('toast');
  el.className = 'notice ' + kind;
  el.textContent = msg;
  if (msg) toastTimer = setTimeout(() => toast(), kind === 'bad' ? 6500 : 3400);
}

function setMiloState(next) {
  miloState = next;
  document.querySelectorAll('[data-milo]').forEach((el) => {
    el.className = el.className.replace(/\bstate-\w+/g, '').trim() + ' state-' + next;
  });
}

/* =========================================================
   4. HEADER & NAVIGATION
   ========================================================= */
function renderHeader() {
  const locked = !store.accepted || page === 'terms';
  $('nav').hidden = locked;
  document.querySelector('.brand').disabled = locked;
  if (locked) {
    $('quick').innerHTML = '<span class="pill pill-ochre">Beta 0.1</span>' + themeButton();
    return;
  }
  const active = TABS[page] ? page : 'home';
  $('nav').innerHTML = Object.keys(TABS)
    .map(
      (k) =>
        `<button type="button" data-go="${k}" ${k === active ? 'aria-current="page"' : ''}>${ico(k)}<span>${TABS[k]}</span></button>`,
    )
    .join('');
  const soundLabel = store.auto ? 'Silenciar lectura automática' : 'Activar lectura automática';
  $('quick').innerHTML = `
    <span class="stat-badge badge-streak num" title="Racha diaria">${ico('flame')} ${store.streak}d</span>
    <button type="button" class="stat-badge badge-xp num" data-go="stats" title="Ver progreso">${ico('star')} ${totalDone() * 10} XP</button>
    ${themeButton()}<button type="button" class="btn-outline btn-circle soundQuick" data-cmd="sound" aria-label="${soundLabel}" title="${soundLabel}">${ico(store.auto ? 'audio' : 'mute')}</button>
  `;
}

function go(dest, k, scroll = true) {
  if (!store.accepted && dest !== 'terms') dest = 'welcome';
  if (page === 'quiz' && $('answer')) quiz.answer = $('answer').value;
  if (page === 'chat' && $('draft')) draft = $('draft').value;
  cancelVoice();
  toast();
  if (dest === 'practice' && KEYS.includes(k)) course = k;
  if (dest === 'map' && KEYS.includes(k)) {
    if (['home', 'stats'].includes(page)) lastMap = page;
    course = k;
  }
  if (dest === 'chat' && page === 'quiz') attachLesson();
  if (dest === 'settings' && page !== 'settings' && page !== 'terms') returnTo = page;
  page = dest;
  const views = {
    welcome: welcomeView,
    terms: termsView,
    practice: practiceView,
    home: homeView,
    map: mapView,
    quiz: quizView,
    result: resultView,
    chat: chatView,
    stats: statsView,
    settings: settingsView,
  };
  $('app').innerHTML = views[dest]();
  document.body.dataset.page = page;
  renderHeader();
  if (scroll) window.scrollTo(0, 0);
  if (page === 'chat') {
    const t = $('thread');
    if (t) t.scrollTop = t.scrollHeight;
  }
  if (page === 'settings') initSettings();
  if (page === 'map') {
    requestAnimationFrame(drawRoutes);
    // Position the connector again once the nodes have finished their entrance.
    document.querySelector('.chapter')?.addEventListener('animationend', drawRoutes, { once: true });
  }
}

/* =========================================================
   5. HOME VIEW (CATALOG + FILTERS + MILO TUTOR)
   ========================================================= */
function resumeBanner() {
  const k = store.recent,
    c = CATALOG[k],
    n = count(k),
    max = totalTasks(k);
  const idx = nextLesson(k);
  const lvl = c.levels[Math.floor(idx / 2)] || c.levels[0];
  return `
  <section class="hero">
    <div class="hero-grid">
      <div>
        <div class="overline">${n >= max ? 'Ruta completada' : n || idx ? 'Continúa tu ruta' : 'Primera lección'} · ${lvl.code} ${lvl.name}</div>
        <h2>${c.name} · ${esc(c.units[idx].title)}</h2>
        <p>${n >= max ? 'Repasa cualquier lección cuando quieras.' : `Llevas ${n} de ${max} retos completados en este curso.`}</p>
        <div class="mt-2">
          <button type="button" class="btn-ochre" data-cmd="resume">${n >= max ? 'Repasar curso' : n ? 'Continuar lección' : 'Comenzar ahora'} ${ico('arrow')}</button>
        </div>
      </div>
      <div class="hero-pal">${scenery()}${renderMilo('', 'idle')}</div>
    </div>
  </section>`;
}

function courseCardHtml(k) {
  const c = CATALOG[k],
    n = count(k),
    max = totalTasks(k),
    pct = Math.round((n / max) * 100);

  return `
  <button type="button" class="course-card" data-go="map" data-course="${k}">
    <div class="between">
      ${courseArt(k)}
      <span class="pill num">${c.levels[0].code} – ${c.levels[c.levels.length - 1].code} · ${c.levels.length} niveles</span>
    </div>
    <div>
      <h3>${c.name}</h3>
      <small>${c.desc}</small>
    </div>
    <div class="stack-sm">
      <div class="between small num"><span>${n}/${max} retos</span><b>${pct}%</b></div>
      <div class="track"><span style="width:${pct}%"></span></div>
    </div>
  </button>`;
}

function homeView() {
  const filtered = KEYS.filter((k) => {
    const c = CATALOG[k];
    if (filterCat !== 'all' && c.cat !== filterCat) return false;
    if (searchTerm && !plain(c.name + ' ' + c.desc).includes(plain(searchTerm))) return false;
    return true;
  });
  const cats = [
    ['all', 'Todos (9)'],
    ['lang', 'Idiomas (5)'],
    ['tech', 'Tecnología (2)'],
    ['sci', 'Ciencias y Finanzas (2)'],
  ];
  const dailyPct = Math.min(100, Math.round((store.dailyXP / 50) * 100));
  return `
  <div class="mb-2">
    <div class="overline">Hola, ${esc(store.name)}</div>
    <h1>¿Qué quieres aprender hoy?</h1>
  </div>
  <div class="columns">
    <div>
      ${resumeBanner()}
      <div class="shortcuts">
        <button data-go="practice" class="btn-outline">${ico('train')} Practica con nosotros</button>
        <button class="btn-terra" data-cmd="startTalk">${ico('mic')} Habla con Milo</button>
      </div>
      <div class="catalog-title between"><h2>Aprende por lecciones</h2><span class="pill">${totalAllTasks()} retos</span></div>
      <div class="filter-bar">
        <div class="filter-pills" role="group" aria-label="Filtrar por categoría">
          ${cats.map(([id, lbl]) => `<button type="button" data-cmd="filter" data-cat="${id}" aria-pressed="${filterCat === id}">${lbl}</button>`).join('')}
        </div>
        <div class="search-box">
          ${ico('search')}
          <input type="search" id="courseSearch" placeholder="Buscar curso…" value="${esc(searchTerm)}" aria-label="Buscar curso">
        </div>
      </div>
      <div class="course-grid">
        ${filtered.length ? filtered.map(courseCardHtml).join('') : '<div class="notice">No encontramos cursos con ese filtro.</div>'}
      </div>
    </div>
    <aside class="side stack">
      <div class="card stack center desktop-only">
        <div class="between"><h3>Tutor de voz</h3><span class="pill">${cloud ? 'API · ' + store.voice : 'Modo demo'}</span></div>
        ${renderMilo('', miloState)}
        <div>
          <h3>Hola, soy Milo</h3>
          <p class="small mt-1">${cloud ? 'Pregúntame lo que quieras con tu voz.' : 'Pregúntame sobre cualquier curso o prueba un ejemplo.'}</p>
        </div>
        <button type="button" class="btn-terra wide" data-cmd="startTalk">${ico('mic')} Hablar con Milo</button>
        <div class="suggest-list">
          <button type="button" data-cmd="sample" data-question="¿Cómo me presento en inglés?"><span>¿Cómo me presento en inglés?</span>${ico('right')}</button>
          <button type="button" data-cmd="sample" data-question="¿Para qué sirve SQL?"><span>¿Para qué sirve SQL?</span>${ico('right')}</button>
        </div>
      </div>
      <div class="card stack-sm">
        <div class="between"><b>Meta diaria</b><span class="pill pill-ochre num">${store.dailyXP} / 50 XP</span></div>
        <div class="track track-ochre"><span style="width:${dailyPct}%"></span></div>
        <small>${store.dailyXP >= 50 ? '¡Meta diaria cumplida! Sigue así.' : 'Completa 5 retos hoy para alcanzar tu meta.'}</small>
      </div>
    </aside>
  </div>`;
}

/* =========================================================
   6. SERPENTINE MAP VIEW (S-CURVE)
   ========================================================= */
function mapView() {
  const k = course,
    c = CATALOG[k],
    n = count(k),
    max = totalTasks(k),
    pct = Math.round((n / max) * 100);
  const nextLessonIdx = nextLesson(k);

  const pills = c.levels
    .map(
      (lv, i) =>
        `<button type="button" data-cmd="scrollLvl" data-lvl="${i}" aria-pressed="${i === Math.floor(nextLessonIdx / 2)}">${lv.code}</button>`,
    )
    .join('');

  const chapters = c.levels
    .map((lv, lIdx) => {
      const startIdx = lIdx * 2;
      const lvlUnits = c.units.slice(startIdx, startIdx + 2);
      const lvlDone = lvlUnits.every((_, j) => completed(k, startIdx + j));

      const nodesHtml = lvlUnits
        .map((u, j) => {
          const i = startIdx + j;
          const done = completed(k, i);
          const open = unlocked(k, i);
          const isCurrent = !done && i === nextLessonIdx;
          const posClass = j % 2 === 0 ? 'pos-0' : 'pos-1';
          const statusText = done
            ? 'Completada · Repasar'
            : !open
              ? j === 0
                ? 'Elige este nivel para empezar'
                : 'Completa la anterior'
              : passed(k, i * 2)
                ? '1 de 2 retos · Continuar'
                : '2 retos · Empezar';

          return `
      <div class="map-row ${posClass}">
        <button type="button" class="map-node ${done ? 'node-done' : isCurrent ? 'node-active' : 'node-locked'}" data-cmd="start" data-lesson="${i}" ${open ? '' : 'disabled'}>
          ${isCurrent ? '<span class="node-float-tag">Aquí vas</span>' : ''}
          <span class="node-disc">${done ? ico('ok') : open ? i + 1 : ico('lock')}</span>
          <span>
            <b>${esc(u.title)}</b>
            <small style="display:block">${statusText}</small>
          </span>
        </button>
        ${isCurrent ? renderMilo('milo-xs', 'idle') : ''}
      </div>`;
        })
        .join('');

      return `
    <section class="chapter" id="lvl-${lIdx}">
      <div class="chapter-banner">
        <div>
          <span class="chapter-badge">${lv.code}</span>
          <h3 class="mt-1">${lv.name}</h3>
        </div>
        <button class="btn-outline btn-tiny" data-cmd="chooseLevel" data-lvl="${lIdx}">${lvlDone ? 'Repasar' : 'Empezar'} ${lv.code} ${ico('play')}</button>
      </div>
      <div class="serpentine">
        <svg class="serp-svg" viewBox="0 0 400 170" preserveAspectRatio="none" aria-hidden="true">
          <path d="M 65 40 C 65 95, 195 75, 195 130" fill="none" stroke="#D2C8B8" stroke-width="4" stroke-dasharray="7 7" stroke-linecap="round"/>
        </svg>
        ${nodesHtml}
      </div>
      ${lvlDone ? `<div class="level-trophy">${ico('trophy')} ¡Hito ${lv.code} desbloqueado! Dominaste ${lv.name}.</div>` : ''}
    </section>`;
    })
    .join('');

  return `
  <div class="mb-2">
    <button type="button" class="btn-link" data-go="${lastMap}">${ico('back')} Volver a ${TABS[lastMap] || 'Aprender'}</button>
  </div>
  <div class="columns">
    <div class="card">
      <div class="between mb-2">
        <div class="row">
          ${courseArt(k)}
          <div>
            <h1>${c.name}</h1>
            <small>${c.levels.length} niveles · ${c.units.length} lecciones · ${max} retos</small>
          </div>
        </div>
        <span class="pill pill-ochre num">${n * 10} XP</span>
      </div>
      <div class="between small num mb-2"><span>Progreso del curso (${n}/${max})</span><b>${pct}%</b></div>
      <div class="track mb-2"><span style="width:${pct}%"></span></div>
      <div class="between map-tools"><b>Elige tu nivel</b><button class="btn-link" data-go="practice" data-course="${k}">${ico('train')} Practicar</button></div>
      <div class="level-pills">${pills}</div>
      ${chapters}
    </div>
    <aside class="side stack">
      <div class="card stack">
        <div class="overline">${n >= max ? 'Curso completado' : 'Tu siguiente paso'}</div>
        <h2>${esc(c.units[nextLessonIdx].title)}</h2>
        <p>${c.desc}</p>
        <button type="button" class="btn-primary wide" data-cmd="start" data-lesson="${nextLessonIdx}">
          ${n >= max ? 'Repasar' : n ? 'Continuar' : 'Empezar'} ${ico('arrow')}
        </button>
      </div>
      <div class="card stack-sm">
        <label class="switch">
          <span>Modo exploración libre</span>
          <input type="checkbox" id="freeExploreToggle" ${store.freeExplore ? 'checked' : ''}>
        </label>
        <small>Abre cualquier lección sin cambiar lo que ya has completado. Los niveles son orientativos y no certifican dominio.</small>
      </div>
    </aside>
  </div>`;
}

/* =========================================================
   7. LESSON & QUIZ VIEW
   ========================================================= */
function startLesson(k, i, step) {
  if (!KEYS.includes(k)) return;
  const uList = CATALOG[k].units;
  if (!Number.isInteger(i) || i < 0 || i >= uList.length) return;
  if (!unlocked(k, i)) return;
  course = k;
  if (step === undefined) {
    store.recent = k;
    save();
  }
  const pos = step ?? (passed(k, i * 2) && !passed(k, i * 2 + 1) ? 1 : 0);
  quiz = { k, i, pos, solved: false, usedHint: false, choices: !pos, feedback: '', answer: '' };
  miloState = 'idle';
  go('quiz');
  if (store.auto) readLesson(false, step !== 1);
}

function quizData() {
  const { k, i, pos } = quiz,
    c = CATALOG[k],
    u = c.units[i];
  return { ...u, ...u.tasks[pos], lang: c.lang, courseName: c.name, lvl: c.levels[Math.floor(i / 2)] };
}

function eqHtml() {
  const bars = Array.from({ length: 14 }, (_, i) => `<i style="animation-delay:${i * 55}ms"></i>`).join('');
  return `<div id="eqPanel" class="eq-panel" hidden>
    ${renderMilo('milo-sm')}<span class="small" style="font-weight:700;color:var(--terra-dark)" id="eqStatus">Escuchando…</span>
    <div id="eqBars" class="eq-bars eq-fallback">${bars}</div>
  </div>`;
}

function quizView() {
  const q = quiz,
    d = quizData(),
    c = CATALOG[q.k];
  if (q.practice) return practiceTask();
  const stepPct = q.solved ? (q.pos ? 100 : 50) : q.pos ? 50 : 15;
  return `
  <div class="mb-2">
    <button type="button" class="btn-link" data-go="map" data-course="${q.k}">${ico('back')} Mapa de ${d.courseName}</button>
  </div>
  <div class="columns">
    <section class="card stack">
      <div class="between">
        <span class="overline">${d.lvl.code} · Lección ${q.i + 1} de ${c.units.length}</span>
        <span class="pill num">Reto ${q.pos + 1} de 2</span>
      </div>
      <div class="track"><span style="width:${stepPct}%"></span></div>

      <div class="lesson-box">
        <div class="between">
          <h3>${esc(d.title)}</h3>
          <button type="button" id="readBtn" class="btn-tiny btn-outline" data-cmd="read">${ico('audio')} Escuchar</button>
        </div>
        <div class="small voice-profile">${ico('audio')} ${profile(c, q.i).name}</div><p>${esc(d.info)}</p>
        <div class="vocab-chips" aria-label="Vocabulario clave">
          ${d.vocab.map((v) => `<button type="button" class="vocab-chip" data-cmd="vocab" data-word="${esc(v)}">${ico('audio')} ${esc(v)}</button>`).join('')}
        </div>
      </div>

      <h2 class="exercise-prompt">${esc(d.prompt)}</h2>
      ${eqHtml()}
      <div id="feedback" class="notice ${q.solved ? 'good' : 'warn'}" role="status">${esc(q.feedback)}</div>

      ${
        q.solved
          ? `
        <button type="button" id="nextBtn" class="btn-primary wide" data-cmd="next">${q.pos ? 'Ver resultado' : 'Siguiente reto'} ${ico('arrow')}</button>
      `
          : `
        <form id="answerForm" class="input-row">
          <div class="mic-btn-wrap" id="dictateWrap">
            <span class="mic-sonar"></span><span class="mic-sonar"></span>
            <button type="button" id="dictateBtn" class="btn-soft btn-circle" data-cmd="dictate" aria-label="Dictar respuesta">${ico('mic')}</button>
          </div>
          <input aria-label="Respuesta" type="text" id="answer" autocomplete="off" maxlength="140" placeholder="Tu respuesta…" value="${esc(q.answer)}" lang="${d.lang}">
          <button type="submit" class="btn-primary btn-circle" aria-label="Comprobar">${ico('send')}</button>
        </form>
        <div id="choices" class="options-grid" ${q.choices ? '' : 'hidden'}>
          ${d.options.map((opt, idx) => `<button type="button" class="opt-btn" data-cmd="opt" data-index="${idx}"><i>${'ABC'[idx]}</i><span>${esc(opt)}</span></button>`).join('')}
        </div>
        <div class="between">
          <button type="button" id="hintBtn" class="btn-link" data-cmd="hint">${ico('hint')} ${q.choices ? 'Dame una pista' : 'Mostrar opciones'}</button>
          <button type="button" class="btn-tiny btn-soft" data-cmd="speakExample">${ico('audio')} Oír ejemplo</button>
        </div>
      `
      }
      <button class="btn-soft mobile-only" data-cmd="ask">${ico('chat')} Pregúntale a Milo</button>
      <div id="modelExample" class="notice" hidden></div>
    </section>

    <aside class="side stack">
      <div class="card stack center">
        ${renderMilo('milo-sm', miloState)}
        <div>
          <h3>Milo te acompaña</h3>
          <p class="small mt-1">Toca cualquier chip de vocabulario para oír su pronunciación o usa el micrófono para responder.</p>
        </div>
        <button type="button" class="btn-outline wide" data-cmd="ask">${ico('chat')} Preguntar al tutor</button>
      </div>
    </aside>
  </div>`;
}

function checkAnswer(raw, dictated = false) {
  if (page !== 'quiz' || quiz.solved) return;
  cancelVoice();
  toast();
  const q = quiz,
    d = quizData(),
    val = norm(raw);
  if (!val) {
    toast('Escribe una respuesta o pulsa el micrófono.');
    return;
  }
  q.answer = raw;
  if ($('answer')) $('answer').value = raw;
  const ok =
    d.answers.some((a) => norm(a) === val || plain(a) === plain(val)) ||
    (dictated && q.k === 'en' && val === 'wood' && d.answers[0] === 'would');
  if (!ok) {
    chime('again');
    setMiloState('encouraging');
    giveHint(true);
    return;
  }
  q.solved = true;
  setMiloState('happy');
  const firstTime = !q.practice && recordWin(q);
  chime('right');
  if (q.practice && !q.usedHint) q.practice.score++;
  q.feedback = `¡Excelente! Respuesta: ${d.answers[0]} ${q.practice ? '· Práctica' : firstTime ? '· +10 XP' : '· Repaso'}`;
  go('quiz', null, false);
  setMiloState('happy');
  if ($('nextBtn')) $('nextBtn').scrollIntoView({ block: 'nearest' });
  readLocal([['¡Correcto!'], [d.answers[0], d.lang]]);
}

function giveHint(wrong = false) {
  const d = quizData(),
    q = quiz;
  if (q.solved) return;
  if (!wrong && !q.choices) {
    q.choices = true;
    $('choices').hidden = false;
    $('hintBtn').innerHTML = `${ico('hint')} Dame una pista`;
    return;
  }
  const ans = d.answers[0];
  let clue = ans.length > 1 ? `Empieza por «${ans[0]}». ` : '';
  if (q.usedHint || ans.length < 2) {
    const other = d.options.find((x) => norm(x) !== norm(ans));
    if (other) clue += `Descarta «${other}». `;
  }
  q.usedHint = true;
  const msg = (wrong ? 'Casi. Inténtalo de nuevo: ' : 'Pista: ') + clue;
  q.feedback = msg;
  $('feedback').textContent = msg;
  $('feedback').className = 'notice warn';
  setMiloState('encouraging');
  readLocal([[msg]], !wrong);
}

function resultView() {
  if (quiz.practice) return practiceResult();
  const { k, i } = quiz,
    c = CATALOG[k],
    n = count(k),
    max = totalTasks(k),
    isLast = n === max;
  const levelDone = completed(k, i - (i % 2)) && completed(k, i - (i % 2) + 1);
  const dots = Array.from({ length: 18 }, (_, idx) => {
    const colors = ['#E5A232', '#D95B38', '#144E40', '#2A528A'];
    return `<span class="confetti-dot" style="left:${5 + idx * 5.2}%;background:${colors[idx % 4]};animation-delay:${(idx % 5) * 0.14}s"></span>`;
  }).join('');
  return `
  <section class="card stack center confetti-box" style="max-width:540px;margin:0 auto">
    ${dots}
    <div style="margin:8px auto">${renderMilo('', 'happy')}</div>
    <div class="overline" style="justify-content:center">${c.name}</div>
    <h1>${isLast ? '¡Curso completado!' : levelDone ? '¡Nivel superado!' : '¡Lección completada!'}</h1>
    <p>${esc(c.units[i].title)} · 2 de 2 retos dominados</p>
    <div class="stack-sm mt-1">
      <div class="between small num"><b>${n * 10} XP en ${c.name}</b><span>${n} / ${max} retos</span></div>
      <div class="track"><span style="width:${Math.round((n / max) * 100)}%"></span></div>
    </div>
    <div class="stack-sm mt-2">
      ${
        isLast
          ? `<button type="button" class="btn-primary wide" data-go="stats">Ver mi progreso ${ico('arrow')}</button>`
          : `<button type="button" class="btn-primary wide" data-cmd="start" data-lesson="${nextLesson(k)}">Seguir con ${esc(c.units[nextLesson(k)].title)} ${ico('arrow')}</button>`
      }
      <button type="button" class="btn-soft wide" data-go="map" data-course="${k}">Volver al mapa</button>
    </div>
  </section>`;
}

/* =========================================================
   8. VOICE TUTOR CHAT VIEW
   ========================================================= */
const EXAMPLES = [
  [
    '¿Cómo me presento en inglés?',
    'Puedes decir “Hi, my name is Ana. Nice to meet you!”. Para preguntar el nombre de la otra persona di “What is your name?”. ¿Quieres practicar con tu nombre?',
  ],
  [
    '¿Para qué sirve SQL?',
    'SQL sirve para consultar y analizar datos en tablas. Con SELECT nombre FROM alumnos obtienes los nombres, y con WHERE puedes filtrar resultados.',
  ],
  [
    '¿Qué es el interés compuesto?',
    'Es cuando las ganancias de tu inversión generan nuevas ganancias con el tiempo. Por eso empezar temprano marca una gran diferencia.',
  ],
  [
    '¿Cómo hago un bucle en Python?',
    'Usa for x in range(5): seguido de un bloque indentado. Eso repetirá tu código cinco veces, del 0 al 4.',
  ],
];

function attachLesson() {
  const d = quizData(),
    id = quiz.k + quiz.i + quiz.pos;
  if (context?.id === id) {
    context.ref = quiz;
    return;
  }
  context = {
    id,
    name: `${d.courseName} · ${d.title}`,
    info: d.info,
    example: d.example,
    task: d.prompt,
    solution: d.answers[0],
    lang: d.lang,
    ref: quiz,
  };
  thread = [];
  draft = '';
}

function chatView() {
  const ctxBar = context
    ? `<div class="between"><span class="pill">${esc(context.name)}</span><button type="button" class="btn-tiny btn-soft" data-cmd="returnQuiz">${ico('back')} Volver al reto</button></div>`
    : '';
  const empty = `<div class="center" style="margin:auto;max-width:420px">
    ${renderMilo('', miloState)}
    <h2 class="mt-2">¿Qué quieres practicar?</h2>
    <p class="mt-1">${context ? `Pregúntame sobre «${esc(context.task)}».` : 'Pulsa el micrófono o escribe una duda sobre cualquier curso.'}</p>
  </div>`;
  const msgs = thread
    .map(
      (m, i) => `
    <div class="msg ${m.role === 'user' ? 'me' : ''}">
      <div>${esc(m.text)}</div>
      ${m.role === 'assistant' ? `<button type="button" class="btn-tiny btn-link mt-1" data-cmd="replay" data-index="${i}">${ico('audio')} Escuchar</button>` : ''}
    </div>`,
    )
    .join('');

  const quickQ = context
    ? ['Explícame esta lección', 'Dame un ejemplo', 'Dame una pista', '¿Cuál es la respuesta?']
    : EXAMPLES.map((x) => x[0]);

  return `
  <div class="columns">
    <section class="card coach">
      <div class="between">
        <div class="row"><h2>Tutor de voz</h2><span class="pill">${cloud ? 'API · ' + store.voice : 'Modo demo'}</span></div>
        <button type="button" class="btn-tiny btn-outline" data-cmd="reset">${ico('plus')} Nuevo tema</button>
      </div>
      ${ctxBar}
      <div id="thread" class="thread ${thread.length ? '' : 'empty'}" role="log">${msgs || empty}</div>
      <div class="quickQs mobile-only">${quickQ.map((x) => `<button class="btn-soft btn-tiny" data-cmd="sample" data-question="${esc(x)}">${esc(x)}</button>`).join('')}</div>
      ${eqHtml()}
      <form id="chatForm" class="stack-sm">
        <div class="input-row">
          <input aria-label="Pregunta" type="text" id="draft" maxlength="1600" autocomplete="off" placeholder="Escribe tu pregunta…" value="${esc(draft)}">
          <button type="submit" id="submitText" class="btn-primary btn-circle" aria-label="Enviar">${ico('send')}</button>
        </div>
        <div class="between">
          <button type="button" class="btn-tiny btn-link" data-go="settings">${ico('audio')} ${cloud ? store.voice : 'Voz del dispositivo'}</button>
          <span class="small num" id="activityLabel">Toca el micrófono para hablar</span>
        </div>
        <div class="mic-btn-wrap wide" id="speakWrap">
          <span class="mic-sonar"></span><span class="mic-sonar"></span>
          <button type="button" id="speakBtn" class="btn-terra wide" data-cmd="talk">${ico('mic')} Hablar con Milo</button>
        </div>
        <button id="discard" type="button" data-cmd="discard" class="btn-tiny btn-danger" hidden>Cancelar grabación</button>
      </form>
    </section>
    <aside class="side stack">
      <div class="card stack desktop-only">
        <div class="between">
          <h3>${context ? 'Sobre tu lección' : 'Preguntas sugeridas'}</h3>
          ${thread.length ? renderMilo('milo-xs', miloState) : ''}
        </div>
        <div class="suggest-list">
          ${quickQ.map((q) => `<button type="button" data-cmd="sample" data-question="${esc(q)}"><span>${esc(q)}</span>${ico('right')}</button>`).join('')}
        </div>
      </div>
      <div class="notice">${cloud ? `Conectado a tu IA con voz de ${store.voice}.` : 'En modo demo Milo responde con el contenido de los 9 cursos. Puedes conectar tus APIs en Ajustes.'}</div>
    </aside>
  </div>`;
}

function localReply(text) {
  const input = plain(text);
  if (context) {
    if (/ejemplo/.test(input)) return context.example;
    if (/pista|ayuda/.test(input))
      return `Pista: ${context.info} La respuesta empieza por «${context.solution[0]}».`;
    if (/respuesta|solucion/.test(input))
      return `La respuesta correcta es «${context.solution}». ${context.info}`;
    if (/explica|leccion|reto/.test(input)) return `${context.info} Aplícalo aquí: ${context.task}`;
  }
  for (const [q, a] of EXAMPLES) if (input.includes(plain(q).slice(0, 14))) return a;
  let best = '',
    score = 0;
  for (const k of KEYS) {
    const c = CATALOG[k];
    const matchCourse = input.includes(plain(c.name));
    for (const u of c.units) {
      const words = plain(u.title + ' ' + u.info + ' ' + u.vocab.join(' ')).split(/\s+/);
      const hit =
        input.split(/\s+/).filter((w) => w.length > 3 && words.includes(w)).length + (matchCourse ? 2 : 0);
      if (hit > score) {
        score = hit;
        best = `${u.info} Ejemplo: ${u.example}`;
      }
    }
  }
  return (
    best ||
    context?.info ||
    'Estoy en modo demo. Puedo ayudarte con cualquiera de los 9 cursos (Inglés, Francés, Portugués, Alemán, Japonés, SQL, Python, Matemáticas o Finanzas). ¿Sobre cuál quieres preguntar?'
  );
}

async function askTutor(text) {
  text = text.trim().slice(0, 1600);
  if (!text) {
    toast('Escribe una pregunta o pulsa Hablar.');
    return;
  }
  cancelVoice();
  toast();
  if (page !== 'chat') go('chat');
  const history = [];
  for (let i = 1; i < thread.length; i++) {
    if (thread[i].role === 'assistant' && thread[i - 1].role === 'user') {
      history.push(
        { role: 'user', content: thread[i - 1].text },
        { role: 'assistant', content: thread[i].text },
      );
    }
  }
  thread.push({ role: 'user', text });
  draft = '';
  if ($('draft')) $('draft').value = '';
  go('chat', null, false);
  const id = voiceRun;
  try {
    setVoiceState('waiting', 'Milo está pensando…');
    let answer;
    if (cloud && device) {
      device.ask(JSON.stringify(history.slice(-12).map((m) => m.content)), tutorPrompt(text), id);
      return;
    } else if (cloud) {
      const sys =
        'Eres Milo, un tutor paciente y claro. Responde en español natural en menos de 95 palabras, sin Markdown.';
      const res = await apiFetch(
        credentials.base + '/chat/completions',
        { Authorization: 'Bearer ' + credentials.key },
        {
          model: credentials.model,
          messages: [
            { role: 'system', content: sys },
            ...history.slice(-12),
            { role: 'user', content: tutorPrompt(text) },
          ],
        },
        'IA',
      );
      answer = res.choices?.[0]?.message?.content;
      if (typeof answer !== 'string' || !answer.trim()) throw Error('La IA no devolvió respuesta.');
    } else {
      await new Promise((r) => setTimeout(r, 320));
      answer = localReply(text);
    }
    if (id !== voiceRun) return;
    thread.push({ role: 'assistant', text: answer.trim() });
    go('chat', null, false);
    if (store.auto) sayReply(answer);
    else setVoiceState('idle');
  } catch (err) {
    if (id !== voiceRun) return;
    setVoiceState('idle');
    toast(err.message || 'No se pudo obtener respuesta.', 'bad');
  }
}

/* =========================================================
   9. PROGRESS & SETTINGS VIEWS
   ========================================================= */
function statsView() {
  const done = totalDone(),
    max = totalAllTasks(),
    pct = Math.round((done / max) * 100);
  const completedCourses = KEYS.filter((k) => count(k) >= totalTasks(k)).length;
  return `
  <div class="mb-2"><h1>Tu progreso</h1><p class="mt-1">Tienes ${KEYS.length} rutas y ${max} retos para explorar.</p></div>
  <div class="columns">
    <div class="stack">
      <div class="card stack">
        <div class="row" style="gap:20px">
          <div class="ring" style="--angle:${pct * 3.6}deg"><b class="num">${pct}%</b></div>
          <div>
            <h2 class="num">${done} de ${max} retos</h2>
            <p class="mt-1">${done === max ? '¡Completaste todo el catálogo!' : 'Cada reto nuevo suma 10 XP a tu meta diaria.'}</p>
          </div>
        </div>
        <div class="stats-grid">
          <div class="stat-box"><b class="num">${done * 10}</b><small>XP totales</small></div>
          <div class="stat-box"><b class="num">${store.streak}</b><small>Días de racha</small></div>
          <div class="stat-box"><b class="num">${completedCourses}/${KEYS.length}</b><small>Cursos</small></div>
        </div>
      </div>
      <div class="course-grid">${KEYS.map(courseCardHtml).join('')}</div>
    </div>
    <aside class="side stack">
      ${resumeBanner()}
      <div class="notice">${canSave ? 'Tu progreso se guarda automáticamente en este dispositivo.' : 'El almacenamiento local está desactivado en este dispositivo.'}</div>
    </aside>
  </div>`;
}

function settingsView() {
  const c = credentials || {};
  const field = (id, label, ph, val = '', secret = false) => `
    <label class="stack-sm"><span style="font-size:14px;font-weight:700">${label}</span>
    <input type="${secret ? 'password' : 'text'}" id="${id}" placeholder="${esc(ph)}" ${secret ? '' : `value="${esc(val)}"`} autocomplete="off"></label>`;
  return `
  <div class="mb-2">
    ${returnTo && returnTo !== 'home' ? `<button type="button" class="btn-link" data-cmd="leaveSettings">${ico('back')} Volver</button>` : ''}
    <h1>Ajustes</h1>
    <p class="mt-1">Personaliza la voz de Milo, la velocidad de lectura y tus conexiones opcionales.</p>
  </div>
  ${profileSettings()}
  <form id="configForm" class="columns" autocomplete="off">
    <section class="card stack">
      <h2>Conexión del Tutor</h2>
      <div class="segmented">
        <button type="button" data-cmd="setDemo" aria-pressed="${!cloud}">Modo demo</button>
        <button type="button" data-cmd="setApi" aria-pressed="${cloud}">Mis API</button>
      </div>
      <div id="demoInfo" class="notice" ${cloud ? 'hidden' : ''}>Usa los 9 cursos y el tutor local sin necesidad de claves API.</div>
      ${device ? nativeSettings() : ''}
      <div id="apiFields" class="stack" ${cloud ? '' : 'hidden'}>
        <fieldset class="stack-sm">
          <legend style="font-weight:700;font-size:14px;margin-bottom:6px">Proveedor de voz (TTS)</legend>
          <label class="selector"><input type="radio" name="voice" value="Gemini" ${store.voice === 'Gemini' ? 'checked' : ''}><span><b>Gemini</b><small style="display:block">Aoede · Gemini Flash TTS</small></span></label>
          <label class="selector"><input type="radio" name="voice" value="Deepgram" ${store.voice === 'Deepgram' ? 'checked' : ''}><span><b>Deepgram</b><small style="display:block">Celeste · Aura-2 Español</small></span></label>
        </fieldset>
        ${field('dg', 'Clave Deepgram (STT y voz)', c.dg ? '•••••••• Guardada en RAM' : 'Tu clave de Deepgram', '', true)}
        <div id="gemWrap">${field('gem', 'Clave Gemini (para voz Aoede)', c.gem ? '•••••••• Guardada en RAM' : 'Tu clave de Gemini', '', true)}</div>
        ${field('base', 'URL base HTTPS (compatible OpenAI)', 'https://api.openai.com/v1', c.base || 'https://api.openai.com/v1')}
        ${field('model', 'Modelo de chat', 'ej. gpt-4o-mini', c.model || '')}
        ${field('key', 'Clave de la IA', c.key ? '•••••••• Guardada en RAM' : 'Tu clave de IA', '', true)}
        <div class="notice warn">Las claves solo viven en la memoria RAM de esta pestaña y se borran al recargar.</div>
      </div>
      <div id="configErr" class="notice bad" role="alert"></div>
      <div class="actions">
        <button type="submit" class="btn-primary grow">Guardar ajustes</button>
        ${credentials ? '<button type="button" class="btn-danger" data-cmd="clearKeys">Borrar claves</button>' : ''}
      </div>
    </section>
    <aside class="side stack">
      <div class="card stack">
        <h2>Lectura en voz alta</h2><small>Milo adapta el ritmo y los ejemplos según el nivel. Puedes ajustar la velocidad base.</small>
        <label class="switch"><span>Lectura automática</span><input type="checkbox" id="autoRead" ${store.auto ? 'checked' : ''}></label>
        <label class="stack-sm"><span style="font-size:14px;font-weight:700">Velocidad</span>
          <select id="rateSel">
            <option value="0.8" ${store.rate === 0.8 ? 'selected' : ''}>Pausada · 0.8×</option>
            <option value="1" ${store.rate === 1 ? 'selected' : ''}>Normal · 1.0×</option>
            <option value="1.2" ${store.rate === 1.2 ? 'selected' : ''}>Rápida · 1.2×</option>
          </select>
        </label>
        <button type="button" id="testVoice" class="btn-soft wide" data-cmd="testVoice">${ico('audio')} Probar voz</button>
      </div>
      <div class="card stack-sm">
        <div class="row">${ico('shield')}<h3>Privacidad</h3></div>
        <p class="small">Los servicios de dictado pueden procesar audio en línea. Las claves solo se envían al proveedor correspondiente. Revisa sus políticas y cuotas antes de conectarte.</p>
      </div>
    </aside>
  </form>`;
}

function initSettings() {
  const toggleGem = () => {
    const v = $('configForm').elements.voice?.value;
    if ($('gemWrap')) $('gemWrap').hidden = v !== 'Gemini';
  };
  toggleGem();
  $('configForm').onchange = (e) => {
    if (e.target.name === 'voice') toggleGem();
  };
}

function saveSettings() {
  const apiMode = !$('apiFields').hidden;
  const v = $('configForm').elements.voice?.value || 'Gemini';
  const fail = (msg) => {
    $('configErr').textContent = msg;
    toast(msg, 'bad');
  };
  let next = null;
  if (apiMode && !device) {
    let url;
    try {
      url = new URL($('base').value.trim());
    } catch {
      return fail('Introduce una URL HTTPS válida.');
    }
    if (
      url.protocol !== 'https:' ||
      url.username ||
      url.password ||
      url.search ||
      url.hash ||
      /\/chat\/completions\/*$/i.test(url.pathname)
    )
      return fail('La URL base debe usar HTTPS.');
    const get = (id) => $(id).value.trim() || credentials?.[id] || '';
    next = {
      base: url.href.replace(/\/+$/, ''),
      model: $('model').value.trim(),
      dg: get('dg'),
      gem: v === 'Gemini' ? get('gem') : '',
      key: get('key'),
    };
    if (credentials && credentials.base !== next.base && credentials.key === next.key)
      return fail('Usa una clave distinta para el nuevo servidor.');
    if (!next.dg || !next.model || !next.key || (v === 'Gemini' && !next.gem))
      return fail('Completa todas las claves y el modelo.');
  }
  if (device && apiMode && !device.provider()) return fail('Configura primero tus claves en Android.');
  if (
    cloud !== apiMode ||
    next?.base !== credentials?.base ||
    next?.key !== credentials?.key ||
    next?.model !== credentials?.model
  ) {
    thread = [];
    draft = '';
  }
  credentials = next;
  cloud = apiMode;
  store.cloud = Boolean(device && apiMode);
  store.voice = device?.provider() || v;
  store.rate = Number($('rateSel').value);
  store.auto = $('autoRead').checked;
  save();
  const dest = returnTo || 'home';
  returnTo = null;
  go(dest);
  toast('Ajustes guardados.');
}

function profile(c, i) {
  const level = c.levels[Math.floor(i / 2)];
  const stages = {
    A1: [0.77, 'Pausada', 'Usa frases cortas, traduce cada expresión y da un ejemplo sencillo.'],
    'A1+': [0.82, 'Paso a paso', 'Combina expresiones cotidianas con una aclaración breve en español.'],
    A2: [0.9, 'Guiada', 'Propón un diálogo corto en el idioma de estudio y explica las palabras nuevas.'],
    B1: [
      0.96,
      'Conversacional',
      'Usa situaciones reales y pregunta por una experiencia en el idioma de estudio.',
    ],
    'B1+': [1, 'Natural', 'Incluye expresiones de trabajo y una pregunta abierta en el idioma de estudio.'],
    B2: [
      1.06,
      'Fluida',
      'Incluye expresiones idiomáticas y pide una opinión razonada en el idioma de estudio.',
    ],
    N1: [0.8, 'Pausada', 'Define los términos antes de dar un ejemplo.'],
    N2: [0.92, 'Guiada', 'Resuelve un ejemplo en dos pasos.'],
    N3: [1, 'Natural', 'Da un caso práctico y pregunta cómo resolverlo.'],
  };
  const [pace, name, instruction] = stages[level.code];
  return { pace, name: level.code + ' · ' + name, instruction: c.name + ' ' + level.code + '. ' + instruction };
}
function currentProfile() {
  if (page === 'quiz' && quiz) return profile(CATALOG[quiz.k], quiz.i);
  if (page === 'chat' && context) return profile(CATALOG[context.ref.k], context.ref.i);
  const k = store.recent;
  return profile(CATALOG[k], nextLesson(k));
}
function tutorPrompt(text) {
  if (!context)
    return (
      'Ajusta la dificultad al nivel de práctica de la persona (' +
      currentProfile().name +
      ').\nConsulta: ' +
      text
    );
  return (
    'Lección de ' +
    currentProfile().instruction +
    ' ' +
    context.info +
    ' Reto: ' +
    context.task +
    '\nConsulta: ' +
    text
  );
}
function nativeSettings() {
  return `<div class="notice" id="nativePanel" ${cloud ? '' : 'hidden'}>
 <p>Las claves se cifran en Android. Solo los proveedores elegidos reciben las solicitudes.</p>
 <button class="btn-outline mt-1 wide" type="button" data-cmd="providers">${ico('shield')} ${device.provider() ? 'Configurar · ' + device.provider() : 'Configurar mis claves'}</button>
 </div>`;
}
function profileSettings() {
  return `<section class="card stack mb-2">
  <div class="between"><h2>Tu perfil</h2><span class="pill">Beta 0.1</span></div>
  <form id="rename" class="input-row">
   <input type="text" id="nickname" aria-label="Tu nombre o apodo" maxlength="32" required value="${esc(store.name)}">
   <button class="btn-soft" type="submit">Actualizar</button>
  </form>
  <label class="switch">Modo AMOLED<input type="checkbox" id="darkToggle" ${store.amoled ? 'checked' : ''}></label>
  <label class="switch">Sonidos de práctica<input type="checkbox" id="fxToggle" ${store.sfx ? 'checked' : ''}></label>
  <div class="actions">
    <button class="btn-link" data-cmd="terms">${ico('shield')} Términos y privacidad</button>
    <button class="btn-danger btn-tiny" data-cmd="erase">Eliminar mis datos</button>
  </div>
  <div id="eraseBox" hidden class="notice warn">Esto borrará tu nombre, progreso, aceptación, claves y conversación de este dispositivo.
   <div class="actions mt-1"><button class="btn-danger" data-cmd="confirmErase">Sí, eliminar</button><button class="btn-outline" data-cmd="keep">Cancelar</button></div>
  </div>
  </section>`;
}

function levelOptions(k) {
  return CATALOG[k].levels
    .map(
      (l, i) =>
        `<option value="${i}" ${Math.floor(nextLesson(k) / 2) === i ? 'selected' : ''}>${l.code} · ${l.name}</option>`,
    )
    .join('');
}
function practiceView() {
  return `<section class="card stack focus-card"><div class="between">
 <button data-go="home" class="btn-link">${ico('back')} Aprender</button><span class="pill">${ico('train')} 4 retos</span></div>
 <div class="center">${renderMilo('', 'idle')}<h1>Practica con nosotros</h1></div>
 <p>Elige un curso y responde a Milo por voz o texto. Puedes repetir sin cambiar tu avance en las lecciones.</p>
 <label class="stack-sm"><b>Curso</b><select id="practiceCourse">${KEYS.map((k) => `<option value="${k}" ${course === k ? 'selected' : ''}>${CATALOG[k].name}</option>`).join('')}</select></label>
 <label class="stack-sm"><b>Nivel</b><select id="practiceLevel">${levelOptions(course)}</select></label>
 <button class="btn-terra" data-cmd="practiceStart">${ico('play')} Comenzar práctica</button></section>`;
}
function beginPractice() {
  const k = $('practiceCourse').value,
    level = Number($('practiceLevel').value);
  const order = [0, 1, 2, 3].map((x) => level * 4 + x);
  for (let i = 3; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [order[i], order[j]] = [order[j], order[i]];
  }
  course = k;
  chime('practice');
  practiceNext({ order, index: 0, score: 0 });
}
function practiceNext(session) {
  const n = session.order[session.index];
  quiz = {
    k: course,
    i: Math.floor(n / 2),
    pos: n % 2,
    solved: false,
    answer: '',
    choices: true,
    feedback: '',
    practice: session,
  };
  go('quiz');
  readLesson(false, false);
}
function practiceTask() {
  const d = quizData(),
    p = quiz.practice;
  const done = p.index === 3;
  return `<section class="card stack focus-card">
 <div class="between"><button class="btn-link" data-go="practice">${ico('back')} Práctica</button>
 <span class="pill">${d.courseName} · ${d.lvl.code}</span></div>
 <div class="between"><span class="overline">Reto ${p.index + 1} de 4</span><button class="btn-soft btn-tiny" id="readBtn" data-cmd="read">${ico('audio')} Escuchar</button></div>
 <div class="track"><span style="width:${(p.index + Number(quiz.solved)) * 25}%"></span></div>
 <h2>${esc(d.prompt)}</h2>
 ${eqHtml()}
 <div id="feedback" class="notice ${quiz.solved ? 'good' : 'warn'}" role="status">${esc(quiz.feedback)}</div>
 ${
   quiz.solved
     ? `<p>${esc(d.info)}</p><button class="btn-primary" id="nextBtn" data-cmd="next">${done ? 'Ver resultado' : 'Siguiente reto'} ${ico('arrow')}</button>`
     : `
 <form id="answerForm" class="input-row">
 <button type="button" id="dictateBtn" class="btn-soft btn-circle" data-cmd="dictate" aria-label="Dictar respuesta">${ico('mic')}</button>
 <input type="text" maxlength="140" id="answer" aria-label="Respuesta" placeholder="Tu respuesta" value="${esc(quiz.answer)}">
 <button class="btn-primary btn-circle" type="submit" aria-label="Enviar">${ico('send')}</button></form>
 <div class="options-grid">${d.options.map((o, i) => `<button class="opt-btn" data-cmd="opt" data-index="${i}"><i>${'ABC'[i]}</i>${esc(o)}</button>`).join('')}</div>
 <div class="between"><button class="btn-link" data-cmd="hint">${ico('hint')} Pista</button><button class="btn-link" data-cmd="ask">${ico('chat')} Pregunta a Milo</button></div>`
 }
 </section>`;
}
function practiceResult() {
  const score = quiz.practice.score;
  return `<section class="card focus-card center stack">
 ${renderMilo('', 'happy')}<h1>¡Práctica completada!</h1>
 <h2>${score} de 4 al primer intento</h2><p>Respuestas sin pistas ni reintentos. Las prácticas no suman XP.</p>
 <button class="btn-primary" data-go="practice">Practicar otra vez</button>
 <button class="btn-soft" data-go="map" data-course="${course}">Mapa de ${CATALOG[course].name}</button></section>`;
}
