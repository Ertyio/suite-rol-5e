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
| Campaña de ejemplo | `SampleCampaign` | Campaña precargada, basada en el recorrido de Elira, para explorar la app sin empezar en blanco. |
| Primeros pasos | `GettingStarted` | Lista por campaña de funcionalidades básicas; cada paso ofrece ver el ejemplo y hacerlo en la campaña propia. |
| Party | `Party` | Grupo de personajes jugadores de una campaña. |
| Personaje jugador (PJ) | `PlayerCharacter` | Personaje controlado por un jugador. En el MVP, sin clase, nivel ni estadísticas. |

## Mundo

| Término (ES) | Code name | Definición |
|--------------|-----------|------------|
| Entidad | `Entity` | Cualquier elemento con identidad propia en la campaña (PJ, PNJ, ubicación, organización, nota, escena, arco, mapa…). Se crea solo con su nombre. |
| Distintivo | `Disambiguator` | Texto breve obligatorio cuando ya existe otra entidad del mismo tipo con el mismo nombre (apodo, dónde o cómo la conocieron). |
| PNJ | `Npc` | Personaje no jugador, controlado por el DM. |
| Rol (de PNJ) | `NpcRole` | Etiqueta libre que describe al PNJ (mercader, noble, villano…). |
| Relación con la party | `PartyStance` | Desconocido, aliado, acompañante, ex-acompañante o enemigo. |
| Actitud hacia un PJ | `CharacterAttitude` | Confía, neutral, desconfía u hostil, más una nota. Se registra en el PNJ y se muestra en el PJ. |
| Estado narrativo | `NarrativeStatus` | Vivo, herido, desaparecido o muerto. |
| Historial narrativo | `NarrativeHistory` | Registro de cambios de relación con la party, actitud hacia los PJs y estado narrativo de un PNJ, con sesión y acontecimiento opcional. |
| Ubicación | `Location` | Lugar del mundo; jerárquico (taberna › barrio › ciudad › reino). Un PNJ *frecuenta* una o varias. |
| Ruta de ubicación | `LocationPath` | Cadena de ubicaciones desde la raíz hasta una ubicación ("Puerto Gris › La Sirena Varada"). |
| Organización | `Organization` | Facción, gremio o grupo con miembros (PNJs y PJs) y ubicaciones donde opera. |
| Parte secreta | `Secret` | Información de una ficha que, por defecto, solo conoce el DM. |
| Nota | `Note` | Texto libre del DM, con menciones `@`, vinculable a cualquier entidad y convertible en entidad. |
| Plantilla de nota | `NoteTemplate` | Estructura inicial de una nota; en el MVP: Nota en blanco, Rumor/creencia (lo que no es verdad confirmada), Lore y Gancho. |
| Canon | `Canon` | Lo que el DM establece como verdad del mundo, aunque nadie lo haya descubierto. Solo el DM lo confirma. Un plan o un rumor no son canon. |

## Vínculos, visibilidad y búsqueda

| Término (ES) | Code name | Definición |
|--------------|-----------|------------|
| Vínculo | `Link` | Conexión entre dos entidades. Cuatro tipos: relación del mundo, relación libre, participación y referencia. |
| Relación del mundo | `WorldRelation` | Vínculo tipado definido por las fichas (frecuenta, miembro de, opera en, dentro de, actitud hacia). |
| Relación libre | `FreeRelation` | Vínculo con etiqueta de texto entre dos entidades cualesquiera ("hermana de"). |
| Participación | `Participation` | Presencia de una entidad en un acontecimiento o previsión en una escena. |
| Mención / referencia | `Mention` | Vínculo creado al escribir `@Nombre` en un texto. No implica relación. |
| Visibilidad | `Visibility` | Quién sabe algo dentro de la ficción: solo el DM (`GameMasterOnly`, por defecto), la party (`Party`) o PJs concretos (`Characters`). |
| Revelación | `Revelation` | Cambio de visibilidad de un elemento, con la sesión en que ocurrió (opcional). |
| Perspectiva de un personaje | `CharacterPerspective` | Filtro que muestra lo que sabe la party más lo que sabe un PJ concreto. |
| Búsqueda directa | `Search` | Búsqueda de texto con filtros por tipo; solo coincidencias directas. |
| Navegación contextual | `ContextualNavigation` | Elementos relacionados de una ficha, agrupados por tipo de vínculo. |
| Grafo de relaciones | `RelationGraph` | Vista de solo lectura de relaciones del mundo y libres, centrada en una entidad. |

