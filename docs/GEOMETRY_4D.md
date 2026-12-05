# Laboratorio de geometría 4D

Acceso: Observatorio → Geometría 4D. No requiere conexión, permisos, SDK adicional ni cambios de firma.

- Teseracto: 16 vértices, 32 aristas, rotación ortogonal en los seis planos XY, XZ, XW, YZ, YW y ZW.
- Proyección perspectiva de W y proyección oblicua a pantalla. Las aristas que cambian W conservan su color.
- Esfera estándar S⁴ unitaria en R⁵: el corte a v fijo es S³ con radio sqrt(1-v²), salvo los extremos, que son puntos.
- Alcance: geometría euclidiana establecida, no implementación ni verificación de los resultados de investigación sobre esferas exóticas.

Validación: motor Kotlin probado localmente en 7008 casos de rotación/proyección, topología y cortes. JUnit reproduce los casos; compilación, lint y pruebas de integración Android pendientes de CI. Sin cambios de versión, permisos, publicación ni dependencias.
