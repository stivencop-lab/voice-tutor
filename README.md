# Voice Tutor · Beta 0.1

Aprende con Milo desde Android o con el HTML descargable de la [beta](https://github.com/stivencop-lab/voice-tutor/releases/tag/v0.1.0-beta.1). Para empezar, elige un apodo, lee los términos y confirma la aceptación. Las lecciones, los mapas y la práctica por escrito funcionan sin claves. El perfil y el progreso de cada instalación son independientes.

## Cómo probar la beta

- En **Aprender** elige inglés, alemán, japonés, francés, portugués, SQL, Python, matemáticas o finanzas personales. Hay 60 lecciones y 120 retos.
- En el mapa de **Inglés** pulsa **B1 → Empezar B1** para practicar anécdotas de viaje. Puedes empezar en otro nivel sin marcar los anteriores como superados. Los niveles orientan la práctica y no certifican dominio.
- Usa **Escuchar**, toca las palabras para oírlas y contesta con el micrófono, por escrito o con las opciones. Cada acierto nuevo suma 10 XP. La corrección compara variantes previstas. No evalúa la pronunciación ni ejecuta código.
- **Practica con nosotros** mezcla los cuatro retos de un nivel. Mide aciertos al primer intento sin pistas y mantiene los XP de la ruta.
- Desde una lección, **Pregúntale a Milo** lleva el reto al chat. El modo demo usa ejemplos del catálogo. **Nuevo tema** limpia la conversación. El chat funciona por turnos.
- Pulsa la luna para activar el negro AMOLED. En **Ajustes** puedes cambiar el apodo, desactivar sonidos, ajustar la lectura, revisar términos y eliminar tus datos locales. Se respeta la preferencia del sistema para reducir movimiento.

## Voz y conexiones opcionales

Las lecciones usan la síntesis y el dictado del dispositivo. El ritmo de lectura y el apoyo cambian según el nivel. La narración separa ejemplos en el idioma de estudio. El motor y los paquetes instalados determinan los idiomas disponibles. El dictado puede requerir Internet y permiso de micrófono. También puedes escribir.

Para la conversación con IA abre **Ajustes → Mis API**. En Android pulsa **Configurar mis claves**.

1. Añade tu [clave de Deepgram](https://console.deepgram.com/) para transcribir en español con Nova-3. Puedes seleccionar [Deepgram Aura-2 Celeste](https://developers.deepgram.com/docs/tts-models) como voz.
2. Para usar [Gemini Flash TTS](https://ai.google.dev/gemini-api/docs/speech-generation) con la voz Aoede, añade también tu [clave de Google AI Studio](https://aistudio.google.com/apikey). Consulta las [cuotas y tarifas](https://ai.google.dev/gemini-api/docs/pricing). Cada servicio puede aplicar cargos.
3. Configura la URL base HTTPS de una IA compatible con OpenAI, por ejemplo `https://api.openai.com/v1`, el modelo de chat y la clave de ese proveedor. El cliente añade `/chat/completions`, usa Bearer y lee `choices[0].message.content`.
4. Guarda y abre **Conversar**. Pulsa **Hablar con Milo** y luego **Enviar grabación**. El envío es automático al alcanzar 60 segundos. Puedes cancelar durante la grabación. Cancelar una solicitud ya enviada no retira los datos del proveedor.

## Datos y alcance

Beta de prueba personal con claves propias. En Android las claves se cifran con AES-GCM y Android Keystore. Solo la capa nativa accede a ellas. El HTML autónomo las conserva en memoria hasta recargar o cerrar la pestaña. Úsalo en un navegador moderno que admita JavaScript. El dictado y las llamadas a servicios externos están sujetos a los permisos, el contexto seguro y las reglas CORS de cada proveedor. Nunca incluyas secretos en el repositorio ni en el APK.

El chat se conserva en memoria hasta el cierre de la sesión. En modo API, Deepgram recibe la grabación enviada, la IA recibe la consulta, hasta seis intercambios anteriores y la lección vinculada, y la voz seleccionada recibe la respuesta. La grabación temporal de Android se elimina al terminar. Los servicios del dispositivo y los proveedores externos tienen sus propias políticas de tratamiento.

La [página de términos](app/src/main/web/profile.js) registra localmente la fecha y la versión aceptada. Se redactó tomando como referencia la [Ley 1581 de 2012](https://normograma.crcom.gov.co/crc/compilacion/docs/ley_1581_2012.htm), la [Ley 1480 de 2011](https://normograma.crcom.gov.co/crc/compilacion/docs/ley_1480_2011.htm) y la [Ley 527 de 1999](https://normograma.crcom.gov.co/crc/compilacion/docs/ley_0527_1999.htm). Para un servicio que trate datos de terceros, completa el responsable, domicilio, contacto privado y procedimiento de atención, y solicita revisión jurídica en Colombia.

## Compilación y pruebas

Se requieren JDK 17, Android SDK 35, Build Tools 35.0.0 y un Android 8.1 o posterior con WebView actualizado. En Windows usa `gradlew.bat`.

```sh
./gradlew clean assembleDebug testDebugUnitTest lintDebug assembleRelease
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

La tarea `./gradlew bundleTutor` empaqueta [las fuentes de la interfaz](app/src/main/web) en `app/build/generated/milo/learn.html`. El APK incluye ese mismo documento y bloquea la carga de red en el WebView. El HTML ya incluye las ilustraciones, las fuentes Fraunces y Plus Jakarta Sans con sus licencias OFL y los sonidos generados por Web Audio. El APK de la beta usa una firma de pruebas. Para distribución estable configura una clave de producción privada.

Robolectric comprueba el puente, las solicitudes de permisos y la configuración. Las pruebas de los proveedores usan respuestas simuladas. Para recorrer también la interfaz con Node.js y Chromium, después de compilar ejecuta lo siguiente.

```sh
npm install --no-save --package-lock=false playwright
npx playwright install chromium
node tests/beta.cjs
```

Puedes indicar un Chromium ya instalado con `CHROMIUM_PATH`. La prueba recorre los 120 retos y simula eventos de voz sin enviar audio. Antes de distribuir a más personas, comprueba en un teléfono los permisos, las voces instaladas, los dos proveedores con claves propias y la cancelación al cambiar de pantalla.
