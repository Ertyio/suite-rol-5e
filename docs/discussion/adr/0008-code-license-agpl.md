---
id: ADR-0008
title: El código de la suite se publica bajo AGPL-3.0-or-later
status: accepted         # proposed | accepted | rejected | superseded
superseded_by: null      # ADR-XXXX si aplica
date: 2026-12-02
deciders: [propietario del proyecto]
related: [ADR-0001, ADR-0003, ADR-0004]
---

# ADR-0008 — Licencia del código: AGPL-3.0

## Contexto

- La suite es **open source** y se publicará en un repositorio público. Hay que declarar una
  licencia aprobada por la OSI **antes** de publicarlo: sin licencia, nadie tiene permiso legal
  para usar, modificar ni redistribuir el código.
- La investigación de la competencia mostró que unas herramientas son solo *source available*
  (Kanka), otras no declaran licencia (Mimir) y otras usan AGPL-3.0 (Sanctum).
- La arquitectura es cliente-servidor (ADR-0001): el backend expone una API REST en red local
  (ADR-0004) y, en M5, podrá ofrecerse un **servicio en la nube** opcional y de pago.
- Con una licencia GPL clásica, quien ofrezca una versión modificada **como servicio en red**
  no está obligado a publicar sus cambios, porque no distribuye el programa.
- ADR-0003 regula la licencia del **contenido** (SRD, CC-BY-4.0), no la del código.

## Decisión

1. El código del repositorio se publica bajo la **GNU Affero General Public License v3.0 o
   posterior** (SPDX: `AGPL-3.0-or-later`).
2. El texto íntegro y oficial de la licencia está en el archivo `LICENSE` de la raíz del repositorio.
3. Los archivos de código fuente que se creen llevan una cabecera SPDX de una línea:
   `SPDX-License-Identifier: AGPL-3.0-or-later`.
4. Toda dependencia de terceros debe tener una licencia **compatible con AGPL-3.0**
   (p. ej. MIT, BSD, Apache-2.0, LGPL, GPL-3.0). Las dependencias con licencia incompatible o
   sin licencia no se añaden.
   (enmienda 2026-12-03) La compatibilidad con AGPL se exige a las dependencias que se
   **distribuyen con la app** (las de tiempo de ejecución). Las herramientas que solo se usan para
   compilar o probar (p. ej. JUnit 5, con licencia EPL-2.0) no forman parte de la obra
   distribuida: basta con que su licencia permita ese uso; también se registran.
5. El contenido sigue rigiéndose por ADR-0003: el SRD y los assets conservan sus propias
   licencias y atribuciones, que se registran junto al contenido.
6. Las contribuciones externas se aceptan bajo la misma licencia (*inbound = outbound*), sin
   acuerdo de cesión de derechos (CLA).

## Alternativas consideradas

| Opción | A favor | En contra |
|--------|---------|-----------|
| **AGPL-3.0-or-later** (elegida) | Copyleft también para uso como servicio en red: un fork ofrecido en la nube debe publicar su código; protege el modelo de M5; la usa Sanctum, un proyecto comparable | Algunas empresas evitan integrarla; obliga a vigilar la compatibilidad de dependencias |
| GPL-3.0 | Copyleft conocido y amplio | No cubre el uso como servicio en red: un fork en la nube podría cerrarse |
| Permisiva (MIT / Apache-2.0) | Máxima adopción y reutilización | Permite forks cerrados, incluido un servicio en la nube competidor sin devolver nada |
| Decidir más adelante | Sin compromiso temprano | El repositorio no puede publicarse sin licencia; las contribuciones previas complican cambiarla después |

## Consecuencias

- **Positivas:** cualquier mejora distribuida u ofrecida como servicio vuelve a la comunidad;
  se puede publicar el repositorio en cuanto se cree el remoto.
- **Negativas / costes asumidos:** menor atractivo para reutilización comercial cerrada; hay que
  revisar la licencia de cada dependencia nueva; un futuro servicio en la nube propio debe
  ofrecer su código fuente a los usuarios.
- **Qué cambia para los agentes:**
  - Cada archivo de código fuente nuevo empieza con la cabecera SPDX
    `SPDX-License-Identifier: AGPL-3.0-or-later` (en comentario del lenguaje).
  - Antes de añadir una dependencia, comprobar que su licencia es compatible con AGPL-3.0 y
    mencionarla en el informe; si no lo es o no se sabe, no añadirla y reportarlo. Para herramientas
    solo de compilación o test, basta con que su licencia permita ese uso (enmienda 2026-12-03).
  - No copiar código de terceros cuya licencia no sea compatible.
  - No modificar `LICENSE`.

## Fuera de alcance

- Licencia del contenido de reglas y de los assets (ADR-0003).
- Licencia de la documentación del proyecto (si difiere del código, ADR propio).
- Términos de servicio, privacidad o modelo de precios del servicio en la nube (M5).
- Herramienta automática de verificación de licencias de dependencias (se decidirá en M0).
- Uso de la marca o nombre del proyecto.

## Enmiendas

| Fecha | Cambio | Motivo | Origen |
|-------|--------|--------|--------|
| 2026-12-03 | Decisión, punto 4, y "Qué cambia para los agentes": la compatibilidad con AGPL se exige a las dependencias distribuidas con la app; las herramientas solo de compilación o test necesitan una licencia que permita ese uso | Aclara "toda dependencia": JUnit 5 (EPL-2.0), ya elegido en ADR-0001, no es compatible con GPL pero no se distribuye | Petición del propietario (spec 001, pregunta abierta 1); registrada según ADR-0011 |
