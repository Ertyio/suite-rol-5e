# Módulos y modelo funcional del MVP

> Qué hace cada funcionalidad del MVP y cómo se conecta con las demás. Es la fuente para
> escribir historias y specs: una spec no amplía lo que aquí se describe sin cambiar antes este
> documento. Nombres en código: `glossary.md`. Incremento de cada funcionalidad: `roadmap.md`.
>
> La columna "Módulo" del catálogo agrupa funcionalidades por responsabilidad de producto. El
> reparto en módulos de **código** está en §5 (ADR-0002, ADR-0009, ADR-0010, ADR-0015).

## 1. Catálogo

| Id | Funcionalidad | Módulo | Incremento |
|----|---------------|--------|------------|
| F01 | Campañas | Campaña | M1a |
| F02 | Personajes jugadores (mínimos, activos e inactivos) | Mundo | M1a |
| F03 | PNJs | Mundo | M1a |
| F04 | Captura rápida | Sesión | M1b |
| F05 | Ubicaciones | Mundo | M1a |
| F06 | Organizaciones | Mundo | M1a |
| F07 | Información narrativa | Información | M1a |
| F08 | Imágenes de la campaña | Recursos | M1a |
| F09 | Búsqueda y navegación contextual | Búsqueda | M1a |
| F10 | Conocimiento de los personajes | Conocimiento | M1a (común) · M1b (revelaciones) |
| F11 | Vínculos y menciones `@` | Transversal | M1a |
| F12 | Exportación e importación Markdown | Portabilidad | M1a |
| F13 | Primeros pasos y campaña de ejemplo | Campaña | M1 (cierre) |
| F14 | Sesiones | Sesión | M1b |
| F15 | Crónica de sesión (acontecimientos y narrativa) | Crónica | M1b |
| F16 | Asuntos pendientes | Crónica | M1b |
| F17 | Preparación y pantalla de sesión | Sesión | M1b |
| F18 | Cronología | Crónica | M1b |
| F19 | Diario del PJ | Conocimiento | M1b |
| F20 | Mapas importados con chinchetas | Cartografía | M1c |
| F21 | Constructor de mazmorras | Cartografía | **Fuera del MVP** |
| F22 | Grafo de relaciones | Relaciones | M1d |
| F23 | Escenas preparadas | Planificación | M1b |
| F24 | Arcos | Planificación | M1b (recortable) |
| F25 | Modo presentación | Cartografía | M1c |
| F26 | Historial narrativo del PNJ | Mundo | M1b |
| F27 | Ganchos | Planificación | M1b |
| F28 | Conceptos del mundo | Mundo | M1a |
| F29 | Objetos | Mundo | M1a |

## 2. Conceptos transversales

### Canon, planificación, historia y rumor
La distinción es sobre todo **estructural**: cada pantalla deja claro de cuál de los cuatro tipos
es lo que se ve. Dos marcas ligeras la completan, sin taxonomías ni campos obligatorios.

| Concepto | Dónde vive |
|----------|-----------|
| **Canon actual** | Fichas de entidades (incluida su parte secreta) e información (F07), salvo lo marcado como borrador |
| **Planificación** | Escenas (F23), ganchos (F27) y arcos (F24) |
| **Historia** | Acontecimientos de la crónica (F15) |
| **Rumor, teoría o mentira** | Información con la marca **creencia o rumor** (F07) |

- **Borrador:** marca explícita de una idea o posibilidad aún no confirmada. Por defecto todo es
  canon; quitar la marca confirma el canon. Organizar, usar como gancho o revelar no confirman nada.
- **Acontecimientos:** canon por defecto; el DM los matiza o revisa al organizar la sesión.
- Canon y conocimiento son dimensiones distintas: algo verdadero puede no saberlo nadie, conocer un
  rumor no lo hace verdad y revelar algo no cambia su condición canónica.

### Información y acontecimiento

| | Información (F07) | Acontecimiento (F15) |
|---|---|---|
| Qué es | Hecho, afirmación, rumor, idea o motivación sobre el mundo | Lo ocurrido en una sesión |
| Dónde nace | Sobre todo al crear y preparar la campaña | Durante la sesión (captura) o al revisarla |
| Canon | Por defecto; más a menudo borrador, reeditada o secundaria | Por defecto; se matiza al revisarla |
| Se organiza | Vinculándola a entidades, marcándola, revelándola | Vinculándolo, ampliándolo, creando o enlazando información o entidades |

Organizar un acontecimiento nunca borra su sesión de origen; la información creada a partir de él
conserva esa procedencia.

