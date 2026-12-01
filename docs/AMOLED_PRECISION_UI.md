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

## Pendientes funcionales
Las alarmas exactas y sus permisos, múltiples temporizadores, importación/exportación ICS, eventos recurrentes, efemérides por hora, salida/puesta lunar y crepúsculos, visibilidad local de eclipses, planetas, ampliaciones de calculadora y widgets deben implementarse y probarse de forma independiente. El respaldo JSON sigue disponible en su pestaña; trasladarlo a Ajustes requiere reutilizar el flujo SAF y sus pruebas. No se declaran implementados.
