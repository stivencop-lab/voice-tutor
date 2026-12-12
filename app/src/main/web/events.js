/* =========================================================
   11. EVENT DELEGATION & KEYBOARD SHORTCUTS
   ========================================================= */
document.addEventListener('click', (e) => {
  const btn = e.target.closest('button[data-go], button[data-cmd]');
  if (!btn || btn.disabled) return;
  const { go: dest, course: k, cmd } = btn.dataset;
  if (dest) return go(dest, k);

  switch (cmd) {
    case 'theme':
      changeDark(!store.amoled);
      break;
    case 'discard':
      cancelVoice();
      break;
    case 'providers':
      cancelVoice();
      device.manage();
      break;
    case 'terms':
      if ($('alias')) pendingName = $('alias').value;
      legalReturn = page;
      go('terms');
      break;
    case 'closeTerms':
      go(legalReturn);
      break;
    case 'erase':
      $('eraseBox').hidden = false;
      break;
    case 'keep':
      $('eraseBox').hidden = true;
      break;
    case 'confirmErase':
      eraseProfile();
      break;
    case 'practiceStart':
      beginPractice();
      break;
    case 'chooseLevel': {
      const l = Number(btn.dataset.lvl);
      store.start[course] = l;
      store.recent = course;
      save();
      chime('open');
      const i = l * 2;
      startLesson(course, completed(course, i) && !completed(course, i + 1) ? i + 1 : i);
      break;
    }
    case 'resume': {
      startLesson(store.recent, nextLesson(store.recent));
      break;
    }
    case 'filter':
      filterCat = btn.dataset.cat;
      go('home', null, false);
      break;
    case 'scrollLvl': {
      const el = $('lvl-' + btn.dataset.lvl);
      if (el) {
        el.scrollIntoView({
          behavior: matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth',
          block: 'start',
        });
        el.classList.remove('arrived');
        void el.offsetWidth;
        el.classList.add('arrived');
        document
          .querySelectorAll('[data-lvl][data-cmd=scrollLvl]')
          .forEach((b) => b.setAttribute('aria-pressed', String(b === btn)));
        chime('select');
      }
      break;
    }
    case 'start':
      chime('open');
      startLesson(course, Number(btn.dataset.lesson));
      break;
    case 'read':
      if (activity === 'reading') cancelVoice();
      else readLesson();
      break;
    case 'vocab':
      readLocal([[btn.dataset.word, quizData().lang]], true);
      break;
    case 'speakExample': {
      const ex = quizData().example;
      $('modelExample').hidden = false;
      $('modelExample').textContent = ex;
      readLocal([[ex, quizData().lang]], true);
      break;
    }
    case 'opt':
      checkAnswer(quizData().options[Number(btn.dataset.index)]);
      break;
    case 'hint':
      giveHint(false);
      break;
    case 'next': {
      if (!quiz.solved) break;
      if (quiz.practice && ++quiz.practice.index < 4) practiceNext(quiz.practice);
      else if (!quiz.practice && quiz.pos === 0) startLesson(quiz.k, quiz.i, 1);
      else {
        go('result');
        chime('success');
      }
      break;
    }
    case 'dictate':
      dictate(true);
      break;
    case 'ask':
      go('chat');
      break;
    case 'returnQuiz':
      quiz = context.ref;
      course = quiz.k;
      go('quiz');
      break;
    case 'startTalk':
      go('chat');
      if (cloud) recordCloud();
      else dictate(false);
      break;
    case 'talk':
      if (activity === 'recording') {
        if (device) device.finishRecording();
        else if (recorder?.state === 'recording') recorder.stop();
      } else if (activity !== 'idle') cancelVoice();
      else if (cloud) recordCloud();
      else dictate(false);
      break;
    case 'sample':
      if (page === 'home') {
        context = null;
        thread = [];
      }
      askTutor(btn.dataset.question);
      break;
    case 'replay':
      sayReply(thread[Number(btn.dataset.index)].text);
      break;
    case 'reset':
      $('draft').value = '';
      cancelVoice();
      context = null;
      thread = [];
      draft = '';
      go('chat');
      break;
    case 'sound':
      store.auto = !store.auto;
      if (!store.auto) cancelVoice();
      if ($('autoRead')) $('autoRead').checked = store.auto;
      save();
      renderHeader();
      toast(store.auto ? 'Lectura automática activada.' : 'Lectura automática silenciada.');
      break;
    case 'setDemo':
      if (device) $('nativePanel').hidden = true;
      $('apiFields').hidden = true;
      $('demoInfo').hidden = false;
      btn.setAttribute('aria-pressed', 'true');
      btn.nextElementSibling.setAttribute('aria-pressed', 'false');
      break;
    case 'setApi':
      if (device) $('nativePanel').hidden = false;
      $('apiFields').hidden = false;
      $('demoInfo').hidden = true;
      btn.setAttribute('aria-pressed', 'true');
      btn.previousElementSibling.setAttribute('aria-pressed', 'false');
      break;
    case 'testVoice':
      if (activity === 'reading') {
        cancelVoice();
        break;
      }
      readLocal(
        [['Hola, soy Milo, tu tutor de voz. ¿Qué quieres aprender hoy?']],
        true,
        Number($('rateSel').value),
      );
      break;
    case 'clearKeys':
      thread = [];
      draft = '';
      credentials = null;
      cloud = false;
      go('settings');
      toast('Claves borradas de la memoria.');
      break;
    case 'leaveSettings': {
      const d = returnTo || 'home';
      returnTo = null;
      go(d);
      break;
    }
  }
});

