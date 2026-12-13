# Formato de paquete de campaña (versión 2)

Este documento describe el formato de los paquetes `.zip` que exporta e importa la aplicación. Una campaña es
una carpeta de ficheros Markdown con una cabecera YAML, para leerla y editarla en cualquier editor. Quien
quiera traducir una campaña existente a este formato (a mano o con una herramienta) puede hacerlo con este
documento y con `esquema.json`, un JSON Schema de las cabeceras. Los dos son iguales en todas las
exportaciones de una misma versión de la aplicación.


## Estructura del paquete

Un `.zip` con estos ficheros; una carpeta sin nada que guardar no se incluye.

- `Campaña.md`, `FORMATO.md` y `esquema.json` en la raíz.
- `pjs/`: un `.md` por personaje jugador (`tipo: pj`).
- `pnjs/`: un `.md` por personaje no jugador (`tipo: pnj`).
- `ubicaciones/`: un `.md` por ubicación (`tipo: ubicacion`).
- `organizaciones/`: un `.md` por organización (`tipo: organizacion`).
- `informacion/`: un `.md` por elemento de información (`tipo: informacion`).
- `clases/`: un `.md` por clase u oficio (`tipo: clase`).
- `conceptos/`: un `.md` por concepto del mundo (`tipo: concepto`).
- `objetos/`: un `.md` por objeto (`tipo: objeto`).
- `imagenes/`: cada imagen con sus bytes originales y la extensión de su formato.

## Cómo elegir el tipo

Para traducir una campaña, decide primero qué es cada pieza. Cada cosa se escribe una sola vez, en el tipo que le
corresponde, y las demás la enlazan.

**¿Entidad o información?** Una entidad es algo con nombre propio al que se vuelve: alguien, un sitio, un grupo,
una cosa. Una información es una frase o un texto que dice algo sobre una o varias entidades.

| Si la pieza es… | Escribe | Ejemplo |
|---|---|---|
| Alguien que actúa o a quien se conoce, también una divinidad | `pnj` (o `pj` si lo lleva un jugador) | Elira; Sehren, con el rol «divinidad» |
| Un grupo con miembros, también un culto, una familia o un gobierno | `organizacion` | La orden que venera a Sehren; el reino de Veyra |
| Un sitio al que se puede ir | `ubicacion` | Puerto Gris; la región de Veyra |
| Una cosa concreta que alguien puede tener o que está en un sitio | `objeto` | La Aguja del Alba; un cargamento de lingotes |
| Un oficio o una clase de personaje | `clase` | Herrero |
| Una idea del mundo sin miembros ni lugar: idioma, cultura, doctrina, tradición, material, hecho histórico | `concepto` | La Lengua de las Mareas; el vidrio del que están hechos los lingotes |
| Algo que se afirma, se sabe, se sospecha o se cuenta | `informacion` | «El faro se apagó la noche del temporal» |

Casos que suelen confundirse:

- **Concepto u objeto.** El material es un concepto; la pieza hecha de él, un objeto. Si se puede robar, es un objeto.
- **Concepto o información.** El concepto es el tema; lo que se afirma sobre él es una información con `sobre`. Lo
  que cualquiera sabe de él va en su `## Conocimiento común`.
- **Concepto u organización.** Si alguien puede ser miembro, es una organización. Una tradición que practican
  muchas familias es un concepto.
- **Dos cosas con un nombre.** Un reino y su región son dos entidades: una organización y una ubicación. Dos del
  mismo tipo se separan con `distintivo`; una clase no lo tiene, así que cada una necesita un nombre distinto.
- **Información suelta o descripción.** Lo que describe a una sola entidad va en su `## Descripción` (en un PJ,
  `## Descripción corta`). Un dato que se puede descubrir, que une a varias entidades
  o que puede ser falso (`rumor: true`) es una información.
- **Secretos.** Lo que solo debe saber quien dirige va en `## Secreto (solo DM)`, que tienen los PNJs, las
  ubicaciones, las organizaciones, los conceptos y los objetos. Un PJ, una clase y una información no tienen esa
  sección: su secreto se escribe como una información con `sobre`.

**¿Cómo se conectan dos entidades?** Usa la primera opción que sirva:

1. **Una clave propia**, si existe para ese par: `dentro_de`, `frecuenta`, `conoce`, `miembro_de`, `opera_en`,
   `tiene`, `esta_en`, `clases`, `especializacion_de`, `actitudes`, `sobre`.
2. **Una relación libre** (`relaciones`), si la conexión importa por sí misma y ninguna clave la dice: «hermana de»,
   «obispo de», «reclama». Se escribe solo en uno de los dos ficheros; `etiqueta_inversa` es su lectura desde el otro.
3. **Una mención**, si un texto solo nombra a la otra entidad.

**En caso de duda:**

- Entre una entidad y una frase, escribe la frase como información y menciona en ella lo que ya exista.
- Entre dos tipos, elige el de la tabla que describa para qué sirve la pieza en la partida.
- Entre una clave propia y una relación libre, elige la relación libre: no afirma más de lo que dice la campaña.
- **No inventes nada para rellenar un campo.** Toda clave no obligatoria se puede dejar fuera. Si la campaña no
  dice dónde está un objeto, no lleva `esta_en`; si no dice el estado de un PNJ, no lleva `estado_narrativo`.
- Lo que no encaje en ninguna parte se conserva como información con `borrador: true`.


## Nombres de fichero

- Cada fichero se llama como su entidad: `<nombre>.md`. Una información usa su título o, si no lo tiene, las
  primeras palabras de su texto (hasta 60 caracteres, cortadas en una palabra).
