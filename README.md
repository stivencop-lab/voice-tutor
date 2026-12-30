# Voice Tutor ISO · Android

Curso en español para estudiar ISO/IEC 27001:2022 y su adopción colombiana con Milo. Funciona desde Android 8.1. Esta edición usa el identificador `dev.voicetutor.iso` y se instala junto a la aplicación general. Tus datos de la otra aplicación quedan separados.

## Para empezar

1. Revisa los términos y pulsa **Empezar el curso**. El apodo es opcional.
2. Selecciona **Comenzar en 0.1** o busca por tema o código en **Ruta**. Escribe **8.2** para estudiar la evaluación de riesgos durante la operación, o **A.8.2** para consultar accesos privilegiados.
3. Cada lección avanza en cuatro partes limpias (**Idea**, **Pasos**, **Ejemplo** y **Reto**) sin sobrecargar la pantalla. En **Idea** puedes avanzar en tres niveles progresivos: **Resumen**, **Explicación detallada** y **Explicación aún más detallada** (con matices, páginas de ICONTEC/ISO, punto relacionado y botón para profundizar en vivo con Milo). Pulsa **Escuchar** para oír la parte visible (con las narraciones de Gloria incluidas sin conexión ni clave, o Android como respaldo), **Hablar** para comandos rápidos («siga», «repita», «más despacio», «dame un ejemplo», «profundiza», «practicar») o **Voz en vivo** para activar la conversación turno a turno (con interrupción al toque y salida con «salir»). Consulta **Guía de voz** para probar los comandos y ajustar el ritmo o la lectura continua.
4. Abre **Tablero de respuestas**. En **Concepto** elige o dicta («opción uno» / «opción dos») una respuesta, revisa el motivo o pulsa **Hablar sobre esta respuesta** para conversarlo con Milo. En **Evidencia** escoge la muestra más pertinente. En **Caso** escribe o dicta una propuesta, compárala con la guía y evalúa tu respuesta. Puedes pedir al tutor una revisión adicional si configuraste tu IA.
5. Consulta **Tablero** para ver avances, aciertos al primer intento y casos autoevaluados. Abre un módulo para revisar cada respuesta o filtra las fichas que necesitan refuerzo.

El curso tiene 14 módulos, 146 fichas y 438 actividades. De ellas, 292 son de opción múltiple y 146 son casos abiertos con autoevaluación. El indicador de aciertos usa solo las preguntas cerradas intentadas y conserva el primer intento. Una ficha se completa con los dos aciertos y el caso marcado como resuelto. Si cambias el texto del caso, debes evaluarlo otra vez. Las respuestas se guardan por dispositivo.

## Temario y fuentes

| Bloque | Contenido |
| --- | --- |
| 0.1, 0.2 y 1 a 3 | Fundamentos, alcance de la norma, referencias y vocabulario |
| 4 y 5 | Contexto, alcance del sistema, política y responsabilidades |
| 6 y 7 | Evaluación y tratamiento de riesgos, declaración de aplicabilidad, objetivos, cambios y apoyo |
| 8 a 10 | Operación, medición, auditoría, revisión por la dirección, mejora y acción correctiva |
| Anexo A | Introducción, panorama de cuatro grupos y 93 fichas individuales. Hay 37 controles organizacionales, 8 de personas, 14 físicos y 34 tecnológicos |
| Cierre | Anexo B informativo de la edición colombiana y orientación bibliográfica |

La [guía del curso](app/src/main/assets/iso27001.txt) usa explicaciones originales y situaciones ficticias. Los pasos, casos, porcentajes y ejemplos de evidencia ilustran formas de aplicación. Para determinar los requisitos consulta tu ejemplar autorizado. Es un apoyo independiente para estudiar la edición de 2022, sin incorporar enmiendas posteriores ni otorgar certificación.

Las páginas cuentan desde la portada de los archivos de estudio. La primera referencia corresponde al PDF de ICONTEC de 27 páginas y la segunda al de ISO de 26 páginas. Pueden variar en otras copias. En la tabla del anexo se usa el prefijo A para distinguir los controles de los numerales del cuerpo de la norma. Para entender la selección de controles revisa el numeral 6.1.3.

Fuentes de consulta complementaria

