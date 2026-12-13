// SPDX-License-Identifier: AGPL-3.0-or-later
// Text of a document: the rows of its tables cannot be wrapped.
@file:Suppress("MaxLineLength")

package io.github.ertyio.suiterol.features.portability.domain

/**
 * The hand-written parts of `FORMATO.md` for whoever translates a campaign to the format, a person or an AI (spec 018
 * FR-010, FR-011): how to choose the type of each piece, and a minimal package without ids or dates.
 */
internal object FormatGuide {
    /** The heading of the minimal package, the last section of the document. */
    const val MINIMAL_HEADING = "## Un paquete mínimo"

    val CHOOSING =
        """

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

        """.trimIndent() + "\n"

    val MINIMAL =
        """

        $MINIMAL_HEADING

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
        """.trimIndent() + "\n"
}
