<div align="center">
  <img src="fastlane/metadata/android/en-US/images/icon.png" alt="Icono de TodUno" width="100" height="100" />

  <p><strong>ASTRONOMÍA · TIEMPO · PRODUCTIVIDAD</strong></p>

  <h1>TodUno</h1>

  <h3>Tu tiempo y el universo, en una sola app.</h3>

  <p>
    Calendario lunar, observatorio astronómico, relojes y calculadora científica.<br />
    Una experiencia Android unificada, con funciones principales sin conexión.
  </p>

  <p>
    <strong>Android 7.0+</strong> &nbsp;·&nbsp;
    <strong>Sin cuenta obligatoria</strong> &nbsp;·&nbsp;
    <strong>Estable: 0.0.1</strong> &nbsp;·&nbsp;
    <strong>Última candidata verificada: 0.0.3</strong> &nbsp;·&nbsp;
    <strong>En preparación: 0.0.4 · 20004</strong>
  </p>

  <p>
    <a href="https://github.com/latanvillegas/TodUno/releases/download/v0.0.1/TodUno-release.apk"><strong>⬇ Descargar APK estable</strong></a>
    &nbsp;&nbsp;·&nbsp;&nbsp;
    <a href="https://github.com/latanvillegas/TodUno/releases/tag/v0.0.1">Ver lanzamiento</a>
    &nbsp;&nbsp;·&nbsp;&nbsp;
    <a href="docs/PRIVACY_POLICY.md">Privacidad</a>
  </p>

  <p>
    <a href="https://github.com/latanvillegas/TodUno/actions/workflows/android-release.yml">
      <img src="https://github.com/latanvillegas/TodUno/actions/workflows/android-release.yml/badge.svg?branch=main" alt="Estado de compilación y pruebas de Android" />
    </a>
  </p>
</div>

---

## Estado del proyecto