## Sesiones, diario y planificación

| Término (ES) | Code name | Definición |
|--------------|-----------|------------|
| Sesión | `Session` | Una partida concreta dentro de una campaña, con fecha y participantes. |
| Vista de sesión activa | `ActiveSessionView` | Pantalla para dirigir: reúne lo existente en paneles que se muestran u ocultan. Sin datos propios. |
| Captura rápida | `QuickCapture` | Crear un PNJ con su nombre y una nota de interacción opcional, en segundos. |
| Diario | `Journal` | Registro de lo ocurrido en las sesiones: acontecimientos y narrativa. |
| Acontecimiento | `StoryEvent` | Hecho breve ocurrido en la partida (historia). Se nombra así para no confundirlo con un evento de dominio, que ADR-0002 excluye. |
| Narrativa de sesión | `SessionNarrative` | Relato opcional en prosa de una sesión. |
| Cronología | `Timeline` | Acontecimientos ordenados por sesión, con fecha del mundo opcional en texto libre. |
| Asunto pendiente | `PendingThread` | Promesa, misterio, amenaza o consecuencia narrativa por retomar. Estados: idea, abierto, resuelto, descartado. No es una tarea. |
| Escena preparada | `Scene` | Situación planificada (premisa, ubicación, participantes, ganchos, comodines). Existe sin sesión. Estados: preparada, jugada, descartada. |
| Gancho | `Hook` | Texto en una escena que invita a los jugadores a entrar en ella. No es una entidad. |
| Comodín | `Fallback` | Recurso preparado para cuando los jugadores se pierden. Texto en una escena; no es una entidad. |
| Arco | `StoryArc` | Agrupación ligera de escenas, entidades y asuntos pendientes en torno a un conflicto. Estados: activo, cerrado. |

## Mapas y recursos

| Término (ES) | Code name | Definición |
|--------------|-----------|------------|
| Mapa | `Map` | Imagen importada con chinchetas y una etiqueta libre (región, ciudad, mazmorra…). Privado o presentable. |
| Chincheta | `MapPin` | Punto de un mapa que abre una ubicación, otro mapa o una escena. |
| Modo presentación | `PresentationMode` | Muestra un mapa o retrato limpio, sin secretos, a pantalla completa para la mesa. |
| Imagen de campaña | `CampaignImage` | Imagen subida a una campaña y reutilizable entre sus entidades. |
| Asset | `Asset` | Recurso de la futura biblioteca global (imagen, mapa, música, efecto). Fuera del MVP. |
| Capa | `MapLayer` | Nivel de un mapa del futuro constructor de mazmorras (F21). Fuera del MVP. |

## Mesa, reglas e infraestructura

| Término (ES) | Code name | Definición |
|--------------|-----------|------------|
| Anfitrión | `TableHost` | Backend en el ordenador del DM que sirve la app y, desde M2, da servicio en red local a los móviles (ADR-0004). |
| Mensaje privado | `PrivateMessage` | Mensaje breve entre el DM y uno o varios jugadores (carta, susurro, visión…). M2. |
| Aventura breve | `ShortAdventure` | Mini aventura con finales definidos y test de respuestas cerradas para un jugador ausente. M2. |
| Sistema de reglas | `RuleSystem` | Puerto que expone las reglas del juego (5e SRD; ADR-0005). |
| Homebrew | `HomebrewLayer` | Capa de reglas propias sobre un sistema base. |
| Funcionalidad / módulo | `FeatureModule` | Pieza de la suite. En el MVP todas están activas. |
| Encuentro | `Encounter` | Fuera del MVP; sin definir. |
| Iniciativa | `Initiative` | Fuera del MVP; sin definir. |
| Tirada | `Roll` | Fuera del MVP; sin definir. |
