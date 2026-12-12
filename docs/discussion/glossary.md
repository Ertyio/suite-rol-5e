# Glosario

> Lenguaje ubicuo del proyecto. Cada término tiene su nombre en código (inglés)
> para que specs, escenarios BDD y código usen exactamente la misma palabra.
> Detalle funcional de cada concepto: `modules.md`.

## Personas y campaña

| Término (ES) | Code name | Definición |
|--------------|-----------|------------|
| Dungeon Master (DM) | `GameMaster` | Persona que dirige la partida. Término genérico en código para no atarse a un sistema. |
| Jugador | `Player` | Persona que participa con un personaje jugador. No es su PJ: lo que sabe el jugador y lo que sabe el PJ son cosas distintas. |
| Campaña | `Campaign` | Conjunto de sesiones, personajes, mundo y planificación de una misma historia. No comparte mundo con otras campañas. |
| Campaña de ejemplo | `SampleCampaign` | Campaña precargada, basada en el recorrido de Elira, para explorar la app sin empezar en blanco. Es la campaña de pruebas o un recorte suyo. |
| Campaña de pruebas | `TestCampaign` | El mundo de Elira ampliado con los casos de prueba del cierre de M1a: original, en el repositorio y usado por los tests. Las campañas de terceros (Valdris, Azgaarnoth) solo se usan en local. |
| Generador de campañas | `CampaignGenerator` | Herramienta de pruebas que crea campañas sintéticas de tamaño configurable a partir de una semilla; misma semilla, misma campaña. No es una función del producto. |
| Primeros pasos | `GettingStarted` | Lista por campaña de funcionalidades básicas; cada paso ofrece ver el ejemplo y hacerlo en la campaña propia. |
| Party | — | Forma coloquial de llamar al grupo protagonista (p. ej. en "relación con la party"). No es una entidad ni transmite conocimiento: la app distingue PJs activos e inactivos y los participantes de cada sesión. |
| Personaje jugador (PJ) | `PlayerCharacter` | Personaje controlado por un jugador. En el MVP, sin nivel ni estadísticas; una clase u oficio solo le aporta conocimiento común. |
| PJ activo / inactivo | `PlayerCharacter.active` | Los activos se muestran primero; los inactivos, en un grupo plegado, conservan ficha, vínculos y conocimiento. Estar activo no es pertenecer a un grupo. |

## Mundo

