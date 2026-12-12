// Preferences and progress never contain the cloud credentials or the conversation.
const device = window.LessonDevice;
const TERMS_VERSION = 'CO-0.1';
const STORE_KEY = 'vt:milo:1';
const store = {
  name: '',
  accepted: '',
  acceptedAt: '',
  amoled: false,
  sfx: true,
  auto: true,
  rate: 1,
  voice: 'Gemini',
  recent: 'en',
  freeExplore: false,
  cloud: false,
  solved: {},
  start: {},
  streak: 0,
  lastDay: '',
  dailyXP: 0,
};
let canSave = true,
  pendingName = '',
  legalReturn = 'welcome';
const today = () => new Date().toLocaleDateString('sv-SE', { timeZone: 'America/Bogota' });
const previousIndex = {
  en: [0, 1, 2, 4, 6, 7],
  de: [0, 1, 2, 3, 4, 5],
  ja: [0, 1, 2, 3, 4, 5],
  math: [0, 1, 2, 3, 4, 5],
  sql: [0, 1, 2, 3, 4, 5],
};
try {
  const current = localStorage.getItem(STORE_KEY);
  const reference = localStorage.getItem('vt:editorial:2');
  const raw = JSON.parse(current || reference || localStorage.getItem('vt:learn:1') || '{}');
  for (const k of KEYS) {
    const max = totalTasks(k);
    let solved = raw.solved?.[k];
    if (!Array.isArray(solved)) {
      const length = Number.isInteger(raw.count?.[k]) ? Math.min(max, raw.count[k]) : 0;
      solved = Array.from({ length }, (_, i) =>
        reference ? i : 2 * previousIndex[k]?.[Math.floor(i / 2)] + (i % 2),
      );
    }
    store.solved[k] = [...new Set(solved.filter((n) => Number.isInteger(n) && n >= 0 && n < max))];
    if (Number.isInteger(raw.start?.[k]) && CATALOG[k].levels[raw.start[k]]) store.start[k] = raw.start[k];
  }
  if (KEYS.includes(raw.recent)) store.recent = raw.recent;
  if ([0.8, 1, 1.2].includes(raw.rate)) store.rate = raw.rate;
  if (raw.voice === 'Deepgram') store.voice = 'Deepgram';
  for (const k of ['auto', 'amoled', 'sfx', 'cloud', 'freeExplore'])
    if (typeof raw[k] === 'boolean') store[k] = raw[k];
  if (typeof raw.name === 'string') store.name = raw.name.trim().slice(0, 32);
  if (raw.accepted === TERMS_VERSION && store.name && Number.isFinite(Date.parse(raw.acceptedAt))) {
    store.accepted = TERMS_VERSION;
    store.acceptedAt = raw.acceptedAt;
  }
  if (typeof raw.lastDay === 'string' && /^\d{4}-\d\d-\d\d$/.test(raw.lastDay)) {
    store.lastDay = raw.lastDay;
    if (Number.isInteger(raw.streak) && raw.streak > 0 && dayGap() <= 1) store.streak = raw.streak;
    if (raw.lastDay === today() && Number.isInteger(raw.dailyXP) && raw.dailyXP > 0)
      store.dailyXP = raw.dailyXP;
  }
} catch {
  canSave = false;
}
for (const k of KEYS) store.solved[k] ||= [];
function save() {
  try {
    localStorage.setItem(STORE_KEY, JSON.stringify(store));
    canSave = true;
  } catch {
    canSave = false;
  }
}
function dayGap() {
  return (Date.parse(today()) - Date.parse(store.lastDay)) / 86400000;
}
function count(k) {
  return store.solved[k].length;
}
const passed = (k, n) => store.solved[k].includes(n);
function completed(k, i) {
  return passed(k, 2 * i) && passed(k, 2 * i + 1);
}
function nextLesson(k) {
  const start = (store.start[k] || 0) * 2;
  const list = CATALOG[k].units;
  for (let n = 0; n < list.length; n++) {
    const i = (start + n) % list.length;
    if (!completed(k, i)) return i;
  }
  return start;
}
function unlocked(k, i) {
  return (
    store.freeExplore ||
    i === 0 ||
    i === nextLesson(k) ||
    i === (store.start[k] || 0) * 2 ||
    completed(k, i - 1) ||
    passed(k, i * 2) ||
    passed(k, i * 2 + 1)
  );
}
function recordWin(q) {
  const n = q.i * 2 + q.pos;
  if (passed(q.k, n)) return false;
  store.solved[q.k].push(n);
  store.recent = q.k;
  if (store.lastDay !== today()) {
    store.streak = dayGap() === 1 ? store.streak + 1 : 1;
    store.dailyXP = 0;
    store.lastDay = today();
  }
  store.dailyXP += 10;
  save();
  return true;
}
function setTheme() {
  document.documentElement.classList.toggle('amoled', store.amoled);
  document.querySelector('meta[name=theme-color]').content = store.amoled ? '#000000' : '#FAF7F2';
  device?.theme(store.amoled);
}
function themeButton() {
  const label = store.amoled ? 'Usar modo claro' : 'Usar modo AMOLED';
  return `<button class="btn-circle btn-outline" type="button" data-cmd="theme" title="${label}" aria-label="${label}" aria-pressed="${store.amoled}">${ico(store.amoled ? 'sun' : 'moon')}</button>`;
}

