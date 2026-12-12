/* =========================================================
   10. VOICE ENGINE + WEB AUDIO API EQUALIZER
   ========================================================= */
let voiceRun = 0,
  activity = 'idle',
  controller = null,
  recognizer = null,
  recorder = null,
  stream = null;
let audioCtx = null,
  analyser = null,
  rafId = null,
  recTimer = null,
  recClock = null,
  player = null,
  soundUrl = null;

function setVoiceState(next, txt = '') {
  activity = next;
  const live = next === 'listening' || next === 'recording';
  const speaking = next === 'reading' || next === 'loading';
  setMiloState(live ? 'listening' : next === 'reading' ? 'speaking' : next === 'idle' ? 'idle' : 'thinking');
  document.body.dataset.voice = next;
  if ($('discard')) $('discard').hidden = next !== 'recording';
  if ($('submitText')) $('submitText').disabled = live || next === 'waiting' || next === 'permission';
  if ($('testVoice')) $('testVoice').textContent = speaking ? 'Detener voz' : 'Probar voz';
  if (live) chime('listen');
  document.body.classList.toggle('mic-live', live);

  if ($('eqPanel')) {
    $('eqPanel').hidden = next === 'idle';
    $('eqPanel').querySelector('.milo-beak-open').removeAttribute('style');
    if (live) $('eqBars').classList.add('eq-fallback');
    if (live && page === 'quiz') $('eqPanel').scrollIntoView({ block: 'nearest' });
    if ($('eqStatus') && txt) $('eqStatus').textContent = txt;
  }
  if ($('dictateWrap')) $('dictateWrap').classList.toggle('is-live', live);
  if ($('dictateBtn')) {
    $('dictateBtn').className = (live ? 'btn-terra' : 'btn-soft') + ' btn-circle';
    $('dictateBtn').innerHTML = ico(live ? 'stop' : 'mic');
  }
  if ($('speakWrap')) $('speakWrap').classList.toggle('is-live', live);
  if ($('speakBtn')) {
    const labels = {
      idle: 'Hablar con Milo',
      permission: 'Cancelar',
      listening: 'Detener dictado',
      recording: 'Enviar grabación',
      waiting: 'Cancelar',
      reading: 'Detener voz',
      loading: 'Cancelar audio',
    };
    $('speakBtn').innerHTML =
      `${ico(next === 'idle' ? 'mic' : next === 'recording' ? 'send' : 'stop')} ${labels[next] || 'Hablar'}`;
  }
  if ($('activityLabel')) $('activityLabel').textContent = txt || 'Toca el micrófono para hablar';
  if ($('readBtn')) $('readBtn').innerHTML = speaking ? `${ico('stop')} Detener` : `${ico('audio')} Escuchar`;
}

function startEqualizer(mediaStream) {
  const bars = $('eqBars');
  if (!bars) return;
  try {
    const AudioContext = window.AudioContext || window.webkitAudioContext;
    audioCtx = new AudioContext();
    analyser = audioCtx.createAnalyser();
    analyser.fftSize = 64;
    audioCtx.createMediaStreamSource(mediaStream).connect(analyser);
    bars.classList.remove('eq-fallback');
    const data = new Uint8Array(analyser.frequencyBinCount);
    const items = bars.querySelectorAll('i');
    const tick = () => {
      if (!analyser) return;
      analyser.getByteFrequencyData(data);
      items.forEach((el, idx) => {
        const val = data[idx + 1] || 0;
        el.style.height = Math.max(5, Math.min(28, (val / 255) * 30)) + 'px';
      });
      rafId = requestAnimationFrame(tick);
    };
    tick();
  } catch {
    bars.classList.add('eq-fallback');
  }
}

function stopMedia() {
  if (rafId) cancelAnimationFrame(rafId);
  rafId = null;
  if (audioCtx) {
    try {
      audioCtx.close();
    } catch {}
    audioCtx = null;
    analyser = null;
  }
  if (recClock) clearInterval(recClock);
  recClock = null;
  if (stream) stream.getTracks().forEach((t) => t.stop());
  stream = null;
}