| Término (ES) | Code name | Definición |
|--------------|-----------|------------|
| Entidad | `Entity` | Cualquier elemento con identidad propia en la campaña (PJ, PNJ, ubicación, organización, información, clase u oficio, concepto del mundo, objeto, escena, arco, mapa…). Se crea solo con su nombre. |
| Distintivo | `Disambiguator` | Texto breve obligatorio cuando ya existe otra entidad del mismo tipo con el mismo nombre (apodo, dónde o cómo la conocieron). |
| PNJ | `Npc` | Personaje no jugador, controlado por el DM. |
| Rol | `NpcRole`, `PlayerCharacter.roles` | Etiqueta libre que describe a un PNJ o a un PJ (mercader, noble, villano…). En el campo "Roles", una clase u oficio elegida no es un rol libre sino un vínculo "tiene la clase u oficio" (spec 008). |
| Relación con la party | `PartyStance` | Desconocido, aliado, acompañante, ex-acompañante o enemigo, respecto al grupo protagonista en general. |
| Actitud hacia un PJ | `CharacterAttitude` | Confía, neutral, desconfía u hostil, más una nota. Se registra en el PNJ y se muestra en el PJ. |
| Relación destacada | `HighlightedRelation` | Relación de un PJ (una actitud, una organización…) que el DM marca para verla de un vistazo en la pestaña "Destacadas" de su ficha durante la sesión. |
| Estado narrativo | `NarrativeStatus` | Vivo, herido, desaparecido o muerto (de un PNJ). No confundir con la condición canónica. |
| Historial narrativo | `NarrativeHistory` | Registro de cambios de relación con la party, actitud hacia los PJs y estado narrativo de un PNJ, con sesión y acontecimiento opcional. |
| Ubicación | `Location` | Lugar del mundo; jerárquico (taberna › barrio › ciudad › reino). Un PNJ *frecuenta* una o varias. |
| Ruta de ubicación | `LocationPath` | Cadena de ubicaciones desde la raíz hasta una ubicación ("Puerto Gris › La Sirena Varada"). |
| Organización | `Organization` | Facción, gremio o grupo con miembros (PNJs y PJs) y ubicaciones donde opera. Ser miembro no transmite conocimiento; puede tener un bloque de conocimiento común. |
| Clase u oficio | `CharacterClass` | Entidad ligera con nombre, descripción y un bloque de conocimiento común (pícaro, clérigo, herrero…), con sección propia; puede ser especialización de otras. PJs y PNJs la tienen en sus roles (`LinkKind.HAS_CLASS`); solo los PJs reciben su conocimiento común. Sin reglas de juego. |
| Especialización | `LinkKind.SPECIALIZES` | Relación de ficha "es especialización de" entre clases u oficios ("Forjador de ecos" de "Herrero" y de "Grabador"). Varios padres, sin ciclos; no hereda nada. |
| Concepto del mundo | `WorldConcept` | Entidad para idiomas, culturas, pueblos, doctrinas, materiales, tradiciones o hitos históricos, con tipos libres, descripción, parte secreta y bloque de conocimiento común (ADR-0017). No es un cajón de sastre: una afirmación sobre él es una información. |
| Objeto | `Item` | Entidad para un objeto con peso narrativo, singular o en unidades intercambiables, con tipos libres, descripción y parte secreta. No es un inventario. |
| Tiene | `LinkKind.HOLDS` | Relación de ficha de un PJ o un PNJ a un objeto, con cantidad y unidad opcionales. No da ubicación al objeto. |
| Inventario | — | Campo de la ficha del PJ y del PNJ con sus relaciones "tiene". Es solo el nombre en la interfaz: no suma cantidades ni gestiona existencias. |
| Está en | `LinkKind.LOCATED_IN` | Relación de ficha de un objeto a una ubicación, con cantidad y unidad opcionales. |
| Cantidad | `Quantity` | Número decimal positivo opcional, con una unidad de texto opcional ("2,5 kg"), de una relación "tiene" o "está en". Nunca se suman. |
| Ubicaciones conocidas | `LinkKind.FREQUENTS` | Pestaña del PJ con las ubicaciones que frecuenta, con el mismo vínculo que los PNJs. Conocer una ubicación no transmite conocimiento. |
| Parte secreta | `Secret` | Bloque de una ficha que el DM no quiere leer en voz alta ni mostrar: plegado y diferenciado. Indica "Solo el DM" o a quién se ha revelado. |
| Información | `InfoItem` | Texto del DM sobre el mundo, breve o extenso, con o sin entidades vinculadas y con menciones `@`. Canon salvo que se marque como borrador; marca opcional "creencia o rumor". Convertible en entidad. Sustituye a la "nota". |
| Plantilla de información | `InfoTemplate` | Estructura inicial de una información; en el MVP: En blanco, Rumor/creencia, Lore y Gancho. |
| Canon | `Canon` | Lo que el DM establece como verdad del mundo, aunque nadie lo haya descubierto. Solo el DM lo confirma. Un plan o un rumor no son canon. |
| Condición canónica | `CanonStatus` | Canon (por defecto) o borrador. |
| Borrador | `CanonStatus.DRAFT` | Idea o posibilidad aún no confirmada. Organizarla, usarla como gancho o revelarla no la convierte en canon. |
| Creencia o rumor | `InfoItem.rumor` | Marca de una información que alguien cree o cuenta y que no es verdad confirmada. |
| Fragmento organizado | `EmbeddedInfo` | Información creada a partir de un fragmento de una ficha, que la ficha muestra incrustada en el mismo sitio. |

## Vínculos, conocimiento y búsqueda

