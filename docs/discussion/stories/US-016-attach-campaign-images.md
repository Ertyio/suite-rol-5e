---
id: US-016
title: poner imágenes a mis PNJs y PJs y reutilizarlas
status: in-spec          # draft | ready | in-spec | done | discarded
priority: must           # must | should | could | wont (MoSCoW)
persona: game-master    # ver introduction.md > Personas
moment: [antes, durante]
value_level: 1           # introduction.md > Niveles de valor
product_features: [F08]
milestone: M1a
spec: "012"
features: []
created: 2026-12-02
---

# US-016 — Poner imágenes a mis PNJs y PJs y reutilizarlas

## Historia

**Como** DM
**quiero** subir un retrato a un PNJ o PJ y reutilizar las imágenes ya subidas en la campaña
**para** reconocer a los personajes de un vistazo y no subir dos veces la misma imagen

## Contexto

Los retratos ayudan al DM (y después a los jugadores) a reconocer a los personajes. Las imágenes
son del DM o de fuentes con licencia; se quedan en su ordenador.

## Criterios de aceptación

> Redactados en lenguaje natural. La versión ejecutable y autoritativa vive en el `.feature` enlazado.

1. Dado un PNJ, cuando subo una imagen PNG, JPEG o WebP como retrato, entonces se muestra en su ficha y en los listados.
2. Dado una imagen ya subida en la campaña, cuando elijo retrato para otro PNJ o PJ, entonces puedo escogerla de las imágenes de la campaña sin volver a subirla.
3. Dado una imagen usada por dos entidades, cuando quito el retrato de una, entonces la otra lo conserva.
4. Dado la galería de imágenes de la campaña, entonces veo cada imagen y qué entidades la usan.
5. Dado una imagen que ninguna entidad usa, cuando la elimino de la galería, entonces desaparece; si la usa alguna entidad, la app me indica cuáles antes de confirmar.
6. Dado que subo un fichero que no es una imagen admitida, entonces la app lo rechaza y explica qué formatos admite.

## Alcance

- Retrato de PNJ y PJ; galería de imágenes de la campaña.
- Formatos PNG, JPEG y WebP.

## Fuera de alcance

- Biblioteca global entre campañas (`roadmap.md` §5).
- Editar, recortar o generar imágenes.
- Imágenes en ubicaciones u organizaciones (salvo mapas, M1c).
- Retratos combinatorios (M3).

## Notas y preguntas abiertas

- El límite de tamaño por imagen se fija en la spec.
