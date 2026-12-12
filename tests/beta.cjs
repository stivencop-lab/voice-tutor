// Run after ./gradlew bundleTutor. All speech and network events are simulated.
const { chromium } = require('playwright');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const html = fs.readFileSync('app/build/generated/milo/learn.html');
const courses = vm.runInNewContext(fs.readFileSync('app/src/main/web/catalog.js', 'utf8') + '\nCATALOG');

async function test(browser) {
  const page = await browser.newPage({ viewport: { width: 390, height: 844 }, isMobile: true });
  const errors = [];
  page.on('pageerror', (error) => errors.push(error.message));
  await page.route('**/*', (route) => {
    if (route.request().url() === 'https://tutor.test/')
      return route.fulfill({ contentType: 'text/html', body: html });
    errors.push('Unexpected request: ' + route.request().url());
    return route.abort();
  });
  page.setDefaultTimeout(4000);
  await page.goto('https://tutor.test/');
  const click = (selector) =>
    page
      .locator(selector + ':visible')
      .first()
      .click();
  const command = (name) => click('[data-cmd=' + name + ']');
  const nav = (name) => click('#nav [data-go=' + name + ']');
  const state = () => page.evaluate(() => JSON.parse(localStorage.getItem('vt:milo:1')));
  const check = async (dest) => assert.equal(await page.getAttribute('body', 'data-page'), dest);
  const accept = async () => {
    await page.check('#accept');
    await click('#welcomeForm [type=submit]');
    await check('home');
  };

  await check('welcome');
  await page.fill('#alias', '  Ana <b>  ');
  await click('#welcomeForm [type=submit]');
  assert.equal(await state(), null);
  await command('terms');
  assert.match(await page.innerText('.legal'), /Ley 1581/);
  await command('closeTerms');
  assert.equal((await page.inputValue('#alias')).trim(), 'Ana <b>');
  await accept();
  assert.equal((await state()).name, 'Ana <b>');
  assert.equal(await page.locator('main .overline b').count(), 0);
  await command('theme');
  await page.reload();
  await check('home');
  assert.ok(await page.locator('html.amoled').count());
  await page.fill('#courseSearch', 'ingles');
  assert.equal(await page.locator('.course-grid button').count(), 1);

  // Use the native interface contract after reload to test the actual bundled JS.
  await page.addInitScript(() => {
    window.calls = [];
    window.LessonDevice = { provider: () => 'Deepgram', theme() {}, stop() {}, erase() {} };
    for (const method of ['read', 'listen', 'ask', 'record', 'speak', 'finishRecording']) {
      window.LessonDevice[method] = (...args) => window.calls.push([method, ...args]);
    }
  });
  await page.reload();
  const last = () => page.evaluate(() => window.calls.at(-1));
  const emit = (id, type, value = '') => page.evaluate((args) => window.miloEvent(...args), [id, type, value]);
  await click('[data-go=map][data-course=en]');
  await click('[data-cmd=chooseLevel][data-lvl="0"]');
  const earlyRate = (await last())[2];
  await click('[data-go=map]');
  await click('[data-cmd=chooseLevel][data-lvl="3"]');
  await check('quiz');
  const [method, parts, rate, token] = await last();
  assert.equal(method, 'read');
  assert.ok(earlyRate < rate && JSON.parse(parts).some((part) => part[1] === 'en-US'));
  await click('#dictateBtn');
  const [listen, lang, id] = await last();
  assert.equal(listen, 'listen');
  assert.equal(lang, 'en-US');
  await emit(id, 'listening');
  await emit(id, 'meter', '20,0');
  await emit(token, 'end');
  assert.ok(await page.isVisible('#eqPanel .state-listening .milo-beak-open'));
  assert.ok(await page.evaluate(() => parseInt(document.querySelector('#eqBars i').style.height) > 5));
  await emit(id, 'heard', 'went');
  await click('#nextBtn');
  await page.fill('#answer', courses.en.units[6].tasks[1].answers[0]);
  await page.press('#answer', 'Enter');
  await click('#nextBtn');
  await check('result');
  assert.deepEqual((await state()).solved.en, [12, 13]);
  await click('[data-go=map]');
  assert.ok(await page.isEnabled('[data-lesson="7"]'));
  await click('[data-go=practice]');
  await page.selectOption('#practiceLevel', '3');
  await command('practiceStart');
  for (let i = 0; i < 4; i++) {
    const prompt = await page.innerText('main h2');
    const answer = courses.en.units
      .slice(6, 8)
      .flatMap((u) => u.tasks)
      .find((t) => t.prompt === prompt).answers[0];
    if (i === 0) await command('hint');
    await page.fill('#answer', answer);
    await page.press('#answer', 'Enter');
    await click('#nextBtn');
  }
  assert.match(await page.innerText('main'), /3 de 4/);
  assert.equal((await state()).dailyXP, 20);
  await nav('settings');
  await command('setApi');
  await click('#configForm button[type=submit]');
  await nav('home');
  await click('[data-go=map][data-course=en]');
  await click('[data-lesson="6"]');
  await command('ask');
  await command('talk');
  const [record, rec] = await last();
  assert.equal(record, 'record');
  await emit(rec, 'recording');
  await emit(rec, 'meter', '15,3');
  assert.match(await page.innerText('#eqStatus'), /3 \/ 60/);
  await command('talk');
  assert.equal((await last())[0], 'finishRecording');
  await emit(rec, 'heard', 'Ayúdame');
  const [ask, , prompt, turn] = await last();
  assert.equal(ask, 'ask');
  assert.match(prompt, /Inglés B1/);
  assert.ok(!prompt.includes('Ana <b>'));
  await emit(turn, 'reply', 'Ayer se dice yesterday.');
  const [speak, , speed, audio] = await last();
  assert.equal(speak, 'speak');
  assert.equal(speed, rate);
  await emit(audio, 'speaking');
  assert.ok(await page.isVisible('#eqPanel .state-speaking'));
  await command('returnQuiz');
  await emit(turn, 'reply', 'Respuesta tardía');
  await check('quiz');
  await nav('settings');
  await page.uncheck('#autoRead');
  await page.uncheck('#fxToggle');
  await command('setDemo');
  await click('#configForm button[type=submit]');
  await nav('home');

  // Take every lesson through the UI, including the already credited B1 lesson.
  const result = await page.evaluate((catalog) => {
    const click = (s) => {
      const el = document.querySelector(s);
      if (!el || el.disabled || !el.offsetHeight) throw Error(document.body.dataset.page + ' · ' + s);
      el.click();
    };
    const norm = (s) =>
      s
        .toLowerCase()
        .normalize('NFD')
        .replace(/[\u0300-\u036f¿?!¡.,、。;:“”"'’]/g, '')
        .trim();
    let solved = 0;
    for (const [k, c] of Object.entries(catalog)) {
      click('#nav [data-go=home]');
      click('[data-go=map][data-course=' + k + ']');
      for (const [i, u] of c.units.entries()) {
        click('[data-lesson="' + i + '"]');
        for (const t of u.tasks) {
          const answer = t.options.findIndex((o) => t.answers.some((a) => norm(a) === norm(o)));
          if (answer < 0) throw Error(k + ' / ' + t.prompt);
          if (document.querySelector('#choices').hidden) click('#hintBtn');
          click('[data-cmd=opt][data-index="' + answer + '"]');
          click('#nextBtn');
          solved++;
        }
        click('main [data-go=map]');
      }
    }
    return solved;
  }, courses);
  assert.equal(result, 120);
  assert.equal((await state()).dailyXP, 1200);
  await page.reload();
  await nav('stats');
  await nav('settings');
  await command('terms');
  await command('closeTerms');
  await command('erase');
  await command('confirmErase');
  await check('welcome');
  assert.equal(await state(), null);
  assert.deepEqual(errors, []);
  console.log('OK · bienvenida, términos, AMOLED, B1, voz simulada, práctica, 120 retos, 1200 XP, borrado');
}

(async () => {
  const browser = await chromium.launch({ executablePath: process.env.CHROMIUM_PATH || undefined });
  try {
    await test(browser);
  } finally {
    await browser.close();
  }
})().catch((err) => {
  console.error(err);
  process.exitCode = 1;
});