function cancelVoice() {
  voiceRun++;
  device?.stop();
  clearTimeout(recTimer);
  recTimer = null;
  if (recognizer) {
    const r = recognizer;
    recognizer = null;
    try {
      r.abort();
    } catch {}
  }
  if (recorder) {
    const r = recorder;
    recorder = null;
    if (r.state !== 'inactive')
      try {
        r.stop();
      } catch {}
  }
  stopMedia();
  if (controller) {
    controller.abort();
    controller = null;
  }
  if (player) {
    player.pause();
    player = null;
  }
  if (soundUrl) {
    URL.revokeObjectURL(soundUrl);
    soundUrl = null;
  }
  try {
    window.speechSynthesis?.cancel();
  } catch {}
  setVoiceState('idle');
}

function readLocal(parts, manual = false, rate = store.rate) {
  if (!manual && !store.auto) return;
  cancelVoice();
  rate = Math.max(0.6, Math.min(1.4, rate * currentProfile().pace));
  const id = voiceRun;
  if (device) {
    setVoiceState('reading', 'Milo está hablando…');
    device.read(JSON.stringify(parts), rate, id);
    return;
  }
  const synth = window.speechSynthesis;
  if (!synth || !window.SpeechSynthesisUtterance) {
    if (manual) toast('Este navegador no dispone de voz.', 'warn');
    return;
  }
  setVoiceState('reading', 'Leyendo en voz alta…');
  function nextPart() {
    if (id !== voiceRun || !parts.length) {
      if (id === voiceRun) setVoiceState('idle');
      return;
    }
    const [text, lang = 'es-ES'] = parts.shift();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = lang;
    u.rate = rate;
    const voices = synth.getVoices().filter((v) => v.lang.toLowerCase().startsWith(lang.slice(0, 2)));
    if (voices[0]) u.voice = voices.find((v) => v.lang === lang) || voices[0];
    u.onend = nextPart;
    u.onerror = () => {
      if (id === voiceRun) setVoiceState('idle');
    };
    synth.speak(u);
  }
  nextPart();
}

// Read the target-language examples with their own pronunciation.
function spokenParts(text, lang) {
  const parts = [];
  for (const part of text.split(/(“[^”]+”|[ぁ-んァ-ン一-龯]+)/)) {
    if (!/[a-zA-Z0-9À-žぁ-んァ-ン一-龯]/.test(part)) continue;
    const example = part.startsWith('“') || /[ぁ-んァ-ン一-龯]/.test(part);
    parts.push([part.replace(/[“”]/g, ''), example ? lang : 'es-CO']);
  }
  return parts;
}
function readLesson(manual = true, includeInfo = true) {
  const d = quizData();
  const parts = includeInfo ? spokenParts(d.info, d.lang) : [];
  for (const fragment of d.prompt.split(/(«[^»]+»)/)) {
    const text = fragment.replace(/[«»]/g, '').replace(/___/g, ' … ').trim();
    if (text && /[a-zA-Z0-9À-žぁ-んァ-ン一-龯]/.test(text)) {
      parts.push([text, fragment.startsWith('«') ? d.lang : 'es-CO']);
    }
  }
  if (quiz.choices && !quiz.solved && currentProfile().pace < 0.9)
    for (const option of d.options) parts.push([option, d.lang]);
  readLocal(parts, manual);
}

