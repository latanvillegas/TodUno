# AMOLED Precision UI — primera entrega

- Tema automático con negro puro en oscuro, blanco en claro, paleta de teclas conservada.
- Encabezados compactos, superficies planas y sin iluminación ambiental.
- Calendario: semanas necesarias, leyenda desplegable, agenda principal; ciclo, eventos y respaldo en pestañas propias.
- Observatorio: indicador de fase en lugar de renderizado de textura por defecto.
- Reloj digital predeterminado y esfera opcional.
- Calculadora: historial independiente y lateral en pantallas amplias; ajustes generales en navegación.
- Coordenadas manuales compartidas en el estado de la sesión.
- Conversor con magnitudes de ingeniería y conversiones exactas de enteros entre bases 2, 8, 10 y 16.

## Validación
Esta entrega requiere compilación, pruebas unitarias/Robolectric y revisión visual en teléfono y tablet, con fuente ampliada. No cambia el identificador, versión, firma ni esquema de datos.

## Segunda entrega funcional
- Alarmas recurrentes exactas con acceso especial opcional; degradación a aproximadas.
- Temporizadores adicionales persistidos; vencimientos monotónicos en el mismo arranque.
- Crepúsculos, posiciones lunares por hora y salida/puesta geométricas; Astronomy Engine 2.1.19 para planetas, eclipses y ápsides.
- Editor de expresión, memoria científica, ecuaciones lineales y cuadráticas reales y sistemas lineales 2×2.
- Agenda ICS de día completo y repeticiones locales finitas. No hay importación de RRULE ni edición por serie.
- Acceso a respaldo JSON desde Ajustes; se conserva el acceso de calendario por compatibilidad.
- Widget de reloj digital con TextClock del sistema.
## Tercera entrega: persistencia y observación
- Room v5: migración no destructiva desde v4 (y cadena v3→v4→v5) con metadatos de evento y serie. Las notas previas no se agrupan automáticamente.
- ICS: fechas de día completo, horarios UTC/flotantes/TZID conocidos, fin en el mismo día local, recurrencias DAILY/WEEKLY/MONTHLY con COUNT e INTERVAL hasta 366. Exportación RRULE si se reconstruye exactamente la serie; otras series se exportan como ocurrencias independientes. TZID se exporta como UTC con metadatos propios verificados para conservar la fecha y zona original al reimportar en TodUno. No admite todas las variantes RFC 5545 (BY*, UNTIL, excepciones, duración, eventos de varios días).
- Series: renombrado conjunto y eliminación confirmada, con reconciliación de avisos. No se cambia el horario o patrón de toda una serie existente.
- Memoria científica persistente mediante DataStore; incluida en JSON.
- Temporizadores adicionales: respaldo portable de duración y tiempo restante. Se restauran pausados y no sustituyen UUID existentes.
- Alarmas semanales: setAlarmClock con acceso especial, fallback aproximado y reconciliación al abrir la app. No garantiza sonido, entrega con app detenida forzosamente ni funcionamiento tras revocación.
- Perfil de observación manual: elevación, horizonte angular por cuatro direcciones y despeje calculado; importación voluntaria de pronóstico JSON de Open-Meteo para la hora UTC seleccionada. No hay conexión de red directa, datos automáticos de relieve ni medición meteorológica local.
## Validación
La CI de la segunda entrega (run 46704027545) terminó correctamente. La tercera entrega requiere su propia validación de Release, Lint y revisión de dispositivos reales. Se mantienen applicationId, firma, versión 0.0.4/20004 y formato JSON v1 con campos opcionales; el esquema Room cambia a v5. No se ha firmado ni publicado una APK.