| Término (ES) | Code name | Definición |
|--------------|-----------|------------|
| Vínculo | `Link` | Conexión entre dos entidades. Cuatro tipos: relación del mundo, relación libre, participación y referencia. Ninguno transmite conocimiento. |
| Relación del mundo | `WorldRelation` | Vínculo tipado definido por las fichas (frecuenta, miembro de, opera en, dentro de, actitud hacia, tiene, está en, es especialización de). Solo para hechos frecuentes que no se deducen de otros. |
| Relación libre | `FreeRelation` | Vínculo con etiqueta de texto entre dos entidades cualesquiera ("hermana de"), con etiqueta inversa, categorías, vigencia, borrador, descripción y destacada opcionales. Se crea y edita en la sección "Relaciones"; también se crea desde una ficha con "Añadir relación". |
| Categoría de relación | `RelationCategory` | Etiqueta plana y opcional de una relación libre (parentesco, comercial, rivalidad…), sugerida o escrita por el DM. Sirve para filtrar; no implica nada. |
| Vigencia | `RelationValidity` | Si una relación libre es vigente, pasada, futura o sin indicar. Independiente del canon: una relación pasada puede ser canon. |
| Relación de ficha | `TypedRelationKind` | Nombre en la interfaz de una relación del mundo cuando aparece en la sección "Relaciones" y en la búsqueda: las relaciones del mundo más "conoce" (lugar conocido de un PJ) y "rol" (clase u oficio). Se muestra como un chip aparte; sigue guardándose en su ficha. |
| Sección Relaciones | `RelationsSection` | Lista global de la campaña con las relaciones libres y las relaciones de ficha, una fila por par y sentido. Ahí se crean, editan, filtran y destacan las relaciones libres, y se crean y quitan las de ficha. Las fichas las muestran y solo permiten crear una relación libre. |
| Relación destacada | `FreeRelation.highlighted` | Marca de una relación libre importante, puesta en la sección "Relaciones"; aparece antes que las demás. Distinta del destacado de la ficha del PJ, que es de ese PJ. |
| Participación | `Participation` | Presencia de una entidad en un acontecimiento o previsión en una escena. |
| Mención / referencia | `Mention` | Vínculo creado al escribir `@Nombre` en un texto. No implica relación. Si se escribió con el nombre, muestra el nombre actual; si con otras palabras, conserva su texto propio (ADR-0018). |
| Mención de texto propio / que sigue al nombre | `ownText` / name-following mention | Las dos clases de mención (ADR-0018): la de texto propio muestra siempre el texto con que se escribió (un alias, un plural); la que sigue al nombre muestra el nombre actual. El DM cambia una en otra con "Texto de la mención". |
| Filtro de tipo / de rol | `Classification`, `ClassificationKind` | Filtro de una lista o de la búsqueda por los tipos libres (ubicaciones, organizaciones, conceptos, objetos) o los roles (PNJ, PJ, incluidas sus clases u oficios) que tienen; muestra las entidades con cualquiera de los valores elegidos y solo clasifica (spec 017). |
| Alias | `Alias` | Otro nombre de una entidad, marcado en el texto de su ficha (también en la parte secreta) con una acción del editor distinta de la negrita. Coincidencia fuerte en la búsqueda y en `@`. Sin campo propio. |
| Mencionada en | — | Bloque de una ficha (pestaña en la del PJ) que lista los textos que la mencionan con `@`. Una información que además está vinculada se muestra solo en "Información". |
| Vínculo de información | `LinkKind.ABOUT` | Referencia que el DM crea a mano desde una información hacia una ficha de la que trata ("trata de Puerto Gris"): PJ, PNJ, ubicación, organización, clase u oficio, concepto del mundo u objeto. Como la mención, no implica relación entre las entidades de una misma información ni transmite conocimiento. |
| Conocimiento | `Knowledge` | Lo que un personaje ha recibido dentro de la ficción: su conocimiento común y sus revelaciones. La ficha de un PJ no es conocimiento. Que no haya registro no significa que no lo sepa. |
| Registro de conocimiento | `KnowledgeRecord` | Constancia de que una información o una parte secreta se reveló a un personaje: copia del texto, momento y sesión en que ocurrió. No se reescribe al cambiar el mundo; se retira o se rectifica con otra revelación (ADR-0015). |
| Revelación | `Revelation` | Acción de comunicar una información o una parte secreta a uno o varios personajes concretos; crea un registro por destinatario, que va a su diario. "Los PJs activos" o "los participantes" son atajos que se convierten en personajes concretos. |
| Revelación parcial | `PartialRevelation` | Información nueva, relacionada con la original, que comunica solo una parte; la original no cambia. |
| Conocimiento común | `CommonKnowledge` | Saber de fondo de un PJ: sus copias de los bloques de organizaciones, ubicaciones, clases u oficios o conceptos del mundo. El DM añade o actualiza cada copia a mano; cambiar o borrar la fuente no la toca. Sin pendiente ni entrega (ADR-0016). Sección plegable al final de la ficha del PJ, con una pestaña por fuente. |
| Bloque de conocimiento común | `CommonKnowledgeBlock` | Texto de conocimiento común de una organización, ubicación, clase u oficio o concepto del mundo, que el DM copia a PJs concretos. Muestra "Asignado a N PJs" o "Sin asignar". Un bloque vacío no existe. |
| Copia de conocimiento común | `CommonKnowledgeCopy` | El texto de un bloque tal como lo sabe un PJ, con el momento de la copia. Una por PJ y fuente; solo cambia cuando el DM la actualiza y se borra con "Quitar" o al eliminar el PJ (ADR-0016). |
| Desactualizado | `CommonKnowledgeCopy.outdated` | Marca de una copia cuyo texto difiere del bloque actual de su fuente. Se calcula al leer; renombrar una entidad mencionada no la activa. |
| Pendiente / conocido | `KnowledgeStatus` | Estado de las revelaciones a un PJ: pendiente hasta la entrega, conocido después. El conocimiento común no lo tiene (ADR-0016). |
| Entrega | `KnowledgeDelivery` | Paso de lo pendiente de un PJ a conocido: al empezar una sesión o al pulsar "Actualizar". Solo para revelaciones (M1b); el conocimiento común no tiene entrega (ADR-0016). |
| Versión del DM | `GameMasterView` | Lo que ve el DM en una vista de conocimiento de un PJ: en el diario, lo conocido y, aparte, lo pendiente; en el conocimiento común, sus copias, marcando las desactualizadas. |
| Versión del jugador | `PlayerView` | Lo que ve el jugador en esa pestaña (M2): solo lo conocido; nunca lo pendiente ni las fichas actuales del DM. |
| Diario del PJ | `CharacterJournal` | Vista cronológica de las revelaciones de un PJ, por la sesión en que ocurrieron (M1b). Tiene versión del DM y versión del jugador. |
| Recuerdos recientes | `RecentMemories` | Vista del diario por cuándo le llegó algo al PJ, no por cuándo ocurrió: lo entregado al empezar la sesión y lo que el DM destaca (M1b). |
| Búsqueda directa | `Search` | Búsqueda de texto con filtros por tipo de entidad y por tipos y roles libres; solo coincidencias directas. |
| Navegación contextual | `ContextualNavigation` | Elementos relacionados de una ficha, agrupados por tipo de vínculo: los grupos son las secciones de la ficha, más el grupo "Relaciones" de solo lectura con sus relaciones libres. Incluye volver atrás y adelante con la ficha en el mismo estado. |
| Grafo de relaciones | `RelationGraph` | Vista de solo lectura, solo del DM, de relaciones del mundo y libres, centrada en una entidad. |

