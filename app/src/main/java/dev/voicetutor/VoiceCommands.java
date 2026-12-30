package dev.voicetutor;

/** Match the entire utterance. A question mentioning a command stays a question. */
enum VoiceCommands {
    NEXT, BACK, REPEAT, SLOWER, FASTER, IDEA, STEPS, EXAMPLE, CHALLENGE, DETAIL,
    BOARD, NEXT_LESSON, LIVE, HELP, RETURN, STOP, QUESTION;

    private static String phrase(String raw) {
        return Course.clean(raw).replaceFirst("^(?:(?:oye )?milo |por favor )+", "")
            .replaceFirst("(?: por favor| milo)+$", "");
    }

    static VoiceCommands parse(String raw) {
        return switch (phrase(raw)) {
            case "siga", "sigue", "seguir", "continua", "continue", "continuar", "avanza",
                 "siguiente", "siguiente parte", "adelante" -> NEXT;
            case "vuelve", "anterior", "atras", "parte anterior", "retrocede" -> BACK;
            case "repite", "repita", "repetir", "repite eso", "otra vez", "de nuevo",
                 "retomar", "escuchar", "vuelve a leer" -> REPEAT;
            case "mas despacio", "mas lento", "habla mas despacio", "habla mas lento",
                 "mas despacio porfa", "baja la velocidad" -> SLOWER;
            case "mas rapido", "habla mas rapido", "sube la velocidad" -> FASTER;
            case "idea", "idea central", "resumen", "resumelo", "al inicio", "desde el inicio" -> IDEA;
            case "pasos", "paso a paso", "dime los pasos", "explicame paso a paso" -> STEPS;
            case "ejemplo", "un ejemplo", "dame un ejemplo", "deme un ejemplo", "ponme un ejemplo",
                 "muestrame un ejemplo", "ver ejemplo" -> EXAMPLE;
            case "reto", "evidencia", "ver reto" -> CHALLENGE;
            case "mas", "mas detalle", "mas detalles", "profundizar", "profundiza", "profundice",
                 "explicame mas", "amplia", "quiero saber mas", "explicacion detallada",
                 "mas a fondo", "aun mas", "aun mas detallada", "explicacion mas detallada",
                 "explicame a fondo" -> DETAIL;
            case "tablero", "ir al tablero", "abrir tablero", "practicar", "practiquemos",
                 "quiero practicar", "ponme a prueba", "actividades", "ir a practicar" -> BOARD;
            case "siguiente leccion", "siguiente numeral", "otro numeral" -> NEXT_LESSON;
            case "voz en vivo", "modo en vivo", "hablar en vivo", "conversar", "conversar en vivo",
                 "iniciar voz en vivo", "charlar" -> LIVE;
            case "ayuda", "guia de voz", "como funciona", "que puedo decir", "comandos" -> HELP;
            case "volver a la leccion", "vuelve a la leccion", "regresa a la leccion",
                 "volver al tablero", "regresar al tablero", "volver a la practica", "volver" -> RETURN;
            case "pausa", "pausar", "parar", "detente", "silencio", "salir", "terminar",
                 "salir de voz en vivo", "detener voz en vivo", "chao", "hasta luego" -> STOP;
            default -> QUESTION;
        };
    }

    static int choice(String raw) {
        return switch (phrase(raw).replaceFirst("^(?:elijo |escojo |me quedo con )?(?:la )?(?:opcion )?", "")) {
            case "uno", "una", "1", "primera", "primera opcion" -> 1;
            case "dos", "2", "segunda", "segunda opcion" -> 2;
            default -> 0;
        };
    }
}