- Si dos ficheros de una carpeta se llamarían igual (sin distinguir mayúsculas), cada uno toma su
  distintivo: `<nombre> (<distintivo>).md`; si aún se repite, se añade ` (2)`, ` (3)`… por orden de id.
- Los caracteres no válidos en Windows, macOS o Linux (`\ / : * ? " < > |` y los de control) se sustituyen
  por `-`; se quitan los puntos y espacios del principio y del final y el nombre se corta a 100 caracteres.
  Un nombre que se queda vacío es `sin nombre`.

## Cabecera

- La cabecera YAML va entre dos líneas `---` al principio del fichero. `id` es el UUID de la entidad (si falta,
  la importación crea una entidad nueva) y `tipo` dice qué es (`pj`, `pnj`, `ubicacion`, `organizacion`,
  `informacion`, `clase`, `concepto`, `objeto`); debe coincidir con la carpeta.
- Las claves están en español; una clave sin valor se deja fuera, y un sí/no falso también (salvo `activo`).
- Los valores enumerados son las etiquetas de la interfaz en minúsculas, con `_` para los espacios.
- Las fechas son ISO 8601 en UTC (`2026-12-08T10:00:00Z`). Si falta `creado` o `modificado`, se usa la hora de
  importar.
- Una referencia (a una ubicación, una clase, un PJ, una imagen…) es la ruta del fichero desde la raíz del
  paquete (`pnjs/Elira.md`); la importación acepta también una ruta relativa al fichero (`../pnjs/Elira.md`) o
  el id de la entidad. Una referencia a algo que no está en el paquete es un aviso: el vínculo no se crea.
- Cada vínculo y cada relación se escribe una vez, en la cabecera de su origen. Cuando un PJ destaca un vínculo,
  se escribe como una entrada con `destino` y `destacada_por`.
- Cada entrada de una lista de vínculos (`conoce`, `frecuenta`, `miembro_de`, `opera_en`, `sobre`, `clases`,
  `especializacion_de`, `actitudes`, `relaciones`) empieza por `id`, el UUID del vínculo. Si falta (o la entrada es solo una ruta), la
  importación crea uno; un `id` repetido en el paquete es un error de los ficheros que lo tienen.
- `tiene` (en el fichero de un PJ o un PNJ, hacia un objeto) y `esta_en` (en el fichero de un objeto, hacia una
  ubicación) admiten además `cantidad` y `unidad`, ambas opcionales. La `cantidad` es un número decimal mayor
  que cero, con punto, de hasta 12 cifras antes del punto y 6 después; se conserva tal cual se escribe
  (`2.50` sigue siendo `2.50`). La `unidad` es un texto de 1 a 20 caracteres.

## Cuerpo

- Cada texto libre es una sección con un encabezado de nivel 2 (`## Descripción`), en el orden de la ficha. El
  texto de una información no lleva encabezado. El secreto va en su propia sección, `## Secreto (solo DM)`.
- Cada tipo tiene solo las secciones de su lista («Secciones del cuerpo»). Un encabezado que no está en ella no
  abre una sección: se queda, sin aviso, como texto de la sección anterior. Por eso un secreto escrito en un
  tipo sin `## Secreto (solo DM)` acabaría en la sección de antes.
- Una línea de un texto que sea igual a un encabezado del formato se escribe con una `\` delante para que no se
  lea como encabezado; la importación quita esa `\`.
- Con retrato, el cuerpo empieza por `![Retrato](ruta)` para que los editores lo muestren; la importación lo
  ignora (el retrato es la clave `retrato`).
- Una mención de otra entidad es un enlace Markdown relativo cuyo texto es el que la mención muestra.
  Al importar, en las secciones que admiten menciones, un enlace a un fichero de entidad del paquete, o a un enlace que lleve el id de una entidad
  del paquete en lugar de su ruta, vuelve a ser una mención; cualquier otro enlace se queda como está. Una
  mención a algo ausente queda como texto, con un aviso. Hay dos clases de mención:
  - Si el texto del enlace es el nombre de la entidad (sin distinguir mayúsculas ni tildes), la mención
    sigue al nombre: si la entidad cambia de nombre, la mención lo muestra. Ejemplo:
    `[Elira](../pnjs/Elira.md)`.
  - Si el texto es otro, la mención muestra ese texto propio aunque la entidad cambie de nombre. Ejemplo:
    `[la herrera](../pnjs/Elira.md)`.
- Un alias es una palabra o frase de un texto con la que se conoce a la entidad, escrita
  `[la Hermandad]{.alias}`. Puede llevar negrita dentro (`[la **Hermandad**]{.alias}`), no una mención, y
  en el alias se escriben con `\` delante un `]` o una `\`. La importación lo conserva tal cual; la
  aplicación busca la entidad por él. Una marca de alias vacía no es un alias.
- El conocimiento común de una ubicación, una organización, una clase o un concepto es la sección `## Conocimiento común`.
  Un PJ con copias tiene la lista `sabe` en la cabecera (origen, nombre del origen cuando se copió, fecha de
  copia) y la sección `## Lo que sabe` con una subsección `### [Nombre](ruta)` por copia. Si el origen ya no
  existe, la entrada lleva `origen_id` en vez de `origen` y la subsección solo el nombre. Si una copia ya no
  coincide con su origen no se escribe: se calcula al importar.
- Cada fichero termina con `## Vínculos (generado: se ignora al importar)`, que lista como enlaces cada vínculo
  y relación de la entidad, en los dos sentidos, y los ficheros que la mencionan, una por línea:
  `- <lectura>: [Nombre (distintivo)](ruta)`. Una relación libre sin etiqueta inversa se lee en el fichero de
  su destino como en la aplicación: `- [Elira](Elira.md) → hermana de`. Se ignora al importar.

## Qué hace la importación