## Sesiones, crónica y planificación

| Término (ES) | Code name | Definición |
|--------------|-----------|------------|
| Sesión | `Session` | Una partida concreta dentro de una campaña, con número, fecha real, alias y fecha narrativa opcionales y participantes. |
| Participantes | `SessionParticipants` | PJs seleccionados para una sesión (por defecto, los activos). Atajo para revelar y consultar; no transmiten conocimiento. |
| Preparación de sesión | `SessionPrep` | Lo que el DM selecciona para una sesión: escenas, ganchos, tarjetas de PNJ, recordatorios y revelaciones preparadas. |
| Revelación preparada | `PreparedRevelation` | Texto que se quiere comunicar más contexto privado del DM. Es una oportunidad, no un acontecimiento. |
| Pantalla de sesión | `ActiveSessionView` | Pantalla para dirigir: muestra en secciones fijas la preparación, los participantes, la captura, revelar y la búsqueda. |
| Captura rápida | `QuickCapture` | Crear un PNJ con su nombre y una nota de interacción opcional, en segundos. |
| Crónica de sesión | `SessionChronicle` | Registro de lo ocurrido en una sesión: acontecimientos y narrativa. Antes se llamaba "diario". |
| Acontecimiento | `StoryEvent` | Hecho ocurrido en la partida (historia), capturado como nota rápida. Canon por defecto y matizable al revisarlo. Se nombra así para no confundirlo con un evento de dominio, que ADR-0002 excluye. |
| Bandeja de pendientes | `ReviewInbox` | Acontecimientos aún sin organizar, agrupados por sesión. Pendiente de organizar no es borrador. |
| Narrativa de sesión | `SessionNarrative` | Relato opcional en prosa de una sesión. |
| Cronología | `Timeline` | Vista de los acontecimientos ordenados por sesión, con fecha narrativa opcional en texto libre. |
| Asunto pendiente | `PendingThread` | Promesa, misterio, amenaza o consecuencia narrativa por retomar. Estados: idea, abierto, resuelto, descartado. No es una tarea. Se puede convertir en gancho. |
| Escena preparada | `Scene` | Situación planificada (premisa, ubicación, participantes, ganchos, comodines). Existe sin sesión. Estados: preparada, jugada, descartada. |
| Gancho | `Hook` | Recurso de planificación con espacio propio: qué se ofrece, cuándo y por qué puede ser útil y qué efecto busca. Se crea desde cero o a partir de un asunto pendiente, una información o el texto de una escena. |
| Comodín | `Fallback` | Recurso preparado para cuando los jugadores se pierden. Texto en una escena; no es una entidad. |
| Arco | `StoryArc` | Agrupación ligera de escenas, entidades y asuntos pendientes en torno a un conflicto. Estados: activo, cerrado. |

