# Voice Tutor · Android nativo

Versión de prueba 0.2.1. Milo es un búho tutor animado con Android Canvas. Las pantallas, los controles de voz y los ejercicios usan Java y Android Views. El APK incluye [el catálogo](app/src/main/assets/courses.json), ilustraciones vectoriales, las fuentes Fraunces y Plus Jakarta Sans y sus licencias OFL. Funciona desde Android 8.1.

## Una primera vuelta

1. Elige un apodo y revisa los [términos para Colombia](app/src/main/assets/terminos.txt). El perfil, la fecha de aceptación y el progreso se guardan en el teléfono.
2. Abre **Idiomas → Inglés de EE. UU. → B1 → Anécdotas de viaje**. Escucha la explicación, toca el ejemplo y pulsa **Ponerme a prueba**. Primero eliges, después recuerdas sin opciones y por último resuelves una situación nueva.
3. Abre **Practicar** para responder a los seis retos de un nivel en otro orden. Los errores y las preguntas con pista vuelven al final sin opciones. En idiomas también hay **Dictado a ciegas**, con dos frases por nivel y reproducción lenta.
4. Pulsa **Hablar** para iniciar una conversación o **Milo** para pedir ayuda con un reto. El modo local utiliza el catálogo. Puedes escribir o dictar. Pulsa **Nuevo tema** para eliminar el contexto.
5. Desde **Ajustes** personaliza el apodo, AMOLED, sonidos, lectura y velocidad. La opción **Eliminar mis datos** borra las preferencias, los aciertos, la aceptación y las conexiones.

Hay nueve cursos en cuatro temas, 60 lecciones y 180 retos. Cada acierto nuevo en la ruta suma 10 XP. Los repasos, las prácticas y los dictados no duplican puntos. Los niveles son orientativos. Se comparan variantes de respuesta previstas, sin ejecutar código ni calificar pronunciación. Puede haber otras respuestas válidas.

## Saludo y velocidad de lectura

El inicio saluda por el apodo guardado con la hora local del teléfono. La mañana comienza a las 05:00, la tarde a las 12:00 y la noche a las 18:00. El saludo se actualiza al regresar y cuando cambia el reloj o la zona horaria. Para mostrarlo no se necesita acceso a la ubicación ni se envía el apodo a los proveedores.

En **Ajustes → La voz de Milo**, la opción **Auto** usa 1,08× en A1, A1+ y N1, 1,12× en A2, B1 y N2 y 1,15× en niveles superiores. Las opciones fijas de 0,8×, 1× y 1,2× se mantienen en todos los niveles. **Más lento** reduce el ritmo solo para esa repetición del dictado.

Al actualizar, la velocidad base anterior de 1× pasa a Auto. Se conservan las selecciones anteriores de 0,8× y 1,2×. Puedes escuchar el resultado con **Probar voz**.

## Cómo probar la voz de Milo

Las voces instaladas en el dispositivo leen lecciones y ejemplos. La disponibilidad varía según idioma y motor. El reconocimiento y la síntesis del sistema pueden necesitar red. Al escuchar, Milo reacciona al nivel del micrófono. Al reproducir audio de proveedores, sigue la amplitud de la señal PCM. La síntesis del sistema usa una animación durante la lectura.

1. Abre **Ajustes → Conexiones y claves** y selecciona **Milo · Luciano de Deepgram**. Para probar la voz solo necesitas una [clave de Deepgram](https://console.deepgram.com/). Deja **Solo esta sesión** activado, guarda y pulsa **Probar voz**. También puedes seleccionar [Celeste](https://developers.deepgram.com/docs/tts-models).
2. Para habilitar el chat con IA añade el modelo, la clave del proveedor y la URL base HTTPS compatible con OpenAI. El cliente añade `/chat/completions`, usa Bearer y lee `choices[0].message.content`. La opción [Gemini Aoede](https://ai.google.dev/gemini-api/docs/speech-generation) requiere además la clave de Gemini.
3. En **Conversar** pulsa **Hablar** y después **Enviar audio**. Al llegar a 60 segundos se envía automáticamente. Puedes descartar la grabación antes del envío. El proveedor de transcripción es Deepgram Nova-3 en español. Los ejercicios y dictados de idiomas usan los servicios del teléfono.

En línea, Deepgram recibe el audio enviado y el proveedor de voz recibe el texto que va a leer. Si activas la IA de chat, recibe la consulta, el nivel, el reto vinculado y hasta seis intercambios previos. Cancelar no retira datos ya enviados. Los proveedores pueden cobrar por uso. Consulta sus condiciones y cuotas.

Las claves temporales se mantienen en memoria durante la actividad. Al desmarcar **Solo esta sesión** se cifran con Android Keystore y AES-GCM. No publiques claves. Usa credenciales con permisos y duración limitados. Eliminar una clave del teléfono no la revoca en el proveedor.

## Actualizar desde la beta 0.1

Al instalar sobre la beta anterior con la misma firma, un [importador aislado](app/src/main/java/dev/voicetutor/BetaImport.java) intenta recuperar el almacenamiento local antiguo mediante un WebView sin interfaz, sin red y sin puente Java. Las nuevas instalaciones y la interfaz no lo usan. Los retos antiguos conservan los puntos y el nuevo tercer reto de cada lección queda pendiente. Se vuelven a solicitar los términos y las conexiones en línea se activan de forma explícita.

La página de términos toma como referencia la [Ley 1581 de 2012](https://normograma.crcom.gov.co/crc/compilacion/docs/ley_1581_2012.htm), la [Ley 1480 de 2011](https://normograma.crcom.gov.co/crc/compilacion/docs/ley_1480_2011.htm) y la [Ley 527 de 1999](https://normograma.crcom.gov.co/crc/compilacion/docs/ley_0527_1999.htm). La beta está pensada para prueba personal. Antes de ofrecer un servicio que trate datos de terceros hacen falta los datos del responsable, un canal privado de atención y revisión jurídica.

## Compilar y verificar

Usa JDK 17, Android SDK 35 y Build Tools 35.0.0. En Windows sustituye `./gradlew` por `gradlew.bat`.

```sh
./gradlew clean assembleDebug testDebugUnitTest lintDebug assembleRelease
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Las pruebas de Robolectric generan imágenes en `app/build/reports/screens/`. Las pruebas de proveedores usan respuestas simuladas y no consumen cuota. Verifica en un teléfono la actualización, el sonido, el micrófono, las voces disponibles, los permisos y la cancelación durante una llamada real. La compilación de distribución requiere una firma privada de producción.