- **Acepta** todo lo que dice el paquete, editado a mano o no: textos, claves, vínculos y relaciones. Un fichero
  sin `id` es una entidad nueva; un fichero que falta es una entidad que no existe. Siempre crea una campaña
  nueva (si ya hay una con ese nombre, `<nombre> (importada)`, `(importada 2)`…). Lee las versiones 1 y 2 del
  formato; la 2 añade el tipo `concepto` (carpeta `conceptos/`), la descripción de las clases, la clave
  `especializacion_de` de una clase y el tipo `objeto` (carpeta `objetos/`).
- **Ignora con aviso**: una clave desconocida, un fichero fuera de la estructura o que no sea `.md` en una
  carpeta de entidades, una referencia a algo ausente, dos imágenes con los mismos bytes (se importa una) y
  `alcance: parcial`.
- **Ignora sin aviso**: la sección de vínculos generada, la línea del retrato, `FORMATO.md` y `esquema.json`.
- **Rechaza** (no se crea nada, y se listan todos los errores con fichero y línea): un fichero que no es `.zip`
  o está dañado, la falta de `Campaña.md`, una versión del formato más nueva, una cabecera que no es YAML
  válido, una clave obligatoria que falta o un valor no admitido, dos ficheros con el mismo id, dos entidades
  de un tipo con el mismo nombre y distintivo, una clase que es especialización de sí misma o de algo que no
  es una clase, especializaciones que forman un ciclo, un `sobre` que apunta a un tipo que no admite, un
  bloque de conocimiento común de más de 20 000 caracteres, una `cantidad` que no es válida o una `unidad` de
  más de 20 caracteres, un `tiene` que no apunta a un objeto o está en un fichero que no es de un PJ ni de un
  PNJ, un `esta_en` que no apunta a una ubicación, dos entradas de `tiene` o de `esta_en` para el mismo par, una imagen que no es PNG, JPEG o WebP o pasa de
  10 MB, una ruta que sale del paquete y un paquete de más de 1 GB.

## Campaña.md

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `formato` | texto | sí |  | Versión del formato; esta aplicación escribe la 2 y lee la 1 y la 2. |
| `alcance` | uno de los valores | no | `completa`, `parcial` | «completa» (toda la campaña) o «parcial»; se importa igual, con un aviso si es parcial. |
| `nombre` | texto | sí |  | Nombre de la campaña. |
| `imagenes` | lista de entradas | no |  | Las imágenes de la campaña, usadas o no. |

El cuerpo de `Campaña.md` tiene `## Descripción` (la descripción de la campaña) y `## Índice` (generado).

## `tipo: pj` (carpeta `pjs/`)

Claves de la cabecera, además de `id` (UUID; si falta, la importación crea uno) y `tipo` (obligatoria):

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `nombre` | texto | sí |  | Nombre del PJ. |
| `distintivo` | texto | no |  | Distintivo que separa a PJs con el mismo nombre. |
| `jugador` | texto | no |  | Nombre de la persona que lo juega. |
| `activo` | sí o no (`true`/`false`) | no |  | Si el PJ está activo; si falta, está activo. |
| `roles` | lista de textos | no |  | Roles libres del PJ. |
| `retrato` | imagen | no |  | Imagen del retrato, de la carpeta imagenes/. |
| `conoce` | lista de referencias | no |  | Ubicaciones que el PJ conoce. Una ruta o una entrada con «id», «destino» y «destacada_por». |
| `miembro_de` | lista de referencias | no |  | Organizaciones de las que es miembro. Una ruta o una entrada con «id», «destino» y «destacada_por». |
| `clases` | lista de referencias | no |  | Clases u oficios del personaje. Una ruta o una entrada con «id», «destino» y «destacada_por». |
| `tiene` | lista de referencias | no |  | Objetos que el PJ o el PNJ tiene, con cantidad y unidad opcionales. Una ruta o una entrada con «id», «destino», «cantidad» y «unidad». |
| `relaciones` | lista de entradas | no |  | Relaciones libres con otras entidades, escritas en el fichero de su origen. |
| `sabe` | lista de entradas | no |  | Copias que tiene el PJ; el texto está en la sección «Lo que sabe». |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la hora de creación. |

Campos de cada entrada de `conoce`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |

Campos de cada entrada de `miembro_de`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |

Campos de cada entrada de `clases`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |

Campos de cada entrada de `tiene`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `cantidad` | texto | no |  | Cantidad positiva, con punto decimal, hasta 12 cifras y 6 decimales; se conserva tal cual. |
| `unidad` | texto | no |  | Unidad libre, de 1 a 20 caracteres. |

Campos de cada entrada de `relaciones`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `etiqueta` | texto | sí |  | Etiqueta de la relación (hasta 80 caracteres). |
| `etiqueta_inversa` | texto | no |  | Etiqueta leída desde el destino. |
| `categorias` | lista de textos | no |  | Categorías (hasta 40 caracteres cada una). |
| `vigencia` | uno de los valores | no | `vigente`, `pasada`, `futura` | Cuándo vale la relación; sin valor es «sin indicar». |
| `borrador` | sí o no (`true`/`false`) | no |  | Si la relación todavía no es canon. |
| `destacada` | sí o no (`true`/`false`) | no |  | Si el DM la destaca. |
| `descripcion` | texto largo | no |  | Descripción de la relación. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la de creación. |

Campos de cada entrada de `sabe`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `origen` | referencia | no |  | Fichero de la ubicación, organización, clase o concepto del que se copió. |
| `origen_id` | texto | no |  | Id del origen cuando ya no existe en la campaña (sin «origen»). |
| `nombre_origen` | texto | sí |  | Nombre del origen cuando se hizo la copia. |
| `copiado` | fecha ISO 8601 en UTC | sí |  | Cuándo se hizo la copia (ISO 8601, UTC). |