### Vínculos (F11)

| Tipo | Ejemplos | Cómo se crea |
|------|----------|--------------|
| **Relación del mundo** (tipada) | PNJ *frecuenta* ubicación; PNJ o PJ *miembro de* organización; organización *opera en* ubicación; ubicación *dentro de* ubicación; PNJ *actitud hacia* PJ; PJ o PNJ *tiene* objeto y objeto *está en* ubicación, con cantidad (F29); clase u oficio *es especialización de* clase u oficio (F10) | Campos de la ficha |
| **Relación libre** | "Elira — hermana de — el capitán" (texto en cada sentido y descripción opcional: "se cartean desde jóvenes"); enriquecible con categorías, vigencia y borrador | A mano, entre dos entidades cualesquiera, en la sección "Relaciones" |
| **Participación** | PNJ presente en un acontecimiento o previsto en una escena | Al registrar el acontecimiento o la escena |
| **Referencia** | Una información menciona `@Elira` o trata de Puerto Gris | `@` en cualquier texto, o a mano desde una información (vínculo de información) |

- Una referencia no implica relación: dos PNJs mencionados en la misma información no se conocen por ello.
- **Los vínculos son del DM:** ninguno tiene visibilidad ni transmite conocimiento (ADR-0015). Si un PJ
  conoce una relación, el DM la registra como información y se la revela.
- **Vínculo automático contextual:** crear algo desde una ubicación, una escena o la pantalla de
  sesión lo vincula sin preguntar.
- El texto libre sigue siendo texto libre: solo hay vínculo si el DM lo crea (incluido con `@`).
- **Relación libre enriquecida** (decisión del propietario, 2026-12-07): solo los extremos y la etiqueta son
  obligatorios. Opcionales: etiqueta inversa, **categorías** (planas, combinables y sin significado para la app:
  sugeridas parentesco, amistad, íntima, profesional, comercial, política, militar, jerárquica, ideológica o
  religiosa, deuda u obligación, enemistad, rivalidad, más las que escriba el DM), **vigencia** (vigente, pasada,
  futura o sin indicar), marca de **borrador**, descripción y **destacada**. Una inversa no implica reciprocidad:
  "Elira ama a Varo" y "Varo odia a Elira" son dos relaciones. Varias relaciones entre el mismo par son
  independientes. Las conexiones de planificación ("puede revelar", "provoca") no son relaciones del mundo.
- Se crean y editan en la **sección global "Relaciones"**, con filtros por entidad, categoría y vigencia; las
  fichas las muestran en solo lectura con un enlace a la sección filtrada (F09) y un botón **"Añadir relación"**
  que abre el mismo diálogo sobre la ficha (decisión del propietario, 2026-12-10).
- **Pocas relaciones de ficha** (decisión del propietario, 2026-12-10): una relación es de ficha cuando es un hecho
  que el DM usa a menudo, no se deduce de otras y no obliga a editar dos relaciones cuando algo cambia de manos o
  de sitio. Por eso "una organización tiene un objeto" es una relación libre: se deduce de sus miembros o de sus
  ubicaciones. "Tiene pistas sobre" (PNJ → objeto) se diseña con las herramientas de sesión (M1b); hasta entonces,
  relación libre.
- **Menciones con texto propio** (ADR-0018): una mención escrita con el nombre de la entidad sigue al nombre; una
  escrita con otras palabras (un alias, un plural, "el Recent Awakening") conserva ese texto. Las dos guardan el id.
- **Alias** (decisión del propietario, 2026-12-10): otros nombres de una entidad marcados en el texto de su ficha,
  también en la parte secreta, con una acción del editor distinta de la negrita. La búsqueda los trata como
  coincidencia fuerte de su entidad y `@` la encuentra por ellos. Sin campo de alias; nada se deduce de la negrita.

### Conocimiento de los personajes (F10) y diario del PJ (F19)
- **Todo es del DM** hasta que lo comunica; ningún dato tiene visibilidad (ADR-0015). La ficha de un PJ
  (su trasfondo) es información del DM, no conocimiento.
- **Conocimiento común (M1a, ADR-0016):** saber de fondo en **bloques**. Cada organización, ubicación,
  clase u oficio o concepto del mundo (ADR-0017) puede tener un bloque, que el DM edita libremente. Cada PJ guarda **una copia por fuente**,
  que solo cambia cuando el DM la añade o la actualiza a mano: desde las filas de sus organizaciones y
  ubicaciones conocidas, desde sus roles (todas sus clases u oficios) o desde el bloque (varios PJs). Una
  copia que difiere del bloque se marca "Desactualizado". Cambiar o borrar la fuente, o dejar la
  organización, no toca las copias; solo "Quitar" o eliminar el PJ las borra.