document.addEventListener('input', (e) => {
  if (e.target.id === 'courseSearch') {
    searchTerm = e.target.value;
    const grid = document.querySelector('.course-grid');
    if (grid) {
      const filtered = KEYS.filter((k) => {
        const c = CATALOG[k];
        if (filterCat !== 'all' && c.cat !== filterCat) return false;
        if (searchTerm && !plain(c.name + ' ' + c.desc).includes(plain(searchTerm))) return false;
        return true;
      });
      grid.innerHTML = filtered.length
        ? filtered.map(courseCardHtml).join('')
        : '<div class="notice">No encontramos cursos con ese filtro.</div>';
    }
  }
});

document.addEventListener('change', (e) => {
  if (e.target.id === 'practiceCourse') $('practiceLevel').innerHTML = levelOptions(e.target.value);
  if (e.target.id === 'darkToggle') changeDark(e.target.checked);
  if (e.target.id === 'fxToggle') {
    store.sfx = e.target.checked;
    save();
    chime('select');
  }
  if (e.target.id === 'freeExploreToggle') {
    store.freeExplore = e.target.checked;
    save();
    go('map', course, false);
    toast(store.freeExplore ? 'Modo exploración libre activado.' : 'Modo progresivo activado.');
  }
});

document.addEventListener('submit', (e) => {
  e.preventDefault();
  if (e.target.id === 'welcomeForm' || e.target.id === 'rename') {
    const first = e.target.id === 'welcomeForm';
    const name = $(first ? 'alias' : 'nickname')
      .value.trim()
      .slice(0, 32);
    if (!name) return toast('Escribe un nombre o apodo.', 'warn');
    if (first) {
      if (!$('accept').checked) return;
      store.accepted = TERMS_VERSION;
      store.acceptedAt = new Date().toISOString();
      pendingName = '';
    }
    store.name = name;
    save();
    if (first) {
      go('home');
      chime('open');
    }
    toast(
      !canSave
        ? 'El perfil solo estará disponible durante esta sesión.'
        : first
          ? '¡Hola, ' + name + '!'
          : 'Nombre actualizado.',
    );
    return;
  }
  if (e.target.id === 'answerForm') checkAnswer($('answer').value);
  if (e.target.id === 'chatForm') askTutor($('draft').value);
  if (e.target.id === 'configForm') saveSettings();
});

function changeDark(value) {
  store.amoled = value;
  setTheme();
  renderHeader();
  if ($('darkToggle')) $('darkToggle').checked = value;
  if (store.accepted) save();
}

function eraseProfile() {
  cancelVoice();
  try {
    for (const key of [STORE_KEY, 'vt:editorial:2', 'vt:learn:1']) localStorage.removeItem(key);
  } catch {
    toast('No se pudo acceder al almacenamiento. Borra los datos de la aplicación.', 'bad');
    return;
  }
  if (device) device.erase();
  credentials = null;
  cloud = false;
  thread = [];
  draft = '';
  context = null;
  quiz = null;
  pendingName = '';
  returnTo = null;
  course = 'en';
  filterCat = 'all';
  searchTerm = '';
  Object.assign(store, {
    accepted: '',
    acceptedAt: '',
    name: '',
    recent: 'en',
    auto: true,
    sfx: true,
    rate: 1,
    cloud: false,
    voice: 'Gemini',
    lastDay: '',
    dailyXP: 0,
    streak: 0,
    start: {},
    freeExplore: false,
    amoled: false,
  });
  for (const k of KEYS) store.solved[k] = [];
  setTheme();
  go('welcome');
}
function drawRoutes() {
  document.querySelectorAll('.serpentine').forEach((box) => {
    const svg = box.querySelector('svg.serp-svg');
    const [a, b] = box.querySelectorAll('.node-disc');
    if (!a || !b) return;
    const r = box.getBoundingClientRect();
    function center(el) {
      const d = el.getBoundingClientRect();
      return [d.left - r.left + d.width / 2, d.top - r.top + d.height / 2];
    }
    const [x, y] = center(a),
      [xx, yy] = center(b);
    svg.setAttribute('viewBox', '0 0 ' + r.width + ' ' + r.height);
    svg.querySelector('path').setAttribute('d', `M${x} ${y} C${x} ${yy},${xx} ${y},${xx} ${yy}`);
  });
}
window.addEventListener('resize', drawRoutes);
document.fonts?.ready.then(drawRoutes);
function goBack() {
  if (activity !== 'idle') cancelVoice();
  else if (page === 'terms') go(legalReturn);
  else if (page === 'settings') {
    const d = returnTo || 'home';
    returnTo = null;
    go(d);
  } else if (page === 'quiz' || page === 'result') go(quiz.practice ? 'practice' : 'map', course);
  else if (page === 'map') go(lastMap);
  else if (page === 'chat' && context) {
    quiz = context.ref;
    course = quiz.k;
    go('quiz');
  } else if (page !== 'home' && page !== 'welcome') go('home');
  else return false;
  return true;
}
window.miloBack = goBack;
document.addEventListener('keydown', (e) => {
  if (e.key === 'Escape') goBack();
});
document.addEventListener('visibilitychange', () => {
  if (document.hidden) cancelVoice();
});
window.addEventListener('pagehide', () => {
  cancelVoice();
  credentials = null;
  cloud = false;
  thread = [];
  draft = '';
  $('configForm')?.reset();
});
window.addEventListener('pageshow', (e) => {
  if (e.persisted) go('home');
});

document.documentElement.classList.toggle('native', Boolean(device));
setTheme();
go(store.accepted ? 'home' : 'welcome', null, false);