## Mapas y recursos

| Término (ES) | Code name | Definición |
|--------------|-----------|------------|
| Mapa | `Map` | Imagen importada con chinchetas y una etiqueta libre (región, ciudad, mazmorra…). Privado o presentable. |
| Chincheta | `MapPin` | Punto de un mapa que abre una ubicación, otro mapa o una escena. |
| Modo presentación | `PresentationMode` | Muestra un mapa o retrato limpio, sin secretos, a pantalla completa para la mesa. |
| Imagen de campaña | `CampaignImage` | Imagen subida a una campaña y reutilizable entre sus entidades. |
| Retrato | `Portrait` | Imagen de campaña que identifica a un PNJ o PJ en su ficha, en los listados y en los grupos; varias entidades pueden compartirla. |
| Paquete de campaña | `CampaignPackage` | Fichero `.zip` en el formato de exportación (versión 1): la campaña completa en Markdown con sus imágenes; se importa como campaña nueva. |
| Asset | `Asset` | Recurso de la futura biblioteca global (imagen, mapa, música, efecto). Fuera del MVP. |
| Capa | `MapLayer` | Nivel de un mapa del futuro constructor de mazmorras (F21). Fuera del MVP. |

## Mesa, reglas e infraestructura

| Término (ES) | Code name | Definición |
|--------------|-----------|------------|
| Anfitrión | `TableHost` | Backend en el ordenador del DM que sirve la app y, desde M2, da servicio en red local a los móviles (ADR-0004). |
| Mensaje privado | `PrivateMessage` | Mensaje breve entre el DM y uno o varios jugadores (carta, susurro, visión…). Si es información narrativa, el DM puede incorporarlo al diario del PJ sin redactarlo dos veces. M2. |
| Aventura breve | `ShortAdventure` | Mini aventura con finales definidos y test de respuestas cerradas para un jugador ausente. M2. |
| Sistema de reglas | `RuleSystem` | Puerto que expone las reglas del juego (5e SRD; ADR-0005). |
| Homebrew | `HomebrewLayer` | Capa de reglas propias sobre un sistema base. |
| Funcionalidad / módulo | `FeatureModule` | Pieza de la suite. En el MVP todas están activas. |
| Definición de tipo de entidad | `EntityTypeDefinition` | Lo que aporta la funcionalidad dueña de un tipo de entidad para que el resto de la aplicación sepa usarlo: resumen, búsqueda, exportación, textos con menciones, recuento… (ADR-0019, spec 015). |
| Registro de tipos de entidad | `EntityTypeRegistry` (web: `entityTypes`) | Lista con una definición por tipo de entidad, una línea por tipo, que monta el composition root; el web tiene su propio registro. Fuera de él nadie ramifica por tipo (ADR-0019). |
| Encuentro | `Encounter` | Fuera del MVP; sin definir. |
| Iniciativa | `Initiative` | Fuera del MVP; sin definir. |
| Tirada | `Roll` | Fuera del MVP; sin definir. |