- **Revelaciones (M1b):** comunicar una información, o la parte secreta completa de una ficha, a uno o
  varios personajes concretos. Cada revelación deja un **registro por personaje** con **copia del
  texto**; cambiar o borrar la fuente no lo cambia ni genera avisos, y rectificar es revelar de nuevo. En
  M1 el DM puede retirar un registro, porque ningún jugador ha visto nada todavía.
- **Revelación parcial (M1b):** una información nueva, relacionada con la original, que comunica solo una
  parte; la original no cambia.
- **Destinatarios concretos:** "los PJs activos" (y en M1b "los participantes") son atajos que se
  convierten en personajes concretos en ese momento.
- **Conocimiento individual:** unirse a una organización, relacionarse o coincidir en una sesión no
  transmite nada por sí solo. Que no haya registro no significa que el personaje no lo sepa: la app no lo
  afirma nunca.
- "Conocido por …" de una información o de una parte secreta se deriva de las revelaciones entregadas;
  las que aún no lo están, "Pendiente para …"; sin ninguna entregada, "Solo el DM".
- **Pendiente y conocido:** las revelaciones nuevas quedan **pendientes** hasta su **entrega**, al empezar
  una sesión o cuando el DM pulsa "Actualizar"; entonces pasan a **conocidas**. El conocimiento común no
  tiene pendiente ni entrega (ADR-0016).
- **Vistas del PJ**, cada una con **versión del DM** (lo conocido y, aparte, lo pendiente) y **versión
  del jugador** (M2: solo lo conocido):
  - **Conocimiento común (M1a):** sección plegable al final de la ficha del PJ, con una pestaña por copia
    nombrada por su fuente, la marca "Desactualizado" y "Quitar". Sin pendiente (ADR-0016).
  - **Diario (M1b):** las revelaciones, por la sesión en que ocurrieron; una revelación anterior a la
    sesión 1 aparece en la sesión 1 y una registrada tarde se sitúa en su sesión. Si un acontecimiento le
    aporta conocimiento común (unirse a una organización…), el diario lo muestra seguido de "aprendió
    mucho gracias a ello".
  - **Recuerdos recientes (M1b):** lo entregado al empezar la sesión y lo que el DM destaca, por cuándo le
    llegó al personaje y no por cuándo ocurrió.
- Un jugador no es su PJ. En su móvil (M2) ve la versión del jugador: nunca lo pendiente ni las fichas
  actuales del DM.

### Enriquecimiento progresivo
Toda entidad se crea **solo con su nombre**; el resto de campos es opcional.

**Única excepción — distintivo:** si ya existe otra entidad del mismo tipo con el mismo nombre, la
app avisa y, para crear la nueva, pide un **distintivo** breve (dónde o cómo la conocieron, un apodo,
algo característico). El distintivo se muestra junto al nombre en `@`, búsqueda y listados.

## 3. Funcionalidades

### F01 Campañas · F13 Primeros pasos
- Una campaña contiene todo lo demás; un DM puede tener varias. No se comparten mundos entre campañas.
  El nombre de una campaña es único (sin distinguir mayúsculas ni tildes).
- **Primeros pasos:** lista de funcionalidades básicas por campaña, a modo de mini tutorial. Cada
  paso tiene **"Ver ejemplo"** (abre la campaña de ejemplo donde ese paso ya está hecho) y
  **"Hacerlo"** (abre la acción en la campaña del DM). Los pasos se marcan solos al hacerse; la
  lista se cierra y se reabre desde la ayuda. Crece con cada incremento.
- Una campaña nueva muestra los primeros pasos y los accesos para importar material (F12) y
  abrir la **campaña de ejemplo**: pequeña pero rica, basada en el recorrido de Elira, con un
  elemento que ilustra cada paso. Debe enseñar búsqueda, planificación, relaciones y consecuencias.
- El mundo de Elira, ampliado con los casos de prueba del cierre de M1a, es también la **campaña de pruebas**
  del proyecto; el ejemplo es esa campaña o un recorte suyo (decisión del propietario, 2026-12-10). Su contenido es
  original (ADR-0003): campañas de terceros como Valdris o Azgaarnoth solo se usan en local para pruebas puntuales,
  nunca en el repositorio ni en CI.

