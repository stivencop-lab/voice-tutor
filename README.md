# Voice Tutor para Android

Prototipo de tutor por voz en español. Pulsa **Hablar**, pregunta por cualquier tema y pulsa **Enviar**. La app muestra la transcripción y la explicación, y lee la respuesta con la voz elegida. Puedes continuar con otra pregunta o pulsar **Nuevo tema** para borrar el contexto local.

## Rutas de aprendizaje

En Android, pulsa **Explorar rutas de aprendizaje**. Puedes practicar sin configurar claves. Elige **Idiomas** (inglés, alemán o japonés), **SQL** o **Matemáticas**. Cada mapa tiene tres niveles de dos lecciones y cada lección propone dos retos. El primer reto ofrece opciones y el segundo permite mostrarlas si necesitas ayuda.

- Pulsa el micrófono y di la respuesta en el idioma de la ruta (en español para SQL y Matemáticas). También puedes escribir o tocar una opción. La corrección compara tu respuesta con las variantes previstas y ofrece pistas. No evalúa pronunciación ni ejecuta consultas SQL.
- Cada acierto nuevo suma 10 XP. El progreso se guarda en el almacenamiento local de la vista web. Repasar una lección no suma puntos duplicados. Borrar los datos de la app elimina el progreso.
- Las rutas usan la síntesis y el dictado del sistema. La disponibilidad de idiomas y el procesamiento en línea dependen de los servicios instalados. En **Ajustes** puedes regular la velocidad o desactivar la narración automática.
- En una lección, **Preguntar al tutor sobre esta lección** abre un nuevo tema en la conversación de Android. Al enviar una pregunta, el proveedor de chat recibe también la explicación y el reto. Este modo utiliza las claves configuradas abajo.

El archivo autónomo [learn.html](app/src/main/assets/learn.html) también se puede descargar y abrir en un navegador moderno. La demo web usa las voces del navegador y preguntas de ejemplo en **Conversar**. El acceso al dictado puede requerir HTTPS, permiso de micrófono y un navegador compatible. El progreso del navegador es independiente del de la app.

## Ejecutar

Necesitas Android Studio con JDK 17, Android SDK 35 y Build Tools 35.0.0. Abre la raíz del proyecto y ejecuta el módulo `app` en un dispositivo con micrófono, Internet y Android 8.1 (API 27) o posterior. También puedes compilar con el wrapper incluido.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

En Windows usa `gradlew.bat`. Las pruebas locales usan Robolectric y respuestas simuladas de los proveedores. No necesitan claves ni consumen cuota.

## Configurar en el teléfono

1. Abre **Ajustes**. Elige **Deepgram · Celeste** o **Gemini · Aoede**. Puedes cambiar la voz entre preguntas desde el botón inferior.
2. Introduce tu [clave de Deepgram](https://console.deepgram.com/). Se usa para transcribir con Nova-3 en español y también para sintetizar si eliges [Aura-2 Celeste](https://developers.deepgram.com/docs/tts-models).
3. Si eliges Gemini, añade tu [clave de Google AI Studio](https://aistudio.google.com/apikey). Se usa [Gemini 3.8 Flash TTS](https://ai.google.dev/gemini-api/docs/speech-generation) mediante Interactions con salida WAV. Consulta la [cuota gratuita y las tarifas](https://ai.google.dev/gemini-api/docs/pricing). La disponibilidad depende de tu cuenta y región. Deepgram y la IA de chat tienen sus propios precios.
4. Introduce la URL base HTTPS de un proveedor de confianza compatible con OpenAI, por ejemplo `https://api.openai.com/v1`, el ID del modelo y la clave de ese proveedor. La app añade `/chat/completions` y usa autenticación Bearer. El modelo debe admitir mensajes de sistema y devolver texto en `choices[0].message.content`.
5. Pulsa **Guardar**. Al tocar **Hablar**, autoriza el micrófono. La grabación se envía al pulsar **Enviar** o al llegar a 60 segundos. Salir de la pantalla detiene el turno. Cancelar no revierte solicitudes ya enviadas.

## Privacidad y alcance

Esta versión es para uso personal con claves propias. Las claves se cifran con AES-GCM usando Android Keystore y se pueden eliminar desde **Ajustes → Borrar claves**. Nunca añadas claves al repositorio o al APK. Para distribuir una app con credenciales compartidas, usa un servidor que gestione la autenticación y las cuotas.

El audio se graba temporalmente en la caché privada y se elimina al terminar la grabación. Deepgram recibe el audio, el proveedor de chat recibe la pregunta y hasta seis intercambios anteriores, y el servicio de voz elegido recibe el texto de la respuesta. La conversación se mantiene en memoria mientras exista la actividad. Las políticas de conservación de los proveedores se aplican por separado.

El tutor pide explicaciones cortas. Si la voz falla o la respuesta supera 1800 caracteres, el texto queda visible. La conversación libre funciona por turnos.

## Prueba manual

- Entra sin claves en **Idiomas → Inglés → Saludos**. Comprueba que el resto de las lecciones está bloqueado. Responde «Good morning» y luego «Good night». Verifica que se suman 20 XP y se desbloquea **Presentaciones**.
- Vuelve a entrar y repasa **Saludos**. Verifica que sigues con 20 XP. Al cambiar a SQL, comprueba que el progreso empieza en cero y que puedes pedir pistas.
- Desde el primer reto de SQL, pulsa **Preguntar al tutor sobre esta lección** y comprueba que se muestra la explicación de SELECT antes de grabar la pregunta.

- Elige Deepgram sin clave de Gemini. Pregunta «¿Por qué el cielo es azul?» y comprueba la transcripción, el texto y la voz de Celeste.
- Cambia a Gemini con su clave y pregunta «¿Y por qué se ve naranja al atardecer?». Comprueba que conserva el contexto y que habla Aoede.
- Prueba **Detener**, **Nuevo tema**, la denegación del permiso de micrófono y una clave de voz sin permisos. Verifica que puedas volver a preguntar.
