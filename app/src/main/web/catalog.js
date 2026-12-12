const CATALOG = {
  en: {
    name: 'Inglés',
    cat: 'lang',
    lang: 'en-US',
    tag: 'EN',
    desc: 'Viajes, conversaciones y trabajo.',
    levels: [
      { code: 'A1', name: 'Fundamentos' },
      { code: 'A1+', name: 'Vida diaria' },
      { code: 'A2', name: 'Viajes y ciudad' },
      { code: 'B1', name: 'Conversación fluida' },
      { code: 'B1+', name: 'Trabajo y reuniones' },
      { code: 'B2', name: 'Expresión avanzada' },
    ],
    units: [
      // Nivel 1: A1
      {
        title: 'Saludos y cortesía',
        info: 'Por la mañana saluda con “Good morning”. Al despedirte antes de dormir usa “Good night”. Para agradecer di “Thank you”.',
        vocab: ['Good morning', 'Good night', 'Thank you', 'Excuse me'],
        example: 'Good morning! Thank you for your help.',
        tasks: [
          {
            prompt: '¿Qué dices al llegar por la mañana?',
            answers: ['Good morning'],
            options: ['Goodbye', 'Good night', 'Good morning'],
          },
          {
            prompt: '¿Qué dices antes de ir a dormir?',
            answers: ['Good night', 'goodnight'],
            options: ['Good afternoon', 'Good night', 'Good morning'],
          },
        ],
      },
      {
        title: 'Presentaciones y To Be',
        info: 'Para presentarte usa “My name is” o “I am”. Para preguntar el nombre de alguien empieza con “What is your name?”.',
        vocab: ['My name is', 'I am from', 'What is your name?', 'Nice to meet you'],
        example: 'Hi, my name is Clara. Nice to meet you!',
        tasks: [
          { prompt: 'Completa «My name ___ Ana».', answers: ['is'], options: ['are', 'am', 'is'] },
          { prompt: 'Completa «___ is your name?»', answers: ['What'], options: ['When', 'Where', 'What'] },
        ],
      },
      // Nivel 2: A1+
      {
        title: 'En el café y pedidos',
        info: '“I would like” es la forma amable de pedir algo. Añade “please” al final y pregunta el precio con “How much is it?”.',
        vocab: ['I would like', 'Please', 'A cup of coffee', 'How much is it?'],
        example: 'I would like a green tea, please.',
        tasks: [
          {
            prompt: 'Completa «I ___ like a coffee, please».',
            answers: ['would'],
            options: ['have', 'would', 'will'],
          },
          {
            prompt: '¿Cómo preguntas el precio?',
            answers: ['How much is it', 'How much is it?'],
            options: ['How many is it?', 'How much is it?', 'Where is it?'],
          },
        ],
      },
      {
        title: 'Rutinas y horas del día',
        info: 'Para hábitos diarios usa el presente simple: “I wake up at seven”. Con “he/she” añade -s al verbo: “She works”.',
        vocab: ['Wake up', 'Have breakfast', 'Every day', 'At seven o’clock'],
        example: 'I wake up at seven and have breakfast.',
        tasks: [
          {
            prompt: 'Completa «She ___ in a hospital».',
            answers: ['works'],
            options: ['work', 'works', 'working'],
          },
          {
            prompt: '¿Qué preposición va antes de una hora: «___ 8:00»?',
            answers: ['at'],
            options: ['in', 'on', 'at'],
          },
        ],
      },
      // Nivel 3: A2
      {
        title: 'Cómo llegar y direcciones',
        info: 'Usa “Where is” para ubicar un sitio. Para indicar giro a la izquierda di “turn left”, y recto “go straight”.',
        vocab: ['Where is', 'Turn left', 'Turn right', 'Go straight'],
        example: 'Go straight and turn left at the corner.',
        tasks: [
          {
            prompt: 'Completa «___ is the train station?»',
            answers: ['Where'],
            options: ['Who', 'How', 'Where'],
          },
          {
            prompt: '¿Cómo dices «gira a la izquierda»?',
            answers: ['Turn left'],
            options: ['Turn right', 'Turn left', 'Go back'],
          },
        ],
      },
      {
        title: 'Aeropuerto y hotel',
        info: 'En el aeropuerto muestra tu “boarding pass” en la puerta (“gate”). En el hotel pide tu reserva con “I have a reservation”.',
        vocab: ['Boarding pass', 'Departure gate', 'I have a reservation', 'Check-in'],
        example: 'Hello, I have a reservation under Sofia.',
        tasks: [
          {
            prompt: '¿Cómo se dice «tarjeta de embarque»?',
            answers: ['Boarding pass'],
            options: ['Boarding pass', 'Room key', 'Luggage tag'],
          },
          {
            prompt: 'Completa «I have a ___ for two nights».',
            answers: ['reservation'],
            options: ['destination', 'reservation', 'vacation'],
          },
        ],
      },
      // Nivel 4: B1
      {
        title: 'Anécdotas de viaje',
        info: '“Yesterday” significa ayer. El pasado de “go” es irregular: “went”. Para preguntar en pasado usa el auxiliar “Did”.',
        vocab: ['Yesterday', 'Went', 'Did you enjoy', 'Last week'],
        example: 'I went to Lisbon last week and loved it.',
        tasks: [
          {
            prompt: 'Completa «I ___ to Rome yesterday».',
            answers: ['went'],
            options: ['go', 'going', 'went'],
          },
          {
            prompt: 'Habláis de ayer. Completa «___ you visit the museum?»',
            answers: ['Did'],
            options: ['Do', 'Did', 'Were'],
          },
        ],
      },
      {
        title: 'Planes y promesas',
        info: 'Usa “be going to” para planes ya decididos: “I am going to study”. Usa “will” para decisiones espontáneas o promesas.',
        vocab: ['Going to', 'Next month', 'I will call you', 'Looking forward'],
        example: 'We are going to fly to Madrid next month.',
        tasks: [
          {
            prompt: 'Completa «We ___ going to travel in July».',
            answers: ['are'],
            options: ['am', 'is', 'are'],
          },
          {
            prompt: 'Prometes ayudar ahora. Completa «I ___ help you».',
            answers: ['will'],
            options: ['will', 'am', 'did'],
          },
        ],
      },
      // Nivel 5: B1+
      {
        title: 'Entrevista laboral',
        info: 'Para hablar de experiencia usa Present Perfect: “I have worked”. Destaca logros con verbos como “led” (lideré) o “improved” (mejoré).',
        vocab: ['I have worked', 'Strengths', 'Team player', 'Problem solving'],
        example: 'I have worked in product design for four years.',
        tasks: [
          {
            prompt: 'Completa «I ___ worked here for three years».',
            answers: ['have'],
            options: ['am', 'have', 'was'],
          },
          {
            prompt: '¿Qué significa «strengths» en una entrevista?',
            answers: ['fortalezas', 'puntos fuertes'],
            options: ['Fortalezas', 'Horarios', 'Vacaciones'],
          },
        ],
      },
      {
        title: 'Correos y reuniones',
        info: 'En reuniones profesionales usa “Could we schedule a call?” para agendar y “Let’s follow up” para dar seguimiento.',
        vocab: ['Schedule a meeting', 'Follow up', 'Deadline', 'Attached file'],
        example: 'Could we schedule a quick call to follow up?',
        tasks: [
          {
            prompt: '¿Qué palabra significa «fecha límite»?',
            answers: ['Deadline'],
            options: ['Outline', 'Deadline', 'Headline'],
          },
          {
            prompt: 'Completa «Please find the report ___» (adjunto).',
            answers: ['attached'],
            options: ['attached', 'attended', 'attracted'],
          },
        ],
      },
      // Nivel 6: B2
      {
        title: 'Phrasal Verbs esenciales',
        info: 'Los phrasal verbs combinan verbo + partícula con nuevo sentido: “figure out” (descubrir/resolver), “put off” (posponer), “bring up” (mencionar).',
        vocab: ['Figure out', 'Put off', 'Bring up', 'Run out of'],
        example: 'Don’t put off the decision; we can figure it out today.',
        tasks: [
          {
            prompt: '¿Qué phrasal verb significa «posponer»?',
            answers: ['put off'],
            options: ['put off', 'turn on', 'give in'],
          },
          {
            prompt: 'Completa «We need to ___ out a solution».',
            answers: ['figure'],
            options: ['figure', 'make', 'do'],
          },
        ],
      },
      {
        title: 'Condicionales e Idioms',
        info: 'El segundo condicional expresa hipótesis: “If I had time, I would travel”. “Break the ice” significa romper el hielo en una charla.',
        vocab: ['If I were you', 'Break the ice', 'On the same page', 'Piece of cake'],
        example: 'If I were you, I would take the opportunity.',
        tasks: [
          {
            prompt: 'Completa «If I ___ you, I would accept».',
            answers: ['were'],
            options: ['am', 'were', 'be'],
          },
          {
            prompt: '¿Qué significa «on the same page»?',
            answers: ['de acuerdo', 'en sintonía', 'estar de acuerdo'],
            options: ['Estar de acuerdo', 'Leer un libro', 'Llegar tarde'],
          },
        ],
      },
    ],
  },

  de: {
    name: 'Alemán',
    cat: 'lang',
    lang: 'de-DE',
    tag: 'DE',
    desc: 'Saludos, casos básicos y viajes por Alemania.',
    levels: [
      { code: 'A1', name: 'Fundamentos' },
      { code: 'A1+', name: 'En práctica' },
      { code: 'A2', name: 'Desafío' },
    ],
    units: [
      {
        title: 'Saludos',
        info: '“Guten Morgen” es buenos días. Para despedirte informalmente usa “Tschüss”.',
        vocab: ['Guten Morgen', 'Hallo', 'Tschüss', 'Danke'],
        example: 'Guten Morgen! Wie geht es dir?',
        tasks: [
          {
            prompt: '¿Cómo saludas por la mañana?',
            answers: ['Guten Morgen'],
            options: ['Gute Nacht', 'Tschüss', 'Guten Morgen'],
          },
          {
            prompt: '¿Cómo te despides entre amigos?',
            answers: ['Tschüss', 'tschuess'],
            options: ['Tschüss', 'Danke', 'Hallo'],
          },
        ],
      },
      {
        title: 'Tu nombre',
        info: '“Ich heiße” significa me llamo. Para preguntar el nombre di “Wie heißt du?”.',
        vocab: ['Ich heiße', 'Wie heißt du?', 'Freut mich'],
        example: 'Hallo, ich heiße Lukas.',
        tasks: [
          {
            prompt: 'Completa «Ich ___ Mia».',
            answers: ['heiße', 'heisse'],
            options: ['heißt', 'heißen', 'heiße'],
          },
          { prompt: 'Completa «___ heißt du?»', answers: ['Wie'], options: ['Wie', 'Was', 'Wo'] },
        ],
      },
      {
        title: 'Una bebida',
        info: '“Wasser” es agua y “Milch” es leche. Añade “bitte” para pedir con cortesía.',
        vocab: ['Wasser', 'Kaffee', 'Bitte', 'Danke'],
        example: 'Ein Wasser, bitte!',
        tasks: [
          { prompt: '¿Cómo pides agua?', answers: ['Wasser'], options: ['Tee', 'Wasser', 'Milch'] },
          { prompt: '¿Cómo dices «por favor»?', answers: ['Bitte'], options: ['Danke', 'Hallo', 'Bitte'] },
        ],
      },
      {
        title: 'Orientación',
        info: '“Wo” pregunta por un lugar. “Links” es izquierda y “rechts” es derecha.',
        vocab: ['Wo ist', 'Bahnhof', 'Links', 'Rechts'],
        example: 'Wo ist der Bahnhof? Gehen Sie links.',
        tasks: [
          { prompt: 'Completa «___ ist der Bahnhof?»', answers: ['Wo'], options: ['Wie', 'Wo', 'Wann'] },
          {
            prompt: '¿Qué palabra indica izquierda?',
            answers: ['Links'],
            options: ['Rechts', 'Geradeaus', 'Links'],
          },
        ],
      },
      {
        title: 'En el mercado',
        info: '“Apfel” es masculino: como objeto directo “ein” cambia a “einen”. El neutro “Brot” mantiene “ein”.',
        vocab: ['Einen Apfel', 'Ein Brot', 'Ich kaufe'],
        example: 'Ich kaufe einen Apfel und ein Brot.',
        tasks: [
          { prompt: 'Completa «Ich kaufe ___ Apfel».', answers: ['einen'], options: ['eine', 'einen', 'ein'] },
          { prompt: 'Completa «Ich kaufe ___ Brot».', answers: ['ein'], options: ['einen', 'eine', 'ein'] },
        ],
      },
      {
        title: 'Contar un viaje',
        info: 'Para desplazamientos en pasado usa “sein” (“ich bin”) + participio “gefahren”.',
        vocab: ['Ich bin', 'Nach Berlin', 'Gefahren'],
        example: 'Ich bin gestern nach Berlin gefahren.',
        tasks: [
          {
            prompt: 'Completa «Ich ___ nach Berlin gefahren».',
            answers: ['bin'],
            options: ['bist', 'bin', 'habe'],
          },
          {
            prompt: 'Completa «Ich bin nach Bonn ___».',
            answers: ['gefahren'],
            options: ['fahre', 'fahren', 'gefahren'],
          },
        ],
      },
    ],
  },

  ja: {
    name: 'Japonés',
    cat: 'lang',
    lang: 'ja-JP',
    tag: '日',
    desc: 'Expresiones cotidianas, cortesía y estructura básica.',
    levels: [
      { code: 'N1', name: 'Fundamentos' },
      { code: 'N2', name: 'En práctica' },
      { code: 'N3', name: 'Desafío' },
    ],
    units: [
      {
        title: 'Saludos',
        info: 'Durante el día di こんにちは (konnichiwa). Por la noche al llegar usa こんばんは (konbanwa).',
        vocab: ['こんにちは', 'こんばんは', 'おはよう'],
        example: 'こんにちは。げんきですか。',
        tasks: [
          {
            prompt: '¿Cómo saludas durante el día?',
            answers: ['こんにちは', 'konnichiwa'],
            options: ['こんばんは', 'こんにちは', 'さようなら'],
          },
          {
            prompt: '¿Cómo saludas por la noche?',
            answers: ['こんばんは', 'konbanwa'],
            options: ['おはよう', 'こんにちは', 'こんばんは'],
          },
        ],
      },
      {
        title: 'Cortesía',
        info: 'Para dar las gracias di ありがとう (arigatou). Para decir disculpe usa すみません (sumimasen).',
        vocab: ['ありがとう', 'すみません', 'はい'],
        example: 'すみません、ありがとう。',
        tasks: [
          {
            prompt: '¿Cómo das las gracias?',
            answers: ['ありがとう', 'arigatou', 'arigato'],
            options: ['ありがとう', 'すみません', 'はい'],
          },
          {
            prompt: '¿Cómo dices «disculpe»?',
            answers: ['すみません', 'sumimasen'],
            options: ['ありがとう', 'いいえ', 'すみません'],
          },
        ],
      },
      {
        title: 'Contar',
        info: 'Uno es いち (ichi), dos es に (ni) y tres es さん (san).',
        vocab: ['いち (1)', 'に (2)', 'さん (3)'],
        example: 'いち、に、さん。',
        tasks: [
          { prompt: '¿Cómo dices dos?', answers: ['に', 'ni', '2'], options: ['いち', 'に', 'さん'] },
          { prompt: '¿Cómo dices tres?', answers: ['さん', 'san', '3'], options: ['いち', 'さん', 'に'] },
        ],
      },
      {
        title: 'Restaurante',
        info: 'Agua es みず (mizu). Para pedir algo usa el objeto + を + ください (kudasai).',
        vocab: ['みず', 'ください', 'おちゃ'],
        example: 'みずをください。',
        tasks: [
          { prompt: '¿Cómo dices «agua»?', answers: ['みず', 'mizu'], options: ['みず', 'おちゃ', 'パン'] },
          {
            prompt: 'Completa «みずを ___».',
            answers: ['ください', 'kudasai'],
            options: ['ください', 'みず', 'はい'],
          },
        ],
      },
      {
        title: 'Pedir direcciones',
        info: 'どこ (doko) significa dónde. Estación es えき (eki).',
        vocab: ['どこ', 'えき', 'ですか'],
        example: 'えきはどこですか。',
        tasks: [
          {
            prompt: 'Completa «えきは ___ ですか».',
            answers: ['どこ', 'doko'],
            options: ['どこ', 'だれ', 'いつ'],
          },
          { prompt: '¿Cómo dices «estación»?', answers: ['えき', 'eki'], options: ['えき', 'みず', 'いえ'] },
        ],
      },
      {
        title: 'Hablar del ayer',
        info: 'El pasado formal cambia ます a ました (mashita). Ayer es きのう (kinou).',
        vocab: ['ました', 'きのう', 'たべました'],
        example: 'きのう、パンをたべました。',
        tasks: [
          {
            prompt: 'Completa «Comí» con «たべ___».',
            answers: ['ました', 'mashita'],
            options: ['ます', 'ません', 'ました'],
          },
          {
            prompt: '¿Cómo dices «ayer»?',
            answers: ['きのう', 'kinou'],
            options: ['きょう', 'きのう', 'あした'],
          },
        ],
      },
    ],
  },

  fr: {
    name: 'Francés',
    cat: 'lang',
    lang: 'fr-FR',
    tag: 'FR',
    desc: 'Conversación cotidiana, panadería y viajes por Francia.',
    levels: [
      { code: 'A1', name: 'Fundamentos' },
      { code: 'A1+', name: 'En práctica' },
      { code: 'A2', name: 'Desafío' },
    ],
    units: [
      {
        title: 'Saludos',
        info: 'Durante el día saluda con “Bonjour”. Por la tarde-noche usa “Bonsoir” y para agradecer di “Merci”.',
        vocab: ['Bonjour', 'Bonsoir', 'Merci', 'Au revoir'],
        example: 'Bonjour ! Comment ça va ?',
        tasks: [
          {
            prompt: '¿Cómo saludas durante el día en francés?',
            answers: ['Bonjour'],
            options: ['Bonsoir', 'Bonjour', 'Merci'],
          },
          { prompt: '¿Cómo dices «gracias»?', answers: ['Merci'], options: ['Merci', 'Salut', 'Pardon'] },
        ],
      },
      {
        title: 'Presentación',
        info: 'Usa “Je m’appelle” para decir tu nombre y “J’habite à” para indicar tu ciudad.',
        vocab: ['Je m’appelle', 'J’habite à', 'Enchanté'],
        example: 'Bonjour, je m’appelle Camille.',
        tasks: [
          {
            prompt: 'Completa «Je ___ Paul».',
            answers: ["m'appelle", 'm’appelle'],
            options: ["m'appelle", 'suis', 'vais'],
          },
          {
            prompt: '¿Cómo dices «Encantado»?',
            answers: ['Enchanté', 'Enchante'],
            options: ['Enchanté', 'Merci', 'Bonjour'],
          },
        ],
      },
      {
        title: 'Boulangerie',
        info: 'Para pedir con cortesía usa “Je voudrais” (quisiera) seguido de “s’il vous plaît”.',
        vocab: ['Je voudrais', 'Un croissant', "S'il vous plaît"],
        example: "Je voudrais un croissant, s'il vous plaît.",
        tasks: [
          {
            prompt: 'Completa «Je ___ une baguette».',
            answers: ['voudrais'],
            options: ['voudrais', 'suis', 'mange'],
          },
          {
            prompt: '¿Cómo dices «por favor» formalmente?',
            answers: ["S'il vous plaît", 'Sil vous plait'],
            options: ['Merci beaucoup', "S'il vous plaît", 'Au revoir'],
          },
        ],
      },
      {
        title: 'En la ciudad',
        info: '“Où est” significa dónde está. “À gauche” es a la izquierda y “à droite” a la derecha.',
        vocab: ['Où est', 'À gauche', 'À droite', 'Le métro'],
        example: 'Où est la station de métro ?',
        tasks: [
          { prompt: 'Completa «___ est le musée ?»', answers: ['Où', 'Ou'], options: ['Qui', 'Où', 'Quand'] },
          {
            prompt: '¿Cómo dices «a la derecha»?',
            answers: ['À droite', 'A droite'],
            options: ['À gauche', 'À droite', 'Tout droit'],
          },
        ],
      },
      {
        title: 'Passé composé',
        info: 'El pasado más usado combina “j’ai” + participio. Por ejemplo: “J’ai visité Paris”.',
        vocab: ["J'ai visité", "J'ai mangé", 'Hier'],
        example: "Hier, j'ai visité le Louvre.",
        tasks: [
          {
            prompt: 'Completa «J’ai ___ le musée».',
            answers: ['visité', 'visite'],
            options: ['visiter', 'visité', 'visite'],
          },
          {
            prompt: '¿Cómo se dice «ayer» en francés?',
            answers: ['Hier'],
            options: ['Demain', 'Hier', 'Aujourd’hui'],
          },
        ],
      },
      {
        title: 'Planes próximos',
        info: 'El futuro próximo usa “aller” + infinitivo: “Je vais voyager” (voy a viajar).',
        vocab: ['Je vais', 'Voyager', 'Demain'],
        example: 'Demain, je vais prendre le train.',
        tasks: [
          { prompt: 'Completa «Je ___ étudier demain».', answers: ['vais'], options: ['suis', 'ai', 'vais'] },
          { prompt: '¿Cómo se dice «mañana»?', answers: ['Demain'], options: ['Hier', 'Demain', 'Soir'] },
        ],
      },
    ],
  },

  pt: {
    name: 'Portugués',
    cat: 'lang',
    lang: 'pt-BR',
    tag: 'PT',
    desc: 'Portugués brasileño natural para viajes y trabajo.',
    levels: [
      { code: 'A1', name: 'Fundamentos' },
      { code: 'A1+', name: 'En práctica' },
      { code: 'A2', name: 'Desafío' },
    ],
    units: [
      {
        title: 'Saudações',
        info: '“Bom dia” es buenos días y “Tudo bem?” significa ¿todo bien?. Para agradecer di “Obrigado” o “Obrigada”.',
        vocab: ['Bom dia', 'Tudo bem?', 'Obrigado', 'Tchau'],
        example: 'Olá, bom dia! Tudo bem?',
        tasks: [
          {
            prompt: '¿Cómo preguntas «¿Todo bien?»?',
            answers: ['Tudo bem', 'Tudo bem?'],
            options: ['Boa noite', 'Tudo bem?', 'Por favor'],
          },
          {
            prompt: '¿Cómo dices «buenos días»?',
            answers: ['Bom dia'],
            options: ['Bom dia', 'Boa tarde', 'Tchau'],
          },
        ],
      },
      {
        title: 'Apresentação',
        info: 'Usa “Meu nome é” para presentarte y “Prazer em conhecer” para decir mucho gusto.',
        vocab: ['Meu nome é', 'Eu sou de', 'Prazer'],
        example: 'Meu nome é Lucas, prazer!',
        tasks: [
          { prompt: 'Completa «Meu ___ é Sofia».', answers: ['nome'], options: ['nome', 'ano', 'dia'] },
          {
            prompt: '¿Qué significa «Prazer»?',
            answers: ['mucho gusto', 'placer'],
            options: ['Mucho gusto', 'Hasta luego', 'Perdón'],
          },
        ],
      },
      {
        title: 'Restaurante',
        info: 'Para pedir usa “Eu gostaria de” o “Quero”. La cuenta se pide con “A conta, por favor”.',
        vocab: ['Eu gostaria de', 'Água', 'A conta, por favor'],
        example: 'Eu gostaria de um suco, por favor.',
        tasks: [
          {
            prompt: '¿Cómo pides «la cuenta»?',
            answers: ['A conta'],
            options: ['O menu', 'A conta', 'A mesa'],
          },
          {
            prompt: 'Completa «Eu ___ de um café».',
            answers: ['gostaria'],
            options: ['gostaria', 'tenho', 'estou'],
          },
        ],
      },
      {
        title: 'Direções',
        info: '“Onde fica” pregunta dónde queda un lugar. “Esquerda” es izquierda y “direita” derecha.',
        vocab: ['Onde fica', 'Esquerda', 'Direita'],
        example: 'Onde fica a praia mais próxima?',
        tasks: [
          { prompt: 'Completa «___ fica o hotel?»', answers: ['Onde'], options: ['Como', 'Onde', 'Quando'] },
          {
            prompt: '¿Cómo dices «izquierda»?',
            answers: ['Esquerda'],
            options: ['Direita', 'Frente', 'Esquerda'],
          },
        ],
      },
      {
        title: 'Viagem',
        info: 'En pasado simple, “eu fui” es yo fui y “eu viajei” es yo viajé.',
        vocab: ['Eu fui', 'Viajei', 'Ontem'],
        example: 'Ontem eu fui ao centro.',
        tasks: [
          { prompt: '¿Qué significa «Ontem»?', answers: ['ayer'], options: ['Hoy', 'Ayer', 'Mañana'] },
          { prompt: 'Completa «Eu ___ para o Rio».', answers: ['fui'], options: ['vou', 'fui', 'era'] },
        ],
      },
      {
        title: 'Trabalho',
        info: 'En el trabajo usa “reunião” (reunión), “prazo” (plazo) y “equipe” (equipo).',
        vocab: ['Reunião', 'Prazo', 'Equipe'],
        example: 'Temos uma reunião com a equipe às dez.',
        tasks: [
          {
            prompt: '¿Cómo se dice «equipo» en portugués?',
            answers: ['Equipe'],
            options: ['Equipe', 'Escritório', 'Prazo'],
          },
          {
            prompt: '¿Qué significa «prazo»?',
            answers: ['plazo', 'fecha límite'],
            options: ['Plazo', 'Sueldo', 'Cargo'],
          },
        ],
      },
    ],
  },

  sql: {
    name: 'SQL',
    cat: 'tech',
    lang: 'es-ES',
    tag: 'SQL',
    desc: 'Consulta, filtra, agrupa y une bases de datos reales.',
    levels: [
      { code: 'N1', name: 'Fundamentos' },
      { code: 'N2', name: 'En práctica' },
      { code: 'N3', name: 'Desafío' },
    ],
    units: [
      {
        title: 'SELECT y FROM',
        info: 'SELECT elige las columnas a mostrar y FROM indica la tabla de origen.',
        vocab: ['SELECT', 'FROM', 'SELECT *'],
        example: 'SELECT nombre FROM alumnos;',
        tasks: [
          {
            prompt: 'Completa ___ nombre FROM alumnos',
            answers: ['SELECT'],
            options: ['SELECT', 'WHERE', 'ORDER BY'],
          },
          {
            prompt: 'Completa SELECT nombre ___ alumnos',
            answers: ['FROM'],
            options: ['GROUP BY', 'SELECT', 'FROM'],
          },
        ],
      },
      {
        title: 'Filtrar con WHERE',
        info: 'WHERE filtra filas según una condición lógica, usando operadores como =, > o >=.',
        vocab: ['WHERE', '>=', 'AND / OR'],
        example: 'SELECT * FROM alumnos WHERE edad >= 18;',
        tasks: [
          {
            prompt: 'Completa SELECT * FROM alumnos ___ edad >= 18',
            answers: ['WHERE'],
            options: ['FROM', 'ORDER BY', 'WHERE'],
          },
          {
            prompt: 'Para incluir también a quienes tienen 18, ¿qué operador usas?',
            answers: ['>=', 'mayor o igual'],
            options: ['>=', '>', '='],
          },
        ],
      },
      {
        title: 'Ordenar resultados',
        info: 'ORDER BY ordena las filas. ASC va de menor a mayor y DESC de mayor a menor.',
        vocab: ['ORDER BY', 'DESC', 'ASC', 'LIMIT'],
        example: 'SELECT nombre FROM alumnos ORDER BY nota DESC;',
        tasks: [
          {
            prompt: '¿Qué cláusula ordena por nota?',
            answers: ['ORDER BY'],
            options: ['WHERE', 'ORDER BY', 'GROUP BY'],
          },
          {
            prompt: 'Para ver primero la mayor nota: ORDER BY nota ___',
            answers: ['DESC'],
            options: ['DESC', 'ASC', 'LIMIT'],
          },
        ],
      },
      {
        title: 'Agregaciones',
        info: 'COUNT cuenta filas, AVG calcula el promedio y SUM suma valores numéricos.',
        vocab: ['COUNT(*)', 'AVG()', 'SUM()'],
        example: 'SELECT AVG(nota) FROM alumnos;',
        tasks: [
          {
            prompt: 'Completa SELECT ___(*) FROM alumnos para contar filas.',
            answers: ['COUNT'],
            options: ['COUNT', 'SUM', 'AVG'],
          },
          { prompt: '¿Qué función calcula la nota media?', answers: ['AVG'], options: ['SUM', 'AVG', 'COUNT'] },
        ],
      },
      {
        title: 'GROUP BY y HAVING',
        info: 'GROUP BY agrupa filas por categoría. HAVING filtra los grupos ya agregados.',
        vocab: ['GROUP BY', 'HAVING'],
        example: 'SELECT curso, COUNT(*) FROM alumnos GROUP BY curso HAVING COUNT(*) > 5;',
        tasks: [
          {
            prompt: 'Completa SELECT curso, COUNT(*) FROM alumnos ___ curso',
            answers: ['GROUP BY'],
            options: ['WHERE', 'ORDER BY', 'GROUP BY'],
          },
          {
            prompt: '¿Qué cláusula filtra grupos con COUNT(*) > 5?',
            answers: ['HAVING'],
            options: ['FROM', 'WHERE', 'HAVING'],
          },
        ],
      },
      {
        title: 'Unir tablas (JOIN)',
        info: 'LEFT JOIN conserva todas las filas de la tabla izquierda. ON define la condición de unión.',
        vocab: ['LEFT JOIN', 'INNER JOIN', 'ON'],
        example: 'SELECT a.nombre, c.titulo FROM alumnos a LEFT JOIN cursos c ON a.curso_id = c.id;',
        tasks: [
          {
            prompt: '¿Qué unión conserva alumnos sin curso asignado si alumnos está a la izquierda?',
            answers: ['LEFT JOIN'],
            options: ['LEFT JOIN', 'CROSS JOIN', 'INNER JOIN'],
          },
          {
            prompt: 'Completa JOIN cursos c ___ a.curso_id = c.id',
            answers: ['ON'],
            options: ['WHERE', 'BY', 'ON'],
          },
        ],
      },
    ],
  },

  py: {
    name: 'Python',
    cat: 'tech',
    lang: 'es-ES',
    tag: 'PY',
    desc: 'Lógica, estructuras de datos y funciones modernas.',
    levels: [
      { code: 'N1', name: 'Fundamentos' },
      { code: 'N2', name: 'Control de flujo' },
      { code: 'N3', name: 'Funciones' },
    ],
    units: [
      {
        title: 'Variables y tipos',
        info: 'En Python asignas con = sin declarar tipo. Los textos son str, los enteros int y los decimales float.',
        vocab: ['int', 'str', 'print()', 'type()'],
        example: 'nombre = "Milo" y edad = 3.',
        tasks: [
          {
            prompt: '¿Qué función muestra texto en pantalla en Python?',
            answers: ['print', 'print()'],
            options: ['echo()', 'print()', 'show()'],
          },
          {
            prompt: '¿Qué tipo de dato es "Hola"?',
            answers: ['str', 'string'],
            options: ['int', 'str', 'bool'],
          },
        ],
      },
      {
        title: 'Listas y diccionarios',
        info: 'Las listas usan corchetes [] y se indexan desde 0. Los diccionarios usan llaves {} con pares clave: valor.',
        vocab: ['[1, 2, 3]', 'len()', '{"a": 1}', '.append()'],
        example: 'frutas = ["pera", "uva"]; frutas.append("kiwi").',
        tasks: [
          {
            prompt: '¿Qué índice tiene el primer elemento de una lista?',
            answers: ['0', 'cero'],
            options: ['0', '1', '-1'],
          },
          {
            prompt: '¿Qué método agrega un elemento al final de una lista?',
            answers: ['append', '.append()'],
            options: ['push', 'append', 'add'],
          },
        ],
      },
      {
        title: 'Condicionales if/else',
        info: 'Usa if para evaluar una condición, elif para alternativas y else para el resto. Recuerda los dos puntos (:).',
        vocab: ['if', 'elif', 'else', '=='],
        example: 'if edad >= 18: print("Mayor").',
        tasks: [
          {
            prompt: '¿Qué palabra clave evalúa una segunda condición tras if?',
            answers: ['elif'],
            options: ['elseif', 'elif', 'other'],
          },
          { prompt: '¿Qué operador compara igualdad en Python?', answers: ['=='], options: ['=', '==', '==='] },
        ],
      },
      {
        title: 'Bucles for',
        info: 'El bucle for recorre secuencias. range(5) genera los números del 0 al 4.',
        vocab: ['for x in', 'range()', 'break'],
        example: 'for i in range(3): print(i).',
        tasks: [
          { prompt: '¿Cuántos números genera range(4)?', answers: ['4', 'cuatro'], options: ['3', '4', '5'] },
          { prompt: 'Completa «___ item in lista:»', answers: ['for'], options: ['for', 'each', 'loop'] },
        ],
      },
      {
        title: 'Funciones def',
        info: 'Define una función con def nombre(): y devuelve un resultado usando return.',
        vocab: ['def', 'return', 'parámetros'],
        example: 'def doble(n): return n * 2.',
        tasks: [
          {
            prompt: '¿Qué palabra clave define una función en Python?',
            answers: ['def'],
            options: ['func', 'def', 'fn'],
          },
          {
            prompt: '¿Qué palabra devuelve un valor desde una función?',
            answers: ['return'],
            options: ['give', 'return', 'yield'],
          },
        ],
      },
      {
        title: 'List Comprehensions',
        info: 'Permiten crear listas en una sola línea: [x * 2 for x in nums]. Son concisas y legibles.',
        vocab: ['[x for x in ...]', 'if filtro'],
        example: 'pares = [x for x in range(10) if x % 2 == 0].',
        tasks: [
          {
            prompt: '¿Qué devuelve [x*2 for x in [1, 2]]?',
            answers: ['[2, 4]', '2, 4'],
            options: ['[1, 2]', '[2, 4]', '[2, 2]'],
          },
          {
            prompt: '¿Qué símbolos envuelven una list comprehension?',
            answers: ['[]', 'corchetes'],
            options: ['()', '{}', '[]'],
          },
        ],
      },
    ],
  },

  math: {
    name: 'Matemáticas',
    cat: 'sci',
    lang: 'es-ES',
    tag: '±',
    desc: 'Fracciones, porcentajes, geometría y álgebra clara.',
    levels: [
      { code: 'N1', name: 'Fundamentos' },
      { code: 'N2', name: 'En práctica' },
      { code: 'N3', name: 'Desafío' },
    ],
    units: [
      {
        title: 'Fracciones',
        info: 'En 3/4, el 4 es el denominador (partes totales). Para sumar con igual denominador suma solo los numeradores.',
        vocab: ['Numerador', 'Denominador', '3/4'],
        example: 'Un cuarto más dos cuartos son tres cuartos.',
        tasks: [
          { prompt: '¿Cuál es el denominador de 3/4?', answers: ['4', 'cuatro'], options: ['7', '4', '3'] },
          { prompt: '¿Cuánto es 1/4 + 2/4?', answers: ['3/4', 'tres cuartos'], options: ['3/8', '3/4', '2/4'] },
        ],
      },
      {
        title: 'Porcentajes',
        info: 'El 10 % es dividir entre 10. Para el 20 %, duplica el 10 %.',
        vocab: ['10 % = ÷10', '20 % = ×2'],
        example: 'El 10 % de 80 es 8; el 20 % es 16.',
        tasks: [
          { prompt: '¿Cuánto es el 10 % de 80?', answers: ['8', 'ocho'], options: ['10', '4', '8'] },
          {
            prompt: '¿Y el 20 % de 80?',
            answers: ['16', 'dieciséis', 'dieciseis'],
            options: ['20', '16', '8'],
          },
        ],
      },
      {
        title: 'Proporciones',
        info: 'Si 3 libros cuestan 12 €, divide 12 entre 3 para hallar el precio unitario (4 €) y multiplica por la cantidad.',
        vocab: ['Valor unitario', 'Regla de tres'],
        example: 'Si 1 libro cuesta 4 euros, 5 cuestan 20.',
        tasks: [
          {
            prompt: 'Si 3 libros cuestan 12 €, ¿cuánto cuesta 1 libro?',
            answers: ['4', 'cuatro'],
            options: ['3', '4', '6'],
          },
          { prompt: '¿Cuánto cuestan 5 libros?', answers: ['20', 'veinte'], options: ['24', '20', '16'] },
        ],
      },
      {
        title: 'Áreas',
        info: 'Área del rectángulo = base × altura. Un triángulo con igual base y altura mide exactamente la mitad.',
        vocab: ['b × h', '(b × h) / 2'],
        example: 'Base 6 por altura 4 da 24; el triángulo da 12.',
        tasks: [
          {
            prompt: 'Rectángulo de base 6 y altura 4. ¿Cuál es su área?',
            answers: ['24', 'veinticuatro'],
            options: ['24', '12', '10'],
          },
          {
            prompt: '¿Y el triángulo con esas mismas medidas?',
            answers: ['12', 'doce'],
            options: ['12', '6', '24'],
          },
        ],
      },
      {
        title: 'Ecuaciones',
        info: 'Para despejar x, haz la operación inversa en ambos lados.',
        vocab: ['Despejar x', 'Operación inversa'],
        example: 'Si x + 3 = 10, resta 3 y obtienes x = 7.',
        tasks: [
          { prompt: 'Si x + 3 = 10, ¿cuánto vale x?', answers: ['7', 'siete'], options: ['13', '7', '5'] },
          { prompt: 'Si 2x = 18, ¿cuánto vale x?', answers: ['9', 'nueve'], options: ['36', '16', '9'] },
        ],
      },
      {
        title: 'Dos operaciones',
        info: 'En 2x + 4 = 14, primero resta 4 a ambos lados (2x = 10) y luego divide entre 2.',
        vocab: ['2x + 4 = 14', 'Paso a paso'],
        example: 'Resta 4 para obtener 10, luego divide entre 2: x vale 5.',
        tasks: [
          { prompt: 'En 2x + 4 = 14, ¿cuánto vale 2x?', answers: ['10', 'diez'], options: ['5', '18', '10'] },
          { prompt: 'Entonces, ¿cuánto vale x?', answers: ['5', 'cinco'], options: ['7', '10', '5'] },
        ],
      },
    ],
  },

  fin: {
    name: 'Finanzas Personales',
    cat: 'sci',
    lang: 'es-ES',
    tag: '$',
    desc: 'Presupuesto, ahorro, interés compuesto e inversión sensata.',
    levels: [
      { code: 'N1', name: 'Base financiera' },
      { code: 'N2', name: 'Crecimiento' },
      { code: 'N3', name: 'Estrategia' },
    ],
    units: [
      {
        title: 'Regla 50/30/20',
        info: 'Destina 50 % a necesidades básicas, 30 % a deseos y 20 % a ahorro o pago de deudas.',
        vocab: ['50 % Necesidades', '30 % Deseos', '20 % Ahorro'],
        example: 'Con un ingreso de 1000, ahorras 200 cada mes.',
        tasks: [
          {
            prompt: 'Según la regla 50/30/20, ¿qué porcentaje va al ahorro?',
            answers: ['20', '20%', '20 %'],
            options: ['50 %', '30 %', '20 %'],
          },
          {
            prompt: '¿A qué categoría pertenece el alquiler o la comida básica?',
            answers: ['necesidades', '50%'],
            options: ['Necesidades', 'Deseos', 'Ahorro'],
          },
        ],
      },
      {
        title: 'Fondo de emergencia',
        info: 'Un fondo de emergencia cubre entre 3 y 6 meses de gastos esenciales en una cuenta líquida y segura.',
        vocab: ['3 a 6 meses', 'Liquidez', 'Imprevistos'],
        example: 'Si tus gastos básicos son 800, tu meta inicial es 2400.',
        tasks: [
          {
            prompt: '¿Cuántos meses de gastos básicos se recomienda cubrir?',
            answers: ['3 a 6', '3 a 6 meses'],
            options: ['1 mes', '3 a 6 meses', '24 meses'],
          },
          {
            prompt: '¿Cómo debe ser el acceso al dinero de este fondo?',
            answers: ['Líquido e inmediato', 'líquido', 'inmediato', 'rápido'],
            options: ['Bloqueado 5 años', 'Líquido e inmediato', 'En cripto volátil'],
          },
        ],
      },
      {
        title: 'Inflación',
        info: 'La inflación es la subida general de precios que reduce el poder adquisitivo del dinero guardado sin rendimiento.',
        vocab: ['Poder adquisitivo', 'IPC', 'Rendimiento real'],
        example: 'Si la inflación es 4 % anual, tu dinero compra menos cada año.',
        tasks: [
          {
            prompt: '¿Qué efecto tiene la inflación sobre el efectivo inmóvil?',
            answers: ['Reduce su poder adquisitivo', 'pierde valor', 'reduce poder adquisitivo'],
            options: ['Aumenta su valor', 'Reduce su poder adquisitivo', 'No tiene efecto'],
          },
          {
            prompt: 'Si tu inversión rinde 7 % y la inflación es 3 %, ¿cuál es el rendimiento real aproximado?',
            answers: ['4', '4%', '4 %'],
            options: ['10 %', '4 %', '3 %'],
          },
        ],
      },
      {
        title: 'Interés compuesto',
        info: 'El interés compuesto genera ganancias sobre tus ganancias anteriores. El tiempo es su mayor aliado.',
        vocab: ['Capitalización', 'Tiempo', 'Exponencial'],
        example: 'Invertir temprano permite que el interés compuesto se multiplique.',
        tasks: [
          {
            prompt: '¿Sobre qué se calcula el interés compuesto?',
            answers: ['Capital más intereses acumulados', 'capital más intereses', 'intereses anteriores'],
            options: ['Solo capital inicial', 'Capital más intereses acumulados', 'Solo impuestos'],
          },
          {
            prompt: '¿Cuál es el factor más poderoso del interés compuesto?',
            answers: ['tiempo', 'el tiempo'],
            options: ['El tiempo', 'La suerte', 'Gastar más'],
          },
        ],
      },
      {
        title: 'Deuda buena vs mala',
        info: 'La deuda mala tiene intereses altos para consumo (tarjetas). La deuda buena financia activos o educación con retorno.',
        vocab: ['Tasa de interés', 'CAT / APR', 'Consumo'],
        example: 'Pagar el total de la tarjeta cada mes evita intereses altos.',
        tasks: [
          {
            prompt: '¿Cuál suele tener la tasa de interés más costosa?',
            answers: ['tarjeta de crédito', 'tarjetas'],
            options: ['Tarjeta de crédito', 'Beca educativa', 'Cuenta de ahorro'],
          },
          {
            prompt: '¿Qué método paga primero la deuda con mayor tasa de interés?',
            answers: ['avalancha', 'método avalancha'],
            options: ['Avalancha', 'Sorteo', 'Inflación'],
          },
        ],
      },
      {
        title: 'Diversificación',
        info: 'Diversificar significa repartir tu inversión en distintos activos o sectores para reducir el riesgo total.',
        vocab: ['Riesgo', 'Fondos indexados', 'Portafolio'],
        example: 'No pongas todos los huevos en la misma canasta.',
        tasks: [
          {
            prompt: '¿Cuál es el objetivo principal de diversificar?',
            answers: ['reducir el riesgo', 'reducir riesgo'],
            options: ['Garantizar riqueza rápida', 'Reducir el riesgo', 'Pagar más comisiones'],
          },
          {
            prompt: '¿Qué instrumento agrupa cientos de empresas en una sola compra?',
            answers: ['Fondo indexado / ETF', 'fondo indexado', 'etf'],
            options: ['Fondo indexado / ETF', 'Boleto de lotería', 'Cuenta corriente'],
          },
        ],
      },
    ],
  },
};

const KEYS = Object.keys(CATALOG);
const totalTasks = (k) => CATALOG[k].units.reduce((s, u) => s + u.tasks.length, 0);
const totalAllTasks = () => KEYS.reduce((s, k) => s + totalTasks(k), 0);
