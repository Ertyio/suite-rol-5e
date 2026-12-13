# Paquetes de campaña para pruebas

Herramientas de desarrollo de la spec 018. No forman parte de la aplicación: ningún módulo de producción depende de
ellas.

- `la-costa-rota/`: la campaña de pruebas «La Costa Rota», desempaquetada en el formato 2 (`format/v2/FORMATO.md`).
- Un generador de campañas sintéticas de tamaño elegido, para medir escala.

## Empaquetar la campaña

```bash
./gradlew :tools:campaign-packages:packTestCampaign
```

Escribe `tools/campaign-packages/build/packages/la-costa-rota.zip`, que se importa desde la aplicación. Cada importación
crea una campaña nueva. Los ficheros no llevan ids ni fechas (salvo la de las copias de conocimiento común, que el
formato exige), así que se pueden editar a mano.

## Generar una campaña

```bash
./gradlew :tools:campaign-packages:generateCampaign -Pprofile=small -Pseed=42
```

| Opción | Valores | Por defecto |
|---|---|---|
| `-Pprofile` | `small` (80 entidades), `medium` (800), `large` (8 000) | `small` |
| `-Pseed` | Un número entero; la misma semilla da el mismo paquete | `42` |
| `-Pcounts` | Entidades por carpeta, p. ej. `pnjs=300,objetos=50` (entre 3 y 20 000) | Las del perfil |
| `-Pout` | Ruta del `.zip` | `build/packages/<perfil>-<semilla>.zip` de este módulo |
| `-Poverwrite` | `true` para sustituir un fichero que ya existe | `false` |

## Licencia

Los nombres y los textos de la campaña son originales de este proyecto y se publican con la misma licencia que el resto
del repositorio: `AGPL-3.0-or-later` (ADR-0008, `LICENSE`). No contiene reglas ni textos de terceros.

## Contenido de «La Costa Rota»

| Entidades | N.º | | Vínculos | N.º |
|---|---:|---|---|---:|
| PNJs | 100 | | Información sobre una entidad (`sobre`) | 218 |
| Informaciones | 100 | | Frecuenta | 167 |
| Ubicaciones | 60 | | Relaciones libres | 156 |
| Objetos | 55 | | Clases y oficios de un personaje | 80 |
| Conceptos | 45 | | Miembro de | 72 |
| Clases y oficios | 40 | | Dentro de | 56 |
| Organizaciones | 20 | | Tiene | 50 |
| PJs | 5 | | Opera en | 43 |
| **Total** | **425** | | Está en · Actitudes | 20 · 20 |
| | | | Conoce · Especialización de · Copias de conocimiento común | 14 · 13 · 5 |

## Dónde está cada caso

| N.º | Caso | Ficheros por los que empezar |
|---:|---|---|
| 1 | Región y nación con un nombre | `ubicaciones/Veyra.md`, `organizaciones/Veyra.md` |
| 2 | Religión y tradición | `organizaciones/Orden del Segundo Faro.md`, `conceptos/La Vigilia de las Mareas.md` |
| 3 | Divinidad y culto | `pnjs/Sehren.md` y los otros cinco PNJs con el rol «divinidad» |
| 4 | Material y sus piezas | `conceptos/Vidrialba.md`, `objetos/Lingotes de vidrialba.md`, `pnjs/Corvin Ledrán.md` |
| 5 | Reliquia disputada | `objetos/Aguja del Alba.md`, `informacion/La Aguja en el fondo del mar.md` |
| 6 | Oficio combinado | `clases/Forjador de linternas.md` |
| 7 | Lugar que cambia de sitio | `ubicaciones/Santuario de Ennuvar.md` |
| 8 | Alias y negrita | `organizaciones/Compañía Cartográfica de Puerto Gris.md` |
| 9 | Mismo nombre | `informacion/No confundir a las Maren.md` |
| 10 | Información sobre cada tipo | `informacion/El préstamo de la Casa.md`, `informacion/El cuaderno de la madre.md`, `informacion/El año cero.md`, `informacion/Metal que guarda la luz.md` |
| 11 | Conocimiento común desactualizado | `pjs/Taleth Orrin.md`, `conceptos/Lengua de las Mareas.md` |
| 12 | Relaciones libres complejas | `organizaciones/Veladores de Hitos.md`, `organizaciones/Concejo de Salbrenna.md`, `pnjs/Halbrec Dorne.md` |
| 13 | Ciclo de oficios (se rechaza al añadirlo) | `clases/Herrero.md`, `clases/Forjador de linternas.md` |
| 14 | Objeto sin lugar supuesto | `pnjs/Yvaine Torsk.md`, `objetos/Aguja del Alba.md` |