Secciones del cuerpo, en este orden:

- `## Descripción corta`: Descripción corta del PJ.
- `## Vínculos`: Vínculos del PJ con el mundo, en texto libre.
- `## Lo que sabe`: Una subsección por copia, con el texto copiado.
- `## Vínculos (generado: se ignora al importar)`: generada; se ignora al importar.

### Ejemplo de `tipo: pj`

```markdown
---
id: 0197a000-0000-7000-8000-000000000007
tipo: pj
nombre: Kael
jugador: Marta
activo: true
roles: [pícaro]
conoce:
  - id: 0197a000-0000-7000-8000-000000000025
    destino: ubicaciones/Puerto Gris.md
miembro_de:
  - id: 0197a000-0000-7000-8000-000000000028
    destino: organizaciones/Gremio de Mercaderes.md
    destacada_por: [pjs/Kael.md]
sabe:
  - origen: organizaciones/Gremio de Mercaderes.md
    nombre_origen: Gremio de Mercaderes
    copiado: 2026-01-20T21:15:00Z
creado: 2026-01-10T10:00:00Z
modificado: 2026-02-01T18:30:00Z
---

## Descripción corta

Un pícaro del puerto.

## Vínculos

Le debe la vida a [Varo](../pnjs/Varo.md).

## Lo que sabe

### [Gremio de Mercaderes](<../organizaciones/Gremio de Mercaderes.md>)

Comercian con sal y especias.

## Vínculos (generado: se ignora al importar)

- actitud de: [Varo](../pnjs/Varo.md)
- conoce: [Puerto Gris](<../ubicaciones/Puerto Gris.md>)
- menciona: [Varo](../pnjs/Varo.md)
- miembro de: [Gremio de Mercaderes](<../organizaciones/Gremio de Mercaderes.md>)
```

## `tipo: pnj` (carpeta `pnjs/`)

Claves de la cabecera, además de `id` (UUID; si falta, la importación crea uno) y `tipo` (obligatoria):

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `nombre` | texto | sí |  | Nombre del PNJ. |
| `distintivo` | texto | no |  | Distintivo que separa a PNJs con el mismo nombre. |
| `roles` | lista de textos | no |  | Roles libres del PNJ. |
| `relacion_con_la_party` | uno de los valores | no | `desconocido`, `aliado`, `acompañante`, `ex-acompañante`, `enemigo` | Relación del PNJ con la party; sin valor es «sin indicar». |
| `estado_narrativo` | uno de los valores | no | `vivo`, `herido`, `desaparecido`, `muerto` | Estado narrativo del PNJ; sin valor es «sin indicar». |
| `retrato` | imagen | no |  | Imagen del retrato, de la carpeta imagenes/. |
| `frecuenta` | lista de referencias | no |  | Ubicaciones que el PNJ frecuenta. Una ruta o una entrada con «id», «destino» y «destacada_por». |
| `miembro_de` | lista de referencias | no |  | Organizaciones de las que es miembro. Una ruta o una entrada con «id», «destino» y «destacada_por». |
| `clases` | lista de referencias | no |  | Clases u oficios del personaje. Una ruta o una entrada con «id», «destino» y «destacada_por». |
| `tiene` | lista de referencias | no |  | Objetos que el PJ o el PNJ tiene, con cantidad y unidad opcionales. Una ruta o una entrada con «id», «destino», «cantidad» y «unidad». |
| `actitudes` | lista de entradas | no |  | Actitudes del PNJ hacia los PJs; sin entrada es «sin indicar». |
| `relaciones` | lista de entradas | no |  | Relaciones libres con otras entidades, escritas en el fichero de su origen. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la hora de creación. |

Campos de cada entrada de `frecuenta`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |

Campos de cada entrada de `miembro_de`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |

Campos de cada entrada de `clases`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |

Campos de cada entrada de `tiene`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `cantidad` | texto | no |  | Cantidad positiva, con punto decimal, hasta 12 cifras y 6 decimales; se conserva tal cual. |
| `unidad` | texto | no |  | Unidad libre, de 1 a 20 caracteres. |

Campos de cada entrada de `actitudes`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `pj` | referencia | sí |  | PJ. |
| `actitud` | uno de los valores | sí | `confía`, `neutral`, `desconfía`, `hostil` | Actitud del PNJ hacia el PJ. |
| `nota` | texto | no |  | Nota sobre la actitud (hasta 500 caracteres). |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |

Campos de cada entrada de `relaciones`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `etiqueta` | texto | sí |  | Etiqueta de la relación (hasta 80 caracteres). |
| `etiqueta_inversa` | texto | no |  | Etiqueta leída desde el destino. |
| `categorias` | lista de textos | no |  | Categorías (hasta 40 caracteres cada una). |
| `vigencia` | uno de los valores | no | `vigente`, `pasada`, `futura` | Cuándo vale la relación; sin valor es «sin indicar». |
| `borrador` | sí o no (`true`/`false`) | no |  | Si la relación todavía no es canon. |
| `destacada` | sí o no (`true`/`false`) | no |  | Si el DM la destaca. |
| `descripcion` | texto largo | no |  | Descripción de la relación. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la de creación. |

Secciones del cuerpo, en este orden:

- `## Descripción`: Descripción del PNJ.
- `## Motivaciones`: Motivaciones del PNJ. No admite menciones: un enlace se queda escrito como texto.
- `## Secreto (solo DM)`: Parte secreta del PNJ, solo para el DM.
- `## Vínculos (generado: se ignora al importar)`: generada; se ignora al importar.

### Ejemplo de `tipo: pnj`