function welcomeView() {
  return `<section class="welcome card">
 <div class="welcome-art">${scenery()}${renderMilo('', 'idle')}</div>
 <form class="stack" id="welcomeForm">
 <div class="overline">Voice Tutor · Beta 0.1</div>
 <h1>¡Hola! Soy Milo.</h1>
 <p>Aprende con lecciones cortas y practica conmigo a tu ritmo.</p>
 <label class="stack-sm"><b>¿Cómo quieres que te llamemos?</b>
 <input id="alias" type="text" placeholder="Tu nombre o apodo" autocomplete="off" required maxlength="32" value="${esc(pendingName || store.name)}"></label>
 <small>Usa un apodo. Se guarda aquí, junto con tu progreso.</small>
 <button type="button" class="btn-link" data-cmd="terms">${ico('shield')} Leer términos y privacidad</button>
 <label class="consent"><input id="accept" type="checkbox" required><span>He leído y acepto los términos de uso. Autorizo el guardado local de mi perfil y progreso.</span></label>
 <button type="submit" class="btn-primary">Empezar a aprender ${ico('arrow')}</button>
 </form></section>`;
}
function termsView() {
  const back =
    '<button type="button" class="btn-link" data-cmd="closeTerms">' + ico('back') + ' Volver</button>';
  return `<article class="legal card stack">${back}
 <div class="overline">Colombia · Beta 0.1 · 12 de diciembre de 2026</div>
 <h1>Términos de uso y privacidad</h1>
 <p>Versión ${TERMS_VERSION}. Esta beta educativa de Voice Tutor es para prueba personal. Puedes descargarla y practicar en tu dispositivo. Las lecciones y funciones pueden cambiar durante las pruebas. Si no aceptas, puedes cerrar la aplicación. No necesitas una cuenta ni una suscripción.</p>
 <h2>Qué ofrece Milo</h2>
 <p>Los niveles son orientativos. Las prácticas y los puntos no equivalen a una certificación. La IA puede equivocarse. Verifica los datos importantes. Las lecciones de finanzas son educativas y no constituyen asesoría individual.</p>
 <p>Usa los servicios con respeto a los derechos de otros. No introduzcas datos privados de terceros, información sensible ni grabaciones de otras personas. Si eres menor, revisa estos términos con tu representante y usa la práctica local bajo su supervisión. Las conexiones externas están pensadas para adultos con claves propias.</p>
 <h2>Datos en tu dispositivo</h2>
 <p>El apodo personaliza la bienvenida. Las respuestas acertadas, el nivel, la racha y los ajustes permiten retomar la ruta. Guardamos localmente la versión y la fecha de tu aceptación. No hay servidor de perfiles ni publicidad. El historial de conversación está en memoria y se borra al cambiar de tema o cerrar la sesión.</p>
 <p>${device ? 'En Android las claves se cifran en el teléfono con Android Keystore. Puedes eliminarlas en Conexiones.' : 'En el HTML las claves se conservan en memoria hasta que las borres, cierres la pestaña o recargues.'} El perfil y el progreso permanecen hasta que los borres o elimines los datos de la aplicación o del navegador. El almacenamiento puede no estar disponible en algunos visores.</p>
 <h2>Opciones de voz y servicios externos</h2>
 <p>El micrófono es opcional. Puedes escribir o elegir una respuesta. El sistema de dictado y las voces del dispositivo pueden requerir Internet y procesar audio o texto fuera de Colombia, según tu configuración. El permiso de micrófono se solicita por separado al hablar. Puedes retirarlo en los ajustes del sistema.</p>
 <p>En modo API, Deepgram recibe las grabaciones que envíes para transcribirlas. El proveedor de IA que elijas recibe la consulta, hasta seis intercambios previos y el contexto de la lección vinculada. Gemini o Deepgram recibe el texto que vaya a leer. El apodo no se añade a las solicitudes. No se crea una huella de voz. Al cancelar se detiene la actividad local, sin retirar datos ya enviados.</p>
 <p>Los proveedores pueden conservar o tratar datos en otros países conforme a sus propias políticas. Revisa condiciones, autorizaciones, ubicación, tarifas y cuotas antes de activar las conexiones. Voice Tutor no cobra por esta beta. Los servicios externos pueden generar cargos directos en tus cuentas.</p>
 <h2>Tus derechos y controles</h2>
 <p>Puedes conocer, actualizar, rectificar y pedir la supresión de tus datos, solicitar prueba de autorización, conocer el uso dado a tus datos y revocar tu autorización cuando proceda. En Ajustes puedes consultar la aceptación, cambiar el apodo y borrar tus datos locales. Para datos ya enviados, acude también al canal de privacidad de cada proveedor.</p>
 <p>El proyecto público es stivencop-lab/voice-tutor en GitHub. No publiques información personal en reportes de errores. Esta edición no ofrece custodia central de datos ni un canal privado de atención. Antes de un despliegue que recolecte datos de terceros deberán identificarse el responsable, sus datos de contacto y el procedimiento de consultas y reclamos.</p>
 <p>Si corresponde, puedes presentar queja ante la Superintendencia de Industria y Comercio después de agotar la consulta o el reclamo ante el responsable o encargado. Nada en este texto limita los derechos irrenunciables del consumidor.</p>
 <h2>Consultas y reclamos en Colombia</h2>
 <p>Una consulta de datos personales debe dirigirse al responsable o encargado que trata los datos. El plazo general es de diez días hábiles desde la recepción. Para un reclamo, identifica al titular, describe los hechos e incluye una dirección de respuesta y los soportes pertinentes. El plazo general es de quince días hábiles desde el día siguiente a la recepción del reclamo completo.</p>
 <p>Si hace falta más tiempo, deben informarte los motivos y la nueva fecha. La ampliación máxima es de cinco días hábiles para consultas y ocho para reclamos, según los artículos 14 y 15 de la Ley 1581 de 2012.</p>
 <h2>Marco de referencia</h2>
 <p>Constitución Política de Colombia, artículo 15. Ley 1581 de 2012 y Decreto 1074 de 2015 sobre protección de datos. Ley 1480 de 2011 sobre protección al consumidor y Ley 527 de 1999 sobre mensajes de datos. Las modificaciones sustanciales requerirán nueva aceptación.</p>
 ${store.accepted ? '<p class="notice">Aceptación local · ' + esc(new Date(store.acceptedAt).toLocaleString('es-CO')) + '</p>' : ''}
 ${back}</article>`;
}
