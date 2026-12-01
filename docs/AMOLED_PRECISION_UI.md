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
## Límites pendientes
No hay pruebas Android ejecutadas en el entorno actual, publicación, ni APK firmado. Quedan por validar alarmas y temporizadores en dispositivo real. Los nuevos temporizadores no se incluyen en JSON. La memoria científica es de sesión. El editor usa teclado/cursor; las teclas del panel siguen anexando tokens. Eclipse lunar: evaluación geométrica, no visibilidad meteorológica. No hay importación ICS de eventos horarios o recurrentes.