```markdown
---
id: 0197a000-0000-7000-8000-000000000005
tipo: pnj
nombre: Elira
distintivo: la herrera
roles: [herrera]
relacion_con_la_party: aliado
estado_narrativo: vivo
retrato: imagenes/elira.png
frecuenta:
  - id: 0197a000-0000-7000-8000-000000000021
    destino: ubicaciones/Puerto Gris.md
miembro_de:
  - id: 0197a000-0000-7000-8000-000000000022
    destino: organizaciones/Gremio de Mercaderes.md
clases:
  - id: 0197a000-0000-7000-8000-000000000023
    destino: clases/Herrero.md
relaciones:
  - id: 0197a000-0000-7000-8000-000000000027
    destino: pnjs/Varo.md
    etiqueta: hermana de
    etiqueta_inversa: hermano de
    categorias: [parentesco]
    vigencia: vigente
    descripcion: Crecieron en el puerto.
    creado: 2026-01-10T10:00:00Z
    modificado: 2026-02-01T18:30:00Z
creado: 2026-01-10T10:00:00Z
modificado: 2026-02-01T18:30:00Z
---

![Retrato](../imagenes/elira.png)

## Descripción

Vive en [Puerto Gris](<../ubicaciones/Puerto Gris.md>).

## Motivaciones

Quiere reabrir la forja.

## Secreto (solo DM)

Debe dinero al Gremio.

## Vínculos (generado: se ignora al importar)

- clase: [Herrero](../clases/Herrero.md)
- frecuenta: [Puerto Gris](<../ubicaciones/Puerto Gris.md>)
- hermana de: [Varo](Varo.md)
- información: [El faro apagado](<../informacion/El faro apagado.md>)
- la mencionan: [El faro apagado](<../informacion/El faro apagado.md>)
- la mencionan: [Varo](Varo.md)
- menciona: [Puerto Gris](<../ubicaciones/Puerto Gris.md>)
- miembro de: [Gremio de Mercaderes](<../organizaciones/Gremio de Mercaderes.md>)
```

## `tipo: ubicacion` (carpeta `ubicaciones/`)

Claves de la cabecera, además de `id` (UUID; si falta, la importación crea uno) y `tipo` (obligatoria):

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `nombre` | texto | sí |  | Nombre de la ubicación. |
| `distintivo` | texto | no |  | Distintivo que separa ubicaciones con el mismo nombre. |
| `tipos` | lista de textos | no |  | Tipos libres de la ubicación (ciudad, taberna…). |
| `dentro_de` | referencia | no |  | Ubicación en la que está esta; sin valor, está en la raíz. |
| `relaciones` | lista de entradas | no |  | Relaciones libres con otras entidades, escritas en el fichero de su origen. |
| `conocimiento_comun_modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se escribió por última vez (ISO 8601, UTC); si falta, la hora de importar. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la hora de creación. |

Campos de cada entrada de `relaciones`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `etiqueta` | texto | sí |  | Etiqueta de la relación (hasta 80 caracteres). |
| `etiqueta_inversa` | texto | no |  | Etiqueta leída desde el destino. |
| `categorias` | lista de textos | no |  | Categorías (hasta 40 caracteres cada una). |
| `vigencia` | uno de los valores | no | `vigente`, `pasada`, `futura` | Cuándo vale la relación; sin valor es «sin indicar». |
| `borrador` | sí o no (`true`/`false`) | no |  | Si la relación todavía no es canon. |
| `destacada` | sí o no (`true`/`false`) | no |  | Si el DM la destaca. |
| `descripcion` | texto largo | no |  | Descripción de la relación. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la de creación. |

Secciones del cuerpo, en este orden:

- `## Descripción`: Descripción de la ubicación.
- `## Conocimiento común`: Lo que sabe todo el mundo de esta ubicación, organización, clase o concepto.
- `## Secreto (solo DM)`: Parte secreta de la ubicación, solo para el DM.
- `## Vínculos (generado: se ignora al importar)`: generada; se ignora al importar.

### Ejemplo de `tipo: ubicacion`

```markdown
---
id: 0197a000-0000-7000-8000-000000000003
tipo: ubicacion
nombre: Faro Viejo
tipos: [faro]
dentro_de: ubicaciones/Puerto Gris.md
creado: 2026-01-10T10:00:00Z
modificado: 2026-02-01T18:30:00Z
---

## Descripción

Los marineros lo llaman [el Faro]{.alias}. Una torre sin luz sobre los acantilados de [Puerto Gris](<Puerto Gris.md>).

## Vínculos (generado: se ignora al importar)

- dentro de: [Puerto Gris](<Puerto Gris.md>)
- la mencionan: [Aguja del Alba](<../objetos/Aguja del Alba.md>)
- menciona: [Puerto Gris](<Puerto Gris.md>)
```

## `tipo: organizacion` (carpeta `organizaciones/`)