| Canal | Versión | Estado |
| --- | --- | --- |
| Estable pública | 0.0.1 · 20001 | [GitHub Releases](https://github.com/latanvillegas/TodUno/releases/tag/v0.0.1) |
| Foundation | 0.0.2 · 20002 | [APK firmado y verificado en CI](https://github.com/latanvillegas/TodUno/actions/runs/46367685081); aún no publicado |
| Candidata Cosmic Premium | 0.0.3 · 20003 | [Ejecución CI completada correctamente](https://github.com/latanvillegas/TodUno/actions/runs/46441283939); aún no publicada |
| Scientific Instrument Premium | 0.0.4 · 20004 | [PR #38](https://github.com/latanvillegas/TodUno/pull/38); diseño integrado en main; estabilización, reserva privada y CI de la candidata pendientes |

Foundation 0.0.2 integra mejoras de estabilidad, precisión numérica, accesibilidad y gestión de datos. La compilación Release, las pruebas automatizadas, lint y la validación de firma e integridad finalizaron correctamente el 30 de noviembre de 2026. La publicación y las pruebas de actualización en dispositivos físicos son etapas independientes.

## Cosmic Premium — siguiente iteración

La candidata 0.0.3 mantiene la secuencia 0.0.x y la identidad de TodUno, con diseños adaptables, temas claro, oscuro y automático, la paleta original de la calculadora, Ajustes agrupados, preferencias de animación y respuesta háptica, textura lunar ilustrativa y widget adaptable. La ejecución de CI del commit `8e72492d6832285a83ca524012222e3bbdb20489` concluyó correctamente el 30 de noviembre de 2026. La siguiente candidata 0.0.4 / 20004 incorpora Scientific Instrument Premium sobre la evolución Midnight Sapphire AMOLED RGB 3D, calendario con fases diferenciadas, observatorio y reloj con textura lunar derivada de LROC y relieve visual LOLA. El diseño del PR #38 está integrado en main. La rama de estabilización añade correcciones de integridad, sin afirmar una compilación Release ni una reserva privada confirmada.

Consulta el [registro de estabilización](docs/FOUNDATION_INTEGRITY_CHECKPOINT.md). No hay publicación nueva. Las capturas conceptuales no son evidencia de la interfaz instalada. Consulta [contrato visual y pruebas pendientes](docs/COSMIC_REFERENCE_DESIGN.md), [alcance anterior](docs/COSMIC_PREMIUM.md) y [preparación de 0.0.4](docs/RELEASE_0_0_4_PREPARATION.md).

## Cuatro herramientas. Una experiencia renovada.

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🌙 Calendario lunar</h3>
      <p><strong>El mes y tus eventos, en perspectiva.</strong></p>
      <p>Calendario de seis semanas con pequeñas lunas ilustradas, leyenda de fases e hitos lunares del mes. Gestiona notas por fecha, busca en tu agenda y programa recordatorios con hora personalizada.</p>
    </td>
    <td width="50%" valign="top">
      <h3>🔭 Observatorio lunar</h3>
      <p><strong>Una vista detallada del cielo lunar.</strong></p>
      <p>Luna tridimensional con iluminación y orientación según hemisferio, ciclo interactivo de ocho fases, datos astronómicos y próximos eclipses y superlunas calculados.</p>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <h3>⌚ Reloj astronómico</h3>
      <p><strong>El tiempo, con más personalidad.</strong></p>
      <p>Esfera analógica con fase lunar y cinco diseños de carátula, lectura digital y reloj mundial con ciudades seleccionadas por ti. Incluye cronómetro con vueltas y temporizador configurable.</p>
    </td>
    <td valign="top">
      <h3>🧮 Calculadora científica</h3>
      <p><strong>Herramientas precisas para cada cálculo.</strong></p>
      <p>Funciones trigonométricas y sus inversas, potencias, raíces, logaritmos, modos DEG/RAD, reutilización de resultados y un historial local consultable.</p>
    </td>
  </tr>
</table>

## Novedades de Foundation 0.0.2

| Área | Mejora |
| --- | --- |
| Ajustes y Acerca de | Acceso común a preferencias desde navegación inferior o lateral; versión instalada y enlaces de soporte y privacidad. |
| Calendario y accesibilidad | Fechas con información semántica de fase lunar, selección y notas; adaptación a pantallas amplias y etiquetas de controles. |
| Observatorio y calculadora | Correcciones de precedencia de funciones, valores pequeños, estimación histórica de Delta T e información de eclipses globales. |
| Recordatorios y temporizador | Identidades independientes de alarmas, cancelación de horarios anteriores, reconciliación de notas futuras y límites del temporizador. |
| Datos y respaldo | Deduplicación transaccional de notas e historial al restaurar JSON, validación de datos y avisos cuando una restauración de preferencias es parcial. |
| Rendimiento | Cachés astronómicas acotadas, reutilización de mapas de bits del widget y actualizaciones del reloj más localizadas. |

Se conserva el identificador de aplicación, la firma original, la base Room v6 candidata con migraciones 3→4→5→6 (pendiente de validación Release) y el formato de respaldo JSON v1. Esto mantiene las condiciones de compatibilidad de la actualización; no sustituye una prueba real de instalación sobre 0.0.1.

**Límites conocidos:** las predicciones astronómicas son estimaciones y no determinan la visibilidad local de eclipses. Android puede diferir alarmas durante Doze. No se afirman mejoras porcentuales de rendimiento o batería sin mediciones físicas. Consulta el [registro de cambios](CHANGELOG.md) y los documentos de [ciencia](docs/STABILITY_SCIENCE.md), [alarmas](docs/STABILITY_ALARMS.md) y [rendimiento](docs/STABILITY_PERFORMANCE.md).

## Descubre las herramientas

<table>
  <tr>
    <td width="33%" align="center" valign="top">
      <strong>🌗 Fases en detalle</strong><br />
      <sub>Calendario visual, ocho fases lunares, próximos eventos y seguimiento del cielo.</sub>
    </td>
    <td width="33%" align="center" valign="top">
      <strong>🕰️ Tiempo a tu estilo</strong><br />
      <sub>Carátulas de reloj personalizables, ciudades a elección y herramientas de medición del tiempo.</sub>
    </td>
    <td width="33%" align="center" valign="top">
      <strong>🗂️ Agenda y respaldo</strong><br />
      <sub>Notas, recordatorios, búsqueda y exportación o restauración local en JSON.</sub>
    </td>
  </tr>
</table>

### Capturas de pantalla

> [!IMPORTANT]
> Se retiraron de esta portada las capturas de una interfaz anterior. La galería se actualizará únicamente con imágenes reales verificadas contra el APK oficial. Las ilustraciones de módulos anteriores no representan necesariamente la experiencia actual.

La descripción de las cuatro pantallas se ha contrastado con el código Android de la aplicación. No se presentan maquetas ni capturas antiguas como imágenes actuales. Pendiente: capturar los cuatro módulos, Ajustes y Acerca de desde el APK 0.0.2 instalado, sin datos personales.

---

## Descarga e instalación

La versión pública disponible sigue siendo **TodUno 0.0.1**, para **Android 7.0 o posterior**. Foundation 0.0.2 es una candidata firmada; su artefacto de CI tiene acceso y caducidad propios y no equivale a una publicación oficial.

1. Descarga el archivo **[TodUno-release.apk](https://github.com/latanvillegas/TodUno/releases/download/v0.0.1/TodUno-release.apk)** desde GitHub Releases.
2. Abre el APK en tu dispositivo y sigue las instrucciones del instalador de Android.
3. Inicia TodUno y accede a sus cuatro módulos.

> [!NOTE]
> El archivo `.aab` es para distribución mediante tiendas y no se instala directamente en el teléfono. Obtén la aplicación únicamente desde la [publicación oficial](https://github.com/latanvillegas/TodUno/releases/latest).

### Integridad de la descarga

La publicación oficial 0.0.1 incluye `SHA256SUMS`. Con el APK, el AAB y ese archivo en la **misma carpeta**, comprueba la integridad mediante:

```bash
sha256sum -c SHA256SUMS
```

Los archivos comprobados deben indicar `OK`. El hash permite detectar cambios o corrupción de archivos, pero **no sustituye** la comprobación de que la descarga procede del origen oficial.

### Evidencia de la candidata 0.0.2

| Identidad verificada por CI | Valor |
| --- | --- |
| APK | `app-release.apk` |
| Application ID | `com.aistudio.selenialunar.kxmpzq` |
| Versión / código | `0.0.2 / 20002` |
| Android mínimo / objetivo | API 24 / API 36 |
| Tamaño del APK | 1.639.349 bytes |
| SHA-256 del APK | `954a41b64c6a210234d5c4bc299860eaea934c12b4a63bbd42a4d63e55ccb93a` |
| SHA-256 del certificado de firma | `8388ac50c1cfba89cff8d0df9c08f196e612d91f4836ef425ce5b14138778afe` |
| Commit compilado | [`685d7df`](https://github.com/latanvillegas/TodUno/commit/685d7df680fad89c890c6c6f28d558783e4aa3f1) |

Evidencia: [ejecución #46367685081](https://github.com/latanvillegas/TodUno/actions/runs/46367685081). Los hashes corresponden exclusivamente a ese APK firmado; no deben aplicarse al APK estable 0.0.1 ni a futuras compilaciones.

### Tus datos, bajo tu control

Las notas, preferencias e historial se almacenan localmente. Puedes **exportar y restaurar** una copia JSON desde la propia aplicación.

Antes de desinstalar o cambiar de dispositivo, guarda una copia en un lugar seguro. Si Android rechaza una actualización por incompatibilidad de firma, **no desinstales la aplicación sin respaldar previamente tus datos**.

Consulta la [política de privacidad](docs/PRIVACY_POLICY.md) para conocer los permisos, las copias de seguridad y el tratamiento de datos.

---

## Calidad y confianza

<table>
  <tr>
    <td width="33%" align="center" valign="top">
      <strong>Android nativo</strong><br />
      <sub>Interfaz integrada y experiencia centrada en el dispositivo</sub>
    </td>
    <td width="33%" align="center" valign="top">
      <strong>Funciones sin conexión</strong><br />
      <sub>Las herramientas principales no requieren conectividad</sub>
    </td>
    <td width="33%" align="center" valign="top">
      <strong>Descargas verificables</strong><br />
      <sub>Artefactos oficiales y comprobación de integridad</sub>
    </td>
  </tr>
</table>

Para informar sobre un problema de seguridad, utiliza el procedimiento de [divulgación responsable](SECURITY.md). No adjuntes datos personales, archivos de respaldo ni credenciales en incidencias públicas.

## Arquitectura y calidad técnica

- Android nativo con Kotlin, Jetpack Compose y Material 3; Room y DataStore para persistencia local.
- Gradle 9.3.1, Android Gradle Plugin 9.1.1, JDK 21 en CI, compile SDK 36.1 y build tools 36.0.0.
- Release con R8 y reducción de recursos; compilación manual de un commit revisado, pruebas, lint y revisión de dependencias antes de la firma aislada.
- Verificación de identidad del APK, integridad ZIP/ELF, certificado original y alineación ZIP de 16 KB. El workflow no publica automáticamente.

La validación automatizada no garantiza la compatibilidad en todos los equipos. Antes de distribuir 0.0.2, quedan por comprobar instalación y actualización con datos de prueba, alarmas reales, TalkBack, rendimiento físico, capturas y metadatos de tienda. Véase el [proceso de calidad y publicación](docs/RELEASE_CHECKLIST.md).

## Enlaces

| Recurso | Acceso |
| --- | --- |
| **Versión estable** | [Último lanzamiento](https://github.com/latanvillegas/TodUno/releases/latest) |
| **Candidata Foundation** | [Ejecución CI verificada](https://github.com/latanvillegas/TodUno/actions/runs/46367685081) |
| **Registro de cambios** | [CHANGELOG](CHANGELOG.md) |
| **Reportar un problema funcional** | [GitHub Issues](https://github.com/latanvillegas/TodUno/issues) |
| **Privacidad** | [Política de privacidad](docs/PRIVACY_POLICY.md) |
| **Seguridad** | [Política de divulgación responsable](SECURITY.md) |

<details>
  <summary><strong>Derechos de uso del código</strong></summary>
  <p>Este repositorio no incluye actualmente un archivo <code>LICENSE</code>. La disponibilidad pública del código no implica autorización para reutilizarlo, modificarlo o redistribuirlo. Cualquier licencia deberá ser aprobada expresamente por su titular.</p>
</details>

---

<p align="center">
  <strong>TodUno</strong><br />
  <sub>Cuatro herramientas. Una experiencia.</sub>
</p>

### TodUno 0.0.4 — Release validation

Production identity remains `com.aistudio.selenialunar.kxmpzq`, version `0.0.4` (20004). PR CI generates the offline holiday catalog and basic Spanish voice bank, runs Release unit tests/lint, and verifies the unsigned APK identity, size, native alignment and audio hashes. Production signing remains a separate explicit workflow requiring the reviewed default-branch SHA and protected environment. For local development, generate the calendar with the pinned requirements in `tools/holiday_catalog/` and run `python3 scripts/generate_basic_voice.py` (build-time eSpeak). The optional `voice-engine` module is not linked into the main APK; its source and native notice verification remain available, and its unsigned PR check is opt-in via `build-voice-engine`. No neural model weights are shipped.