### F02 Personajes jugadores
Nombre, jugador, descripción breve, retrato y **vínculos en texto libre**. **Activo o inactivo:** los
activos se muestran primero y los inactivos en un grupo plegado; un PJ inactivo conserva su ficha, sus
vínculos y su conocimiento. Estar activo no es pertenecer a una party. En solo lectura, las actitudes
que cada PNJ tiene hacia él (se registran una sola vez, en el PNJ) y sus vistas de conocimiento (F10,
F19). Para no saturar la ficha, sus relaciones van en pestañas por tipo, plegables, y una pestaña
"Destacadas", la que se abre por defecto, reúne las que el DM elige para la sesión. Tiene roles, como los PNJs,
una pestaña "Ubicaciones conocidas" y un campo **Inventario** con los objetos que tiene (F29). Sin nivel ni estadísticas; una clase u oficio en sus roles solo le aporta
conocimiento común (F10).

### F03 PNJs · F26 Historial narrativo

| Dimensión | Valores |
|-----------|---------|
| Rol o tipo | Etiquetas libres (mercader, noble, villano…) |
| Relación con la party | Desconocido, aliado, acompañante, ex-acompañante, enemigo |
| Actitud hacia cada PJ | Confía / neutral / desconfía / hostil + una nota por PJ |
| Estado narrativo | Vivo, herido, desaparecido, muerto |

Ficha: identidad y descripción breve, retrato, motivaciones, ubicaciones que frecuenta,
organizaciones, **inventario** (los objetos que tiene, F29), relaciones libres, las cuatro dimensiones (todas
opcionales), última aparición, parte secreta y acontecimientos en los que participa.

**F26:** los cambios de relación con la party, actitud hacia cada PJ y estado narrativo guardan
valor anterior, valor nuevo, sesión y, opcionalmente, el acontecimiento que los causó. El resto
de ediciones no se guarda.

### F04 Captura rápida
Nombre obligatorio y una **nota breve de la interacción** opcional. Desde la pantalla de sesión, la
nota se guarda también como acontecimiento de la sesión, con el PNJ ya vinculado.

### F05 Ubicaciones
Jerarquía sencilla para navegar (taberna › barrio › ciudad › reino), sin exigir que esté
completa. Un PNJ o un PJ "frecuenta" una o varias ubicaciones (en el PJ, "Ubicaciones conocidas"), sin coordenadas, agendas ni simulación. Se crean y
enriquecen a medida que hacen falta. Pueden tener un bloque de conocimiento común (F10). La ficha muestra los
objetos que están en ella y en sus sububicaciones (F29). La jerarquía es **geográfica**: lo político (un reino, una
nación) es una organización que opera en sus ubicaciones (F06).

### F06 Organizaciones
Nombre, descripción, parte secreta, conocimiento común, miembros (PNJs y PJs) y ubicaciones donde
opera. Cubren las relaciones que cruzan la jerarquía de ubicaciones. Ser miembro no transmite
conocimiento: desde la fila de la organización en la ficha del PJ, el DM añade o actualiza su copia del
conocimiento común cuando quiere (F10, ADR-0016).
- **Convenciones, no tipos cerrados** (decisiones del propietario, 2026-12-09): una nación o un reino es una
  organización con ese tipo; una religión, una organización de tipo "religión", tenga o no miembros; un dios, un PNJ
  con el rol "divinidad", unido a su iglesia por una relación libre si el DM quiere. El papel dentro de una
  organización ("obispo de", "líder de") y una organización dentro de otra son relaciones libres.

### F28 Conceptos del mundo
- Elementos de conocimiento, cultura, naturaleza, tradición o historia que merecen identidad y relaciones sin una
  ficha especializada: idiomas, culturas, pueblos y especies en su dimensión narrativa, doctrinas, materiales,
  prácticas, tecnologías como conocimiento, tradiciones y hitos históricos.