- [ISO/IEC 27001:2022](https://www.iso.org/standard/27001)
- [ISO/IEC 27002:2022](https://www.iso.org/standard/75652.html)
- [Nota de prácticas de auditoría sobre el Anexo A](https://committee.iso.org/files/live/sites/jtc1sc27/files/resources/ISO-IECJTC1-SC27-WG1_N3297_Auditing%20Practices%20Note%20-%20Annex%20A.pdf)

## Hablar, escuchar y hacer preguntas

La lectura usa por defecto una voz en español del teléfono, con preferencia por voces instaladas y por Colombia. Si falta una voz, instala los datos de español en la configuración de síntesis de Android. El dictado depende del servicio de reconocimiento disponible. El sistema puede necesitar Internet.

**Tutor** permite buscar explicaciones y ejemplos de las fichas sin claves y mantener conversaciones contextualizadas sobre cada lección o actividad del tablero. Para conversación generativa, abre **Ajustes → Conexiones y claves**, escribe la URL HTTPS de tu servicio compatible con OpenAI (admite base `/v1` o ruta completa `/chat/completions`), el identificador del modelo y su clave. Puedes verificar la configuración con **Probar conexión IA** y probar preguntas como «Compara los numerales 6.1.2 y 8.2». Si el servidor falla, la pregunta permanece disponible para reintentar.

Las 146 lecciones y la guía de voz pueden empaquetarse con grabaciones fijas de Gloria (`aura-2-gloria-es`) para reproducirse sin conexión ni clave. Para respuestas nuevas del tutor y prácticas en vivo, puedes elegir voces externas de [Deepgram](https://developers.deepgram.com/docs/tts-models) (Gloria, Celeste o Luciano) o Gemini (Aoede) con tu propia clave API, o mantener la voz del teléfono. Si fallan las voces externas, la app continúa con el motor de Android. El botón **Probar voz** permite comprobar la configuración.

Al pulsar **Preguntar por voz** se envía la pregunta reconocida al terminar. Si añades tu clave de Deepgram, puedes activar en **Ajustes** la transcripción con Deepgram Nova-3 para el chat (envía el audio al pulsar **Enviar audio** o al llegar a 60 segundos). En lecciones y tablero, Android reconoce comandos y dictado localmente. El permiso de micrófono se pide al hablar.

La IA recibe la pregunta, hasta seis intercambios y hasta tres fichas relacionadas. Al consultar desde el tablero también recibe el ejercicio y su guía. Las fichas se seleccionan mediante búsqueda local por código, tema y palabras clave. Los enlaces mostrados corresponden al contexto y no validan por sí solos lo que dice el modelo. Comprueba los requisitos en la norma.

## Privacidad y uso en capacitación

Usa únicamente situaciones ficticias. Evita datos de pacientes, credenciales y documentos internos en el chat y los ejercicios. El perfil y el tablero permanecen en el dispositivo. El historial del tutor permanece en memoria. **Nuevo tema** lo limpia. Las claves son temporales por defecto. Si decides guardarlas se cifran con Android Keystore. Los proveedores pueden cobrar por uso. Revisa los [términos](app/src/main/assets/terminos.txt). Para un despliegue colectivo, administra el acceso al modelo mediante un servidor de tu organización con credenciales individuales. No distribuyas una clave común dentro del APK.

## Desarrollo y verificación

Para mantener las fichas, cada encabezado empieza con `@` y contiene código de módulo, título y descripción. Cada fila de contenido tiene 18 campos separados por barras verticales. En orden son código, página ICONTEC, página ISO, título, explicación, ejemplo, evidencia, pregunta, respuesta válida, distractor, tres pasos, caso, respuesta de referencia, idea central, matiz clave (`Fíjate en esto`) y punto relacionado. Conserva los códigos para mantener el progreso asociado.

Para sintetizar localmente los 736 audios de Gloria y empaquetarlos sin incluir ninguna clave API en el repositorio ni en la APK:

```sh
bash tools/guiones.sh
python3 tools/narrar.py plan
DEEPGRAM_API_KEY="tu_clave_temporal" python3 tools/narrar.py record
python3 tools/narrar.py package
./gradlew clean assembleDebug testDebugUnitTest lintDebug
python3 tools/narrar.py verify
```

Compila con JDK 17+, Android SDK 35 y Build Tools 35.0.0. En Windows usa `gradlew.bat`.

```sh
./gradlew clean assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Las pruebas usan Robolectric y respuestas simuladas de proveedores. Generan capturas en `app/build/reports/screens/`. Verifica micrófono, altavoz, voces instaladas, permisos y cuotas en el equipo de destino. Las versiones de prueba de diferentes compilaciones pueden llevar firmas de depuración distintas. Para actualizaciones continuas usa una firma de distribución estable y privada.
