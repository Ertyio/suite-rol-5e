---
id: ADR-0004
title: Offline-first con el ordenador del DM como anfitrión de la mesa en red local
status: accepted
superseded_by: null
date: 2026-12-02
deciders: [propietario del proyecto]
related: [ADR-0001, ADR-0002]
---

# ADR-0004 — Offline-first

## Contexto

- En una partida presencial no siempre hay conexión a internet fiable.
- El DM usa su ordenador (en el MVP, la app web servida en local; ADR-0001); los
  jugadores usan el móvil y están en la misma sala.
- Varias funcionalidades necesitan comunicar el ordenador del DM y los móviles: mensajes privados,
  grabaciones de audio, side stories.
- La IA debe poder funcionar con modelos locales.

## Decisión

1. Todas las funcionalidades del DM funcionan **sin internet** en su ordenador.
2. El ordenador del DM es el **anfitrión** de la partida: el backend guarda el estado
   de la campaña y expone la API REST en la **red local**, a la que se conectan los móviles
   (en el MVP, desde el navegador).
3. Cuando exista app móvil nativa, los móviles guardarán una copia local de lo que les
   corresponde y funcionarán con conexión intermitente (cola de envíos y sincronización al reconectar).
4. La IA se usa mediante puertos; el adaptador por defecto es un modelo local en el ordenador del DM.
   La nube es un adaptador opcional.

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| Offline-first con anfitrión local (elegida) | Funciona en cualquier mesa; privacidad; sin coste de servidor | Los jugadores ausentes no están en la red local |
| Backend en la nube desde el principio | Jugadores remotos, side stories asíncronas | Coste, cuentas, mantenimiento; dependencia de internet |

## Consecuencias

- **Positivas:** privacidad por defecto; no hay servidor que mantener para el MVP.
- **Negativas / costes asumidos:** comunicación con jugadores **ausentes** (side stories)
  queda pendiente de un mecanismo de relé o de exportación (ADR futuro).
- **Qué cambia para los agentes:** ninguna funcionalidad puede asumir conexión a
  internet; las llamadas de red van siempre detrás de un puerto.

## Fuera de alcance

- Protocolo concreto de descubrimiento y emparejamiento de dispositivos (spec propia).
- Sincronización en la nube y cuentas de usuario.
- Resolución de conflictos de edición entre varios DMs.