- **No es una entidad comodín:** una afirmación sobre el mundo es una información que trata del concepto ("Lengua
  de las Mareas" es un concepto; "la lengua ya no se habla en la costa", una información). Un material es un
  concepto; una existencia física de ese material ("Lingotes de vidriacanto"), un objeto.
- Ficha: nombre, **tipos libres** (varios; ninguno cambia campos ni comportamiento), descripción, parte secreta y
  bloque de conocimiento común (ADR-0017). Se conecta con relaciones libres y referencias; no tiene relaciones de
  ficha propias ni jerarquía entre conceptos.
- Sin entidades propias para idioma, cultura, religión, nación, era, criatura o conjuro (decisión del propietario,
  2026-12-10).

### F29 Objetos
- Objetos con peso narrativo (una reliquia, un cargamento) para encontrarlos y seguir su rastro; **no es un
  inventario** ni una simulación. Un objeto puede ser un ejemplar ("Aguja del Alba") o unidades intercambiables
  ("Lingotes de vidriacanto").
- Ficha: nombre, tipos libres (mundano, reliquia, mágico…), descripción y parte secreta. Sin portador, paradero,
  rareza, peso, valor ni estadísticas como campos, y sin bloque de conocimiento común.
- **Tiene** (PJ o PNJ → objeto) y **Está en** (objeto → ubicación), cada una con **cantidad** decimal y **unidad**
  opcionales, propias de la relación. En la ficha del PJ y del PNJ, campo **Inventario**: "Añadir al inventario"
  busca el objeto o lo crea si no existe y abre el diálogo de la relación; "×" la quita.
- Nada se suma ni se deduce: tener un objeto no le da ubicación, mover a un PNJ no lo mueve y dos cantidades del
  mismo objeto son independientes. Que una organización tenga un objeto, la propiedad, la procedencia o la historia
  de posesión van en relaciones libres, la descripción o una información.

### Parte secreta (F03, F05, F06, F28, F29)
Bloque de la ficha que el DM no quiere leer en voz alta ni mostrar: **salvaguarda de lectura**,
plegado por defecto, diferenciado de la descripción y nunca visible en el modo presentación. Indica
"Solo el DM" o a quién se ha revelado (F10).

### F07 Información narrativa
- Texto libre del DM sobre el mundo, breve o extenso, con menciones `@`. Puede no tener entidades
  vinculadas ("la magia de resurrección está empezando a fallar") o tener varias, y se consulta desde
  cada una sin copiarla.
- Canon por defecto; marcas **borrador** y **creencia o rumor**.
- **Vista transversal** propia, con filtros combinables (canon o borrador, rumor, vinculada o no, entidad
  y, con F10, quién la conoce).
- **Trata de** cualquier ficha: PJ, PNJ, ubicación, organización, clase u oficio, concepto del mundo u objeto.
- Cuatro plantillas fijas: En blanco, Rumor/creencia (pone la marca), Lore y Gancho. Se puede
  convertir en entidad (PNJ, ubicación, concepto, objeto…).
- **Organizar fragmentos:** el DM selecciona un fragmento de una ficha y lo convierte en información
  vinculada a ella; la ficha la muestra incrustada en el mismo sitio, con una sola copia editable desde
  los dos lados. Spec propia tras un prototipo de UX; iconos por párrafo y atajos, cuando el uso lo pida.

### F08 Imágenes de la campaña
Se sube una imagen a una entidad (retrato de PNJ o PJ, mapa) y se puede reutilizar eligiendo
entre las ya subidas en la campaña. No hay biblioteca global entre campañas.

### F09 Búsqueda y navegación contextual
1. **Búsqueda directa:** texto sobre nombres, alias y contenido, con filtros por tipo de entidad y por los tipos
   y roles libres ("Organización · religión"). Los listados filtran también por sus tipos o roles. Solo
   coincidencias directas.
2. **Navegación contextual:** cada ficha muestra sus elementos relacionados, agrupados por tipo
   de vínculo, y permite saltar a cualquiera de ellos.

Los resultados indirectos no se mezclan con los directos.

### F10 Conocimiento · F19 Diario del PJ
Reglas en §2. **M1a:** conocimiento común: bloques en organizaciones, ubicaciones, clases u oficios y
conceptos del mundo (ADR-0017). La clase u oficio es una entidad ligera, sin reglas de juego, en los roles de PJs y
PNJs: nombre, descripción, bloque y especializaciones ("es especialización de", varios padres, sin ciclos ni
herencia). Copias por PJ que el DM
añade o actualiza a mano, marca "Desactualizado" y sección plegable en la ficha del PJ (ADR-0016). **M1b:** revelaciones (también antes de la
sesión 1) y revelación parcial, entrega al empezar la sesión, diario por sesiones (estética sencilla,
cercana a un diario real), recuerdos recientes, conocimiento aprendido por un acontecimiento y comunicar
a otros PJs lo que figura en un diario. La versión del jugador llega en M2.

### F12 Exportación e importación
1. Exportar la campaña completa (Markdown + imágenes, con **identificadores estables**) e
   importarla sin pérdidas, incluido el conocimiento de los personajes.
2. Importar **ficheros Markdown sueltos** como información, que luego puede convertirse en entidades.
   Así se incorpora material de mundos existentes a medida que hace falta.

### F14 Sesiones · F15 Crónica · F18 Cronología
- **Sesión:** cada partida, con número, **fecha real**, alias y fecha narrativa opcionales, y
  **participantes** (PJs; al crearla se preseleccionan los activos). Los participantes son un atajo para
  revelar y consultar; no transmiten conocimiento.
- **Acontecimientos** (unidad de la crónica): hechos breves capturados como **notas rápidas** durante
  la sesión, solo con texto y sin clasificar; canon por defecto. Los vínculos son opcionales, los crean
  los `@` y se completan después. Pueden enlazar entidades, asuntos pendientes y la escena de la que salieron.
- **Bandeja de pendientes:** acontecimientos aún sin organizar, agrupados por sesión (fecha real y
  alias). Pendiente de organizar no es borrador.
- **Narrativa** (opcional): el relato de la sesión.
- **Cronología:** vista de los acontecimientos ordenados por sesión, con la fecha narrativa opcional.
  Sin calendario configurable.
- Las crónicas anteriores se consultan desde la preparación y desde la pantalla de sesión.

### F16 Asuntos pendientes
Promesas, misterios, amenazas y consecuencias por retomar, siempre **narrativos** (no es una
lista de tareas). Estado: idea / abierto / resuelto / descartado. Al resolverse conservan su contexto
y su historial. Sin prioridades, fechas ni subtareas. Un asunto pendiente se puede convertir en gancho (F27).

### F17 Preparación y pantalla de sesión
- **Preparación:** la sesión guarda lo que el DM selecciona para ella: escenas probables, ganchos,
  tarjetas de PNJ, recordatorios y **revelaciones preparadas** (texto que se quiere comunicar + contexto
  privado del DM; son oportunidades, no acontecimientos). Puede incluir borradores; seleccionarlos no
  los confirma.
- **Pantalla de sesión:** no es un editor reducido. Muestra en **secciones fijas** la preparación, los
  participantes, la captura rápida, revelar y la búsqueda, con acceso a lo no previsto para improvisar.
  Sin mostrar, ocultar ni mover paneles en M1: la personalización se valora tras usar el prototipo.

### F20 Mapas · F25 Modo presentación
- **Un único tipo de mapa:** imagen importada + **chinchetas** (a una ubicación, a otro mapa o a
  una escena) + **etiqueta** libre (región, ciudad, mazmorra…).
- Al pulsar una chincheta se abre su destino; así se navega región › ciudad › mazmorra.
- Cada mapa puede ser privado o presentable.
- **F25:** abre un mapa o un retrato **limpio** (sin chinchetas, notas ni secretos) a pantalla
  completa en otra ventana, para una segunda pantalla o una tele. **Nunca muestra contenido secreto.**

### F22 Grafo de relaciones
Experimento de navegación social, **solo del DM**. Solo lectura, centrado en una entidad, profundidad 1
por defecto y ampliable a 2. Muestra **relaciones del mundo y libres** (no participaciones ni
referencias), con filtro por tipo de entidad. Pulsar un nodo abre su ficha. No se edita desde el grafo.
Ampliación prevista (2026-12-07, sin hito): varias perspectivas y un explorador de conexiones (`roadmap.md`,
"Visión de las relaciones"); se concreta al planificar M1d.

### F23 Escenas preparadas
- Todo opcional salvo el nombre: **premisa**; **ubicación** y **participantes posibles** (PNJs,
  organizaciones); **ganchos y comodines** en texto libre (un gancho de escena se puede convertir en
  gancho, F27); mapa opcional; notas.
- Existen **sin sesión**. Se pueden marcar como previstas para una o varias sesiones futuras;
  la preparación de esa sesión las incluye.
- Estado: *preparada* / *jugada* / *descartada*. Una escena preparada que no se juega sigue
  disponible para otra sesión.
- Lo que ocurre de verdad no se escribe en la escena: se registra como acontecimiento (F15), que
  puede enlazar la escena. La escena no se reescribe para coincidir con lo jugado.

### F24 Arcos
Agrupación ligera y opcional: nombre, premisa y conflicto (texto), estado (*activo* / *cerrado*),
y vínculos a escenas, PNJs, organizaciones, ubicaciones y asuntos pendientes. Sin trama lineal,
árbol de decisiones ni fases. Un elemento puede pertenecer a varios arcos. Recortable en M1b.

### F27 Ganchos
Recurso propio para orientar la historia, con su **espacio dedicado**: qué se ofrece, **cuándo y por
qué puede ser útil** y **qué efecto busca**. Se crea desde cero o a partir de un asunto pendiente, una
información o el texto de una escena (seleccionarlo o arrastrarlo y "convertir en gancho"), conservando
el vínculo con su origen. Se selecciona en la preparación de una sesión; en esa sesión queda usado o
sin usar, y los no usados se recuperan al preparar la siguiente. Usar un gancho no lo hace canon ni
revela nada.

## 4. Integraciones del MVP

| Id | Integración | Incremento |
|----|-------------|------------|
| I1 | PNJs ↔ Ubicaciones | M1a |
| I5 | Organizaciones ↔ PNJs y ubicaciones | M1a |
| I7 | Información ↔ PNJs, PJs, ubicaciones, organizaciones, clases u oficios, conceptos y objetos | M1a |
| I9 | Objetos ↔ PJs, PNJs y ubicaciones (tiene, está en) | M1a |
| I8 | Conocimiento ↔ PJs: común desde organizaciones, ubicaciones, clases u oficios y conceptos (M1a); revelaciones de información y partes secretas (M1b) | M1a |
| I2 | Crónica ↔ PNJs, organizaciones, ubicaciones e información | M1b |
| I3 | Sesiones ↔ asuntos pendientes, conocimiento (diario) y ganchos | M1b |
| I6 | Escenas, ganchos y arcos ↔ PNJs, organizaciones, ubicaciones, información, asuntos pendientes y sesiones | M1b |
| I4 | Mapas ↔ Ubicaciones, escenas y otros mapas (chinchetas) | M1c |
| — | Búsqueda y navegación contextual sobre todo lo anterior | Desde M1a |

## 5. Módulos de código (ADR-0002, ADR-0009, ADR-0010, ADR-0015)

| Módulo de código | Contenido | Funcionalidades | Desde |
|------------------|-----------|-----------------|-------|
| `core/campaign` | Campaña e identidad de la campaña activa | F01 | M1a |
| `core/entity-graph` | Solo tipos y puertos: `EntityRef`, `EntityType`, `LinkKind`, `EntityDescriber`, `TransactionRunner`, la definición de tipo de entidad (`EntityTypeDefinition`) y su registro (`EntityTypeRegistry`, ADR-0019) | Todas | M1a |
| `features/player-characters` | PJs (activos e inactivos) | F02 | M1a |
| `features/npcs` | PNJs y sus dimensiones narrativas | F03 (+F04, F26 en M1b) | M1a |
| `features/locations` | Ubicaciones y su jerarquía ("dentro de") | F05 | M1a |
| `features/organizations` | Organizaciones | F06 | M1a |
| `features/concepts` | Conceptos del mundo | F28 | M1a |
| `features/items` | Objetos | F29 | M1a |
| `features/information` | Información narrativa, marcas y plantillas | F07 | M1a |
| `features/character-classes` | Clases u oficios | F10 | M1a |
| `features/knowledge` | Conocimiento común (bloques y copias por PJ); en M1b, revelaciones, diario del PJ y recuerdos recientes | F10, F19 | M1a |
| `features/images` | Imágenes de la campaña | F08 | M1a |
| `features/links` | Almacén único de vínculos (`LinkKind`) y sincronización de menciones | F11 | M1a |
| `features/search` | Índice FTS5, búsqueda directa y navegación contextual | F09 | M1a |
| `features/portability` | Exportación e importación (campaña completa y Markdown suelto) | F12 | M1a |
| `features/onboarding` | Primeros pasos y campaña de ejemplo | F13 | M1 (cierre) |
| `adapters/persistence-sqlite` | SQLDelight, migraciones, FTS5, `TransactionRunner` | — | M1a |
| `adapters/files` | Imágenes y ficheros de exportación | — | M1a |
| `adapters/rest` | Rutas Ktor, Problem Details, OpenAPI | — | M1a |
| `apps/api` | Composition root: registra cada tipo de entidad (`ENTITY_TYPES` y un fichero de cableado por tipo en `api/types`) y conecta puertos entre funcionalidades | — | M1a |
| `web/src/features/<feature>` | Frontend por funcionalidad; cliente TypeScript generado desde OpenAPI | — | M1a |

- `tools/campaign-packages` (spec 018) no forma parte de la aplicación: guarda la campaña de pruebas «La Costa Rota», la
  empaqueta y genera campañas sintéticas. Ningún módulo de producción depende de él.
- M1b-M1d añadirán `features/sessions`, `chronicle`, `pending-threads`, `active-session`,
  `scenes`, `hooks`, `arcs`, `maps`, `presentation` y `graph`; el reparto exacto se fija en sus specs.
- `core/rules`, `core/ai-ports` y `core/feature-registry` no se crean hasta que tengan consumidores.

### Cómo se conectan
- Una funcionalidad que necesita algo de otra **declara su propio puerto**; `apps/api` lo implementa
  llamando a un caso de uso público de la otra (p. ej. `npcs` declara `LocationLinker`, implementado
  con "crear vínculo" de `links`).
- Navegación, búsqueda y exportación solo conocen `EntityDescriber`.
- Conocimiento (F10): `knowledge` guarda bloques y copias (M1a) y revelaciones (M1b), y los consulta
  por personaje y por fuente; el texto de un bloque se indexa con su fuente; obtiene textos y nombres con puertos propios. Nada de eso son vínculos
  (ADR-0015).
- Menciones: token `@[Nombre](entity:<uuid>)` en el Markdown de los textos, con texto propio cuando no es el nombre
  (ADR-0018). Al guardar un texto largo, su
  módulo dueño sincroniza los vínculos `MENTION` (uno por entidad mencionada y campo) mediante un puerto propio
  conectado a `links` en `apps/api`. Al renombrar, se reindexan los textos que mencionan; al eliminar una
  entidad, sus menciones pasan a texto con su último nombre y se borran todos sus vínculos, en una sola
  transacción (spec 007).

### Añadir un tipo de entidad (spec 015, ADR-0019)

Además del módulo de la funcionalidad dueña, su persistencia, sus rutas REST y sus páginas web, un tipo nuevo
necesita solo esto (comprobado con un tipo de prueba en la spec 015, T06):

1. Un valor nuevo en `EntityType` (`core/entity-graph`). Solo con eso el backend no arranca («Entity types without
   a definition»).
2. En la funcionalidad dueña, su `EntityTypeDefinition` (descriptor, textos con menciones, censo, papel en el
   conocimiento, rasgos de búsqueda y lugar en el paquete).
3. En `apps/api`, su fichero de cableado en `api/types` y una línea en `ENTITY_TYPES`.
4. En la web, el `entityType.tsx` de la funcionalidad, una línea en `web/src/entityTypes/index.ts` y sus textos
   bajo `entityTypes.<TIPO>` en `es.json`; si falta la línea, el compilador falla (después del paso 7). La entrada
   pide la ruta de su lista y la de su ficha, así que el tipo necesita su endpoint de lista.
5. Su migración en `adapters/persistence-sqlite`.
6. Lo que necesita cualquier módulo nuevo, como parte de sus rutas REST: el módulo en `settings.gradle.kts` y en las
   dependencias de `adapters/persistence-sqlite`, `adapters/rest` y `apps/api`; sus casos de uso en
   `CampaignServices` (`CampaignGateway.kt`) y `Composition.kt`; sus rutas montadas en `Server.kt`.
7. Los ficheros generados: `./gradlew openApiUpdate` y `npm run api:generate` en `web/`; `./gradlew formatUpdate`
   para la descripción del formato de exportación (`format/v2/`).
8. Los tests que enumeran todos los tipos: `PortingRoundTripTest` (persistencia) y `entityTypes.test.ts` (web).

Ningún otro código nombra ni distingue tipos de entidad fuera de las excepciones de la spec 015 (FR-004); la regla
de Konsist `entity-type-named-outside` lo comprueba y guarda la lista cerrada de excepciones.

### Pendiente de las specs de cada incremento
- **Editor de textos largos** (menciones `@`, fragmentos incrustados) → spec de información (M1a).
- **Revelación parcial** (tipo de vínculo con la original) → spec de conocimiento de M1b.
- **Plantilla "Gancho"** frente a los ganchos de F27 → historia de ganchos (M1b).
- **Historial narrativo (F26):** registro propio en `npcs` o derivado de la crónica → spec de M1b.
- Escenas, ganchos y arcos referencian entidades de otras funcionalidades → vínculos de `links` (M1b).
- La preparación de sesión guarda una selección de elementos de otras funcionalidades → spec de M1b.
- Jerarquía de mapas paralela a la de ubicaciones; chinchetas → spec de M1c.
- El modo presentación debe garantizar que nunca se muestra contenido secreto → spec de M1c.
- Librerías de frontend, inyección de dependencias y carpeta de datos → spec de M0.
- Sintaxis de la marca de alias y de la mención de texto propio en el Markdown y en el formato v2 → spec de alias
  (M1a).
- Campaña de pruebas (mundo de Elira ampliado) y generador determinista de campañas → spec de campañas de prueba
  (M1a).
- "Tiene pistas sobre" (PNJ → objeto) → discusión de las herramientas de sesión (M1b).
