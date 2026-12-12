# Audiencia

> A quién se dirige la suite, en qué situación la usa y a quién no se dirige por ahora. Sirve para decidir el
> alcance, diseñar la interfaz y auditar lo construido. Reúne lo ya decidido; el resumen está en
> `introduction.md` §2. Un cambio de audiencia lo decide el propietario y se hace aquí y en ese resumen.

## 1. En una frase

Personas que dirigen campañas **presenciales** de **D&D 5e** con **aventuras propias**, normalmente en **mundos
existentes**, que disfrutan construyendo y planificando y quieren encontrar lo preparado en la mesa y recordar
lo ocurrido.

## 2. Audiencia principal: dos perfiles de DM

Tienen la **misma importancia**. Son formas de trabajar, no tipos excluyentes: una misma persona puede reunir
las dos.

| | Constructor de mundos | Planificador narrativo |
|---|---|---|
| **Qué hace** | Crea y organiza PNJs, lugares, organizaciones, conceptos y secretos | Prepara escenas probables, motivaciones, ganchos, comodines y arcos |
| **Qué necesita** | Escribir una cosa una vez y encontrarla desde cualquier contexto | Recuperar decisiones y consecuencias para preparar lo siguiente |
| **Para qué es la referencia** | Organización, búsqueda y navegación | Planificación y continuidad |
| **Cuándo lo cubre el MVP** | Sobre todo M1a | Sobre todo M1b |

### Rasgos comunes

- **Experiencia:** principiantes y expertos. La app no puede dar por supuesto que se domina el oficio de DM ni
  estorbar a quien ya tiene su método.
- **Campañas:** empiezan campañas nuevas y disfrutan las largas, donde más se acumulan promesas, secretos y
  consecuencias.
- **Improvisación:** es una necesidad incidental de ambos, no un perfil. Se atiende con captura rápida y
  búsqueda, sin diseñar la app alrededor de ella.
- **Creación:** disfrutan parte de la preparación. Les sobra el trabajo administrativo, no el creativo.
- **Herramientas:** ya usan papel, wikis, documentos, VTT o mensajería. La app convive con ellas, y esa
  alternativa habitual es la vara de medir.

## 3. En qué situación usan la app

| Momento | Situación | Qué implica |
|---------|-----------|-------------|
| **Antes** | Con tiempo, en su ordenador | Interfaz completa: crear, relacionar, explorar |
| **Durante** | En la mesa, con la atención en los jugadores; el ordenador puede usarse solo a ratos | Encontrar y capturar sin clasificar; nada que compita con la mesa |
| **Después** | Con el recuerdo reciente y pocas ganas de papeleo | Consolidar con pocos pasos |

Los datos están en el ordenador del DM y la app funciona sin internet ni IA.

## 4. Audiencia secundaria: los jugadores (M2)

- Usarán el navegador del móvil, sin cuenta, para consultas breves: el diario de su PJ y mensajes privados.
- En el MVP **no usan la app**. Como mucho, ven lo que el DM les muestra.
- Sus necesidades ya condicionan el modelo (conocimiento por personaje, diario que no se reescribe), pero no la
  interfaz de M1.

## 5. A quién no se dirige por ahora

| Quién | Situación |
|-------|-----------|
| DM que sobre todo improvisa y prepara poco | No es un perfil prioritario: se valoró al principio y se sustituyó por el planificador narrativo |
| DM de aventuras publicadas | Más adelante, sin hito |
| Mesas que juegan en remoto o buscan un VTT | Fuera del producto |
| Mesas de otros sistemas | Después del MVP (ADR-0005) |
| Quien busca hojas de personaje completas | Fuera del producto |

Que alguien de esta tabla pueda aprovechar la app está bien; no justifica por sí solo añadir una funcionalidad.

## 6. Cómo usar este documento

Preguntas para una historia, una spec o una auditoría:

1. ¿A qué perfil sirve y en qué momento? Si a ninguno, ¿por qué se hace?
2. ¿Lo entiende un DM principiante sin conocer el modelo de datos?
3. ¿Puede un DM experto seguir con su método, o la app le impone otro?
4. ¿Es útil rellenando solo el nombre? ¿Cuánto mantenimiento pide a cambio de lo que devuelve?
5. En la mesa, ¿se encuentra de un vistazo, sin dejar de atender a los jugadores?
6. ¿Es mejor que lo que el DM ya usa para lo mismo?

Los principios de producto que responden a esta audiencia están en `introduction.md` §4.

## 7. Qué sabemos y qué falta por comprobar

Los perfiles son **decisiones de producto, no resultados de una investigación con usuarios**. Se contrastan en las
fases de `introduction.md` §8. Hasta entonces quedan abiertas:

- Si el valor se mantiene en **campañas largas**: las primeras pruebas son con campañas cortas.
- Qué métodos usan hoy los DMs externos y qué soltura tienen con el ordenador.
- Cuánto trabajo manual aceptan antes de abandonar la app.
- Si los dos perfiles necesitan de verdad cosas distintas en la interfaz.

## Supuestos introducidos por el agente

El propietario los da por buenos (2026-12-11).

- "Son formas de trabajar, no tipos excluyentes" es una interpretación: lo decidido es que tienen la misma
  importancia.
- La fila "Cuándo lo cubre el MVP" se deduce del contenido de los incrementos en `roadmap.md`.
- Las situaciones "con tiempo" y "pocas ganas de papeleo" (§3) se deducen de los objetivos de cada momento.
- Las preguntas de §6 y las dos últimas de §7 son propuestas del agente.