Claves de la cabecera, además de `id` (UUID; si falta, la importación crea uno) y `tipo` (obligatoria):

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `nombre` | texto | sí |  | Nombre de la organización. |
| `distintivo` | texto | no |  | Distintivo que separa organizaciones con el mismo nombre. |
| `tipos` | lista de textos | no |  | Tipos libres de la organización (gremio, culto…). |
| `opera_en` | lista de referencias | no |  | Ubicaciones donde opera la organización. Una ruta o una entrada con «id», «destino» y «destacada_por». |
| `relaciones` | lista de entradas | no |  | Relaciones libres con otras entidades, escritas en el fichero de su origen. |
| `conocimiento_comun_modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se escribió por última vez (ISO 8601, UTC); si falta, la hora de importar. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la hora de creación. |

Campos de cada entrada de `opera_en`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |

Campos de cada entrada de `relaciones`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `etiqueta` | texto | sí |  | Etiqueta de la relación (hasta 80 caracteres). |
| `etiqueta_inversa` | texto | no |  | Etiqueta leída desde el destino. |
| `categorias` | lista de textos | no |  | Categorías (hasta 40 caracteres cada una). |
| `vigencia` | uno de los valores | no | `vigente`, `pasada`, `futura` | Cuándo vale la relación; sin valor es «sin indicar». |
| `borrador` | sí o no (`true`/`false`) | no |  | Si la relación todavía no es canon. |
| `destacada` | sí o no (`true`/`false`) | no |  | Si el DM la destaca. |
| `descripcion` | texto largo | no |  | Descripción de la relación. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la de creación. |

Secciones del cuerpo, en este orden:

- `## Descripción`: Descripción de la organización.
- `## Conocimiento común`: Lo que sabe todo el mundo de esta ubicación, organización, clase o concepto.
- `## Secreto (solo DM)`: Parte secreta de la organización, solo para el DM.
- `## Vínculos (generado: se ignora al importar)`: generada; se ignora al importar.

### Ejemplo de `tipo: organizacion`

```markdown
---
id: 0197a000-0000-7000-8000-000000000004
tipo: organizacion
nombre: Gremio de Mercaderes
tipos: [gremio]
opera_en:
  - id: 0197a000-0000-7000-8000-000000000020
    destino: ubicaciones/Puerto Gris.md
conocimiento_comun_modificado: 2026-02-01T18:30:00Z
creado: 2026-01-10T10:00:00Z
modificado: 2026-02-01T18:30:00Z
---

## Descripción

Comercian con sal y especias.

## Conocimiento común

Comercian con sal y especias.

## Secreto (solo DM)

Paga a la guardia.

## Vínculos (generado: se ignora al importar)

- miembros: [Kael](../pjs/Kael.md)
- miembros: [Elira (la herrera)](../pnjs/Elira.md)
- opera en: [Puerto Gris](<../ubicaciones/Puerto Gris.md>)
```

## `tipo: informacion` (carpeta `informacion/`)

Claves de la cabecera, además de `id` (UUID; si falta, la importación crea uno) y `tipo` (obligatoria):

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `titulo` | texto | no |  | Título; sin título, el nombre son las primeras palabras del texto. |
| `borrador` | sí o no (`true`/`false`) | no |  | Si todavía no es canon. |
| `rumor` | sí o no (`true`/`false`) | no |  | Si es una creencia o un rumor que puede ser falso. |
| `sobre` | lista de referencias | no |  | Entidades sobre las que trata la información. Una ruta o una entrada con «id», «destino» y «destacada_por». |
| `relaciones` | lista de entradas | no |  | Relaciones libres con otras entidades, escritas en el fichero de su origen. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la hora de creación. |

Campos de cada entrada de `sobre`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |

Campos de cada entrada de `relaciones`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `etiqueta` | texto | sí |  | Etiqueta de la relación (hasta 80 caracteres). |
| `etiqueta_inversa` | texto | no |  | Etiqueta leída desde el destino. |
| `categorias` | lista de textos | no |  | Categorías (hasta 40 caracteres cada una). |
| `vigencia` | uno de los valores | no | `vigente`, `pasada`, `futura` | Cuándo vale la relación; sin valor es «sin indicar». |
| `borrador` | sí o no (`true`/`false`) | no |  | Si la relación todavía no es canon. |
| `destacada` | sí o no (`true`/`false`) | no |  | Si el DM la destaca. |
| `descripcion` | texto largo | no |  | Descripción de la relación. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la de creación. |

Secciones del cuerpo, en este orden:

- el texto, sin encabezado: El texto de la información, sin encabezado; es obligatorio.
- `## Vínculos (generado: se ignora al importar)`: generada; se ignora al importar.

### Ejemplo de `tipo: informacion`

```markdown
---
id: 0197a000-0000-7000-8000-000000000008
tipo: informacion
titulo: El faro apagado
rumor: true
sobre:
  - id: 0197a000-0000-7000-8000-000000000024
    destino: pnjs/Elira.md
  - id: 0197a000-0000-7000-8000-000000000029
    destino: conceptos/Lengua de las Mareas.md
creado: 2026-01-10T10:00:00Z
modificado: 2026-02-01T18:30:00Z
---

Dicen que [Elira](../pnjs/Elira.md) sabe por qué se apagó el faro.

## Vínculos (generado: se ignora al importar)

- menciona: [Elira (la herrera)](../pnjs/Elira.md)
- sobre: [Lengua de las Mareas](<../conceptos/Lengua de las Mareas.md>)
- sobre: [Elira (la herrera)](../pnjs/Elira.md)
```

## `tipo: clase` (carpeta `clases/`)

Claves de la cabecera, además de `id` (UUID; si falta, la importación crea uno) y `tipo` (obligatoria):

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `nombre` | texto | sí |  | Nombre de la clase u oficio. |
| `especializacion_de` | lista de referencias | no |  | Clases de las que esta clase es especialización; solo se escribe en el fichero de la especialización. Una ruta o una entrada con «id» y «destino». |
| `relaciones` | lista de entradas | no |  | Relaciones libres con otras entidades, escritas en el fichero de su origen. |
| `conocimiento_comun_modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se escribió por última vez (ISO 8601, UTC); si falta, la hora de importar. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la hora de creación. |

Campos de cada entrada de `especializacion_de`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |

Campos de cada entrada de `relaciones`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `etiqueta` | texto | sí |  | Etiqueta de la relación (hasta 80 caracteres). |
| `etiqueta_inversa` | texto | no |  | Etiqueta leída desde el destino. |
| `categorias` | lista de textos | no |  | Categorías (hasta 40 caracteres cada una). |
| `vigencia` | uno de los valores | no | `vigente`, `pasada`, `futura` | Cuándo vale la relación; sin valor es «sin indicar». |
| `borrador` | sí o no (`true`/`false`) | no |  | Si la relación todavía no es canon. |
| `destacada` | sí o no (`true`/`false`) | no |  | Si el DM la destaca. |
| `descripcion` | texto largo | no |  | Descripción de la relación. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la de creación. |

Secciones del cuerpo, en este orden:

- `## Descripción`: Descripción de la clase u oficio.
- `## Conocimiento común`: Lo que sabe todo el mundo de esta ubicación, organización, clase o concepto.
- `## Vínculos (generado: se ignora al importar)`: generada; se ignora al importar.