function dictate(isQuiz) {
  if (activity === 'listening' || activity === 'permission') {
    cancelVoice();
    return;
  }
  cancelVoice();
  toast();
  const id = voiceRun;
  if (device) {
    setVoiceState('permission', 'Preparando el micrófono…');
    device.listen(isQuiz ? quizData().lang : 'es-ES', id);
    return;
  }
  const Speech = window.SpeechRecognition || window.webkitSpeechRecognition;
  if (!Speech) {
    toast('Tu navegador no soporta dictado de voz. Puedes escribir tu respuesta.', 'warn');
    return;
  }
  try {
    const r = (recognizer = new Speech());
    r.lang = isQuiz ? quizData().lang : 'es-ES';
    r.interimResults = true;
    r.continuous = false;
    r.onresult = (e) => {
      if (id !== voiceRun) return;
      const res = e.results[e.resultIndex || 0],
        heard = res[0].transcript.trim();
      if (!heard) return;
      if (isQuiz && $('answer')) $('answer').value = heard;
      else if ($('draft')) $('draft').value = heard;
      if (res.isFinal) {
        cancelVoice();
        if (isQuiz) checkAnswer(heard, true);
        else askTutor(heard);
      }
    };
    r.onerror = () => {
      if (id === voiceRun) {
        cancelVoice();
        toast('No se pudo escuchar. Revisa el permiso del micrófono.', 'warn');
      }
    };
    r.onend = () => {
      if (id === voiceRun && activity === 'listening') cancelVoice();
    };
    setVoiceState('listening', 'Escuchando… habla ahora');
    if ($('eqBars')) $('eqBars').classList.add('eq-fallback');
    r.start();
  } catch {
    cancelVoice();
    toast('No se pudo iniciar el micrófono.', 'warn');
  }
}

async function recordCloud() {
  cancelVoice();
  toast();
  const id = voiceRun;
  if (device) {
    setVoiceState('permission', 'Preparando el micrófono…');
    device.record(id);
    return;
  }
  if (!navigator.mediaDevices?.getUserMedia || !window.MediaRecorder) {
    toast('Grabación no disponible en este navegador.', 'warn');
    return;
  }
  try {
    setVoiceState('permission', 'Preparando el micrófono…');
    const media = await navigator.mediaDevices.getUserMedia({ audio: true });
    if (id !== voiceRun) {
      media.getTracks().forEach((t) => t.stop());
      return;
    }
    stream = media;
    const chunks = [],
      r = (recorder = new MediaRecorder(stream));
    r.ondataavailable = (e) => {
      if (e.data.size) chunks.push(e.data);
    };
    r.onstop = async () => {
      if (id !== voiceRun) return;
      stopMedia();
      recorder = null;
      const blob = new Blob(chunks, { type: (r.mimeType || 'audio/webm').split(';')[0] });
      try {
        setVoiceState('waiting', 'Transcribiendo con Deepgram…');
        const data = await apiFetch(
          'https://api.deepgram.com/v1/listen?model=nova-3&language=es&smart_format=true',
          { Authorization: 'Token ' + credentials.dg },
          blob,
          'Deepgram',
        );
        if (id !== voiceRun) return;
        const txt = data.results?.channels?.[0]?.alternatives?.[0]?.transcript;
        if (!txt) throw Error('No se escuchó voz.');
        askTutor(txt);
      } catch (err) {
        if (id !== voiceRun) return;
        cancelVoice();
        toast(err.message, 'bad');
      }
    };
    r.start();
    let sec = 0;
    setVoiceState('recording', 'Grabando · 0 / 60 s');
    startEqualizer(stream);
    recClock = setInterval(() => {
      sec++;
      if ($('activityLabel')) $('activityLabel').textContent = `Grabando · ${sec} / 60 s`;
      if ($('eqStatus')) $('eqStatus').textContent = `Grabando · ${sec} / 60 s`;
    }, 1000);
    recTimer = setTimeout(() => {
      if (recorder?.state === 'recording') recorder.stop();
    }, 60000);
  } catch {
    if (id !== voiceRun) return;
    cancelVoice();
    toast('Permiso de micrófono denegado.', 'warn');
  }
}

async function apiFetch(url, auth, payload, provider, binary = false) {
  controller = new AbortController();
  const isBlob = payload instanceof Blob;
  const res = await fetch(url, {
    method: 'POST',
    redirect: 'error',
    credentials: 'omit',
    cache: 'no-store',
    headers: { ...auth, 'Content-Type': isBlob ? payload.type : 'application/json' },
    body: isBlob ? payload : JSON.stringify(payload),
    signal: controller.signal,
  });
  if (!res.ok) throw Error(`${provider} devolvió error HTTP ${res.status}.`);
  return binary ? res.blob() : res.json();
}

async function sayReply(text) {
  if (!cloud) {
    const parts =
      context?.example === text ? [[text, context.lang]] : spokenParts(text, context?.lang || 'es-CO');
    return readLocal(parts, true);
  }
  cancelVoice();
  const id = voiceRun;
  setVoiceState('loading', 'Generando voz…');
  if (device) {
    device.speak(text, store.rate * currentProfile().pace, id);
    return;
  }
  try {
    let blob;
    if (store.voice === 'Deepgram') {
      blob = await apiFetch(
        'https://api.deepgram.com/v1/speak?model=aura-2-celeste-es&encoding=linear16&container=wav&sample_rate=24000',
        { Authorization: 'Token ' + credentials.dg },
        { text },
        'Deepgram',
        true,
      );
    } else {
      const res = await apiFetch(
        'https://generativelanguage.googleapis.com/v1beta/interactions',
        { 'x-goog-api-key': credentials.gem },
        {
          model: 'gemini-3.8-flash-tts',
          store: false,
          input: [{ type: 'user_input', content: [{ type: 'text', text }] }],
          response_format: { type: 'audio', mime_type: 'audio/wav' },
          generation_config: { speech_config: [{ voice: 'Aoede' }] },
        },
        'Gemini',
      );
      const audio = (res.steps || []).flatMap((s) => s.content || []).find((c) => c.type === 'audio');
      if (!audio?.data) throw Error('Gemini no devolvió audio.');
      blob = new Blob([Uint8Array.from(atob(audio.data), (c) => c.charCodeAt(0))], { type: 'audio/wav' });
    }
    if (id !== voiceRun) return;
    soundUrl = URL.createObjectURL(blob);
    player = new Audio(soundUrl);
    player.playbackRate = store.rate * currentProfile().pace;
    player.onended = () => {
      if (id === voiceRun) cancelVoice();
    };
    setVoiceState('reading', `${store.voice} · Hablando…`);
    player.onerror = () => {
      if (id === voiceRun) {
        cancelVoice();
        toast('No se pudo reproducir el audio.', 'warn');
      }
    };
    await player.play();
  } catch (err) {
    if (id !== voiceRun) return;
    cancelVoice();
    toast(err.message, 'warn');
  }
}

// Native events carry a turn token. Late results must not modify a new exercise.
window.miloEvent = (id, event, value) => {
  if (event === 'provider') {
    cloud = !!value;
    store.cloud = cloud;
    if (value) store.voice = value;
    thread = [];
    draft = '';
    save();
    go('settings');
    toast(cloud ? 'Voz de ' + store.voice + ' activada.' : 'Claves eliminadas.');
    return;
  }
  if (id !== voiceRun) return;
  switch (event) {
    case 'error':
      cancelVoice();
      toast(value, 'bad');
      break;
    case 'listening':
      setVoiceState('listening', 'Te escucho…');
      break;
    case 'recording':
      setVoiceState('recording', 'Grabando · 0 / 60 s');
      break;
    case 'waiting':
      setVoiceState('waiting', 'Transcribiendo…');
      break;
    case 'speaking':
      setVoiceState('reading', store.voice + ' · Hablando…');
      break;
    case 'end':
      setVoiceState('idle');
      break;
    case 'meter': {
      const [amp, seconds] = value.split(',').map(Number);
      if (!['listening', 'recording'].includes(activity)) break;
      if (activity === 'recording') $('eqStatus').textContent = 'Grabando · ' + seconds + ' / 60 s';
      const bars = $('eqBars');
      if (!bars || amp <= 0) break;
      bars.classList.remove('eq-fallback');
      // Native amplitude also drives the opening of the beak.
      const beak = $('eqPanel').querySelector('.milo-beak-open');
      beak.style.animation = 'none';
      beak.style.transform = 'scaleY(' + Math.min(1.55, 0.2 + amp / 16) + ')';
      Array.from(bars.children).forEach((bar, i) => {
        bar.style.height =
          4 + Math.min(24, amp * (0.65 + 0.35 * Math.sin(i * 1.6 + performance.now() / 100))) + 'px';
      });
      break;
    }
    case 'heard':
      cancelVoice();
      if (page === 'quiz') checkAnswer(value, true);
      else askTutor(value);
      break;
    case 'reply':
      thread.push({ role: 'assistant', text: value });
      go('chat', null, false);
      if (store.auto) sayReply(value);
      break;
  }
};