### Ejemplo de `tipo: clase`

```markdown
---
id: 0197a000-0000-7000-8000-000000000011
tipo: clase
nombre: Forjador de ecos
especializacion_de:
  - id: 0197a000-0000-7000-8000-000000000031
    destino: clases/Herrero.md
conocimiento_comun_modificado: 2026-02-01T18:30:00Z
creado: 2026-01-10T10:00:00Z
modificado: 2026-02-01T18:30:00Z
---

## Descripción

Herreros que templan el metal con canciones.

## Conocimiento común

Cantan al forjar.

## Vínculos (generado: se ignora al importar)

- es especialización de: [Herrero](Herrero.md)
```

## `tipo: concepto` (carpeta `conceptos/`)

Claves de la cabecera, además de `id` (UUID; si falta, la importación crea uno) y `tipo` (obligatoria):

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `nombre` | texto | sí |  | Nombre del concepto. |
| `distintivo` | texto | no |  | Distintivo que separa conceptos con el mismo nombre. |
| `tipos` | lista de textos | no |  | Tipos libres del concepto (idioma, cultura, material…). |
| `relaciones` | lista de entradas | no |  | Relaciones libres con otras entidades, escritas en el fichero de su origen. |
| `conocimiento_comun_modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se escribió por última vez (ISO 8601, UTC); si falta, la hora de importar. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la hora de creación. |

Campos de cada entrada de `relaciones`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `etiqueta` | texto | sí |  | Etiqueta de la relación (hasta 80 caracteres). |
| `etiqueta_inversa` | texto | no |  | Etiqueta leída desde el destino. |
| `categorias` | lista de textos | no |  | Categorías (hasta 40 caracteres cada una). |
| `vigencia` | uno de los valores | no | `vigente`, `pasada`, `futura` | Cuándo vale la relación; sin valor es «sin indicar». |
| `borrador` | sí o no (`true`/`false`) | no |  | Si la relación todavía no es canon. |
| `destacada` | sí o no (`true`/`false`) | no |  | Si el DM la destaca. |
| `descripcion` | texto largo | no |  | Descripción de la relación. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la de creación. |

Secciones del cuerpo, en este orden:

- `## Descripción`: Descripción del concepto.
- `## Conocimiento común`: Lo que sabe todo el mundo de esta ubicación, organización, clase o concepto.
- `## Secreto (solo DM)`: Parte secreta del concepto, solo para el DM.
- `## Vínculos (generado: se ignora al importar)`: generada; se ignora al importar.

### Ejemplo de `tipo: concepto`

```markdown
---
id: 0197a000-0000-7000-8000-000000000010
tipo: concepto
nombre: Lengua de las Mareas
tipos: [idioma]
relaciones:
  - id: 0197a000-0000-7000-8000-000000000030
    destino: ubicaciones/Puerto Gris.md
    etiqueta: se habla en
    etiqueta_inversa: lengua de
conocimiento_comun_modificado: 2026-02-01T18:30:00Z
creado: 2026-01-10T10:00:00Z
modificado: 2026-02-01T18:30:00Z
---

## Descripción

Idioma de los pescadores de [Puerto Gris](<../ubicaciones/Puerto Gris.md>).

## Conocimiento común

Se habla en toda la costa.

## Secreto (solo DM)

Los contrabandistas lo usan como clave.

## Vínculos (generado: se ignora al importar)

- información: [El faro apagado](<../informacion/El faro apagado.md>)
- menciona: [Puerto Gris](<../ubicaciones/Puerto Gris.md>)
- se habla en: [Puerto Gris](<../ubicaciones/Puerto Gris.md>)
```

## `tipo: objeto` (carpeta `objetos/`)

Claves de la cabecera, además de `id` (UUID; si falta, la importación crea uno) y `tipo` (obligatoria):

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `nombre` | texto | sí |  | Nombre del objeto. |
| `distintivo` | texto | no |  | Distintivo que separa objetos con el mismo nombre. |
| `tipos` | lista de textos | no |  | Tipos libres del objeto (reliquia, arma, documento…). |
| `esta_en` | lista de referencias | no |  | Ubicaciones donde está el objeto, con cantidad y unidad opcionales. Una ruta o una entrada con «id», «destino», «cantidad» y «unidad». |
| `relaciones` | lista de entradas | no |  | Relaciones libres con otras entidades, escritas en el fichero de su origen. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la hora de creación. |

Campos de cada entrada de `esta_en`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `cantidad` | texto | no |  | Cantidad positiva, con punto decimal, hasta 12 cifras y 6 decimales; se conserva tal cual. |
| `unidad` | texto | no |  | Unidad libre, de 1 a 20 caracteres. |

Campos de cada entrada de `relaciones`:

| Clave | Tipo | Obligatoria | Valores | Descripción |
|---|---|---|---|---|
| `id` | texto | no |  | Id del vínculo (UUID); si falta, la importación crea uno. |
| `destino` | referencia | sí |  | Fichero de destino. |
| `etiqueta` | texto | sí |  | Etiqueta de la relación (hasta 80 caracteres). |
| `etiqueta_inversa` | texto | no |  | Etiqueta leída desde el destino. |
| `categorias` | lista de textos | no |  | Categorías (hasta 40 caracteres cada una). |
| `vigencia` | uno de los valores | no | `vigente`, `pasada`, `futura` | Cuándo vale la relación; sin valor es «sin indicar». |
| `borrador` | sí o no (`true`/`false`) | no |  | Si la relación todavía no es canon. |
| `destacada` | sí o no (`true`/`false`) | no |  | Si el DM la destaca. |
| `descripcion` | texto largo | no |  | Descripción de la relación. |
| `destacada_por` | lista de referencias | no |  | PJs que destacan este vínculo; deben ser uno de sus extremos. |
| `creado` | fecha ISO 8601 en UTC | no |  | Cuándo se creó (ISO 8601, UTC); si falta, la hora de importar. |
| `modificado` | fecha ISO 8601 en UTC | no |  | Cuándo se modificó por última vez (ISO 8601, UTC); si falta, la de creación. |

Secciones del cuerpo, en este orden:

- `## Descripción`: Descripción del objeto.
- `## Secreto (solo DM)`: Parte secreta del objeto, solo para el DM.
- `## Vínculos (generado: se ignora al importar)`: generada; se ignora al importar.

### Ejemplo de `tipo: objeto`

```markdown
---
id: 0197a000-0000-7000-8000-000000000012
tipo: objeto
nombre: Aguja del Alba
tipos: [reliquia]
creado: 2026-01-10T10:00:00Z
modificado: 2026-02-01T18:30:00Z
---

## Descripción

Aguja de plata que se guarda en [el faro](<../ubicaciones/Faro Viejo.md>).

## Secreto (solo DM)

Señala siempre hacia el faro apagado.

## Vínculos (generado: se ignora al importar)

- menciona: [Faro Viejo](<../ubicaciones/Faro Viejo.md>)
```

### Ejemplo de `Campaña.md`

```markdown
---
formato: 2
alcance: completa
nombre: La Costa Rota
imagenes:
  - id: 0197a000-0000-7000-8000-000000000009
    nombre: elira
    fichero: imagenes/elira.png
    subida: 2026-01-10T10:00:00Z
---

## Descripción

Una costa de naufragios y gremios.

## Índice

### PJs

- [Kael](pjs/Kael.md)

### PNJs

- [Elira (la herrera)](pnjs/Elira.md)
- [Varo](pnjs/Varo.md)

### Ubicaciones

- [Faro Viejo](<ubicaciones/Faro Viejo.md>)
- [Puerto Gris](<ubicaciones/Puerto Gris.md>)

### Organizaciones

- [Gremio de Mercaderes](<organizaciones/Gremio de Mercaderes.md>)

### Información

- [El faro apagado](<informacion/El faro apagado.md>)

### Clases

- [Forjador de ecos](<clases/Forjador de ecos.md>)
- [Herrero](clases/Herrero.md)

### Conceptos del mundo

- [Lengua de las Mareas](<conceptos/Lengua de las Mareas.md>)

### Objetos

- [Aguja del Alba](<objetos/Aguja del Alba.md>)
```

## Un paquete mínimo

Un paquete completo, escrito a mano, sin ids ni fechas: la importación los crea. No hacen falta `FORMATO.md`, `esquema.json` ni
las secciones generadas. Las referencias y las menciones son rutas. Cada título es la ruta del fichero en el `.zip`.

### `Campaña.md`

```markdown
---
formato: 2
nombre: El faro apagado
---

## Descripción

Un puerto, una forja cerrada y un faro que nadie enciende.
```

### `ubicaciones/Puerto Gris.md`

```markdown
---
tipo: ubicacion
nombre: Puerto Gris
tipos: [puerto]
---

## Descripción

Un puerto de muelles encalados.
```

### `ubicaciones/Faro Viejo.md`

```markdown
---
tipo: ubicacion
nombre: Faro Viejo
tipos: [faro]
dentro_de: ubicaciones/Puerto Gris.md
---

## Descripción

Los marineros lo llaman [la Vela]{.alias}. Lleva años apagado sobre [Puerto Gris](<Puerto Gris.md>).

## Secreto (solo DM)

Alguien guarda sal de contrabando bajo la escalera.
```

### `objetos/Lingotes de hierro.md`

```markdown
---
tipo: objeto
nombre: Lingotes de hierro
tipos: [mercancía]
esta_en:
  - destino: ubicaciones/Puerto Gris.md
    cantidad: 120
    unidad: kg
---
```

### `pnjs/Elira.md`

```markdown
---
tipo: pnj
nombre: Elira
roles: [herrera]
frecuenta: [ubicaciones/Puerto Gris.md]
tiene:
  - destino: objetos/Lingotes de hierro.md
    cantidad: 2.5
    unidad: kg
relaciones:
  - destino: pnjs/Varo.md
    etiqueta: hermana de
    etiqueta_inversa: hermano de
    categorias: [parentesco]
---

## Motivaciones

Quiere reabrir la forja de su padre.
```

### `pnjs/Varo.md`

```markdown
---
tipo: pnj
nombre: Varo
---

## Descripción

Descarga barcos en [el puerto](<../ubicaciones/Puerto Gris.md>).
```

### `informacion/Luces en el faro.md`

```markdown
---
tipo: informacion
titulo: Luces en el faro
rumor: true
sobre: [ubicaciones/Faro Viejo.md]
---

Dicen que [Varo](../pnjs/Varo.md) sube de noche al [Faro Viejo](<../ubicaciones/Faro Viejo.md>).
```
