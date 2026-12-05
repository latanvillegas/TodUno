# AstroTime 4D Release Premium experimental

Solo en feature/astrotime-4d. Variante Release con R8, reducción de recursos, firma experimental independiente, paquete com.aistudio.selenialunar.kxmpzq.astrotime4d y versión 0.0.4-astrotime4d-premium. Sin compilación Debug ni AAB. La validación reutiliza las pruebas Release, lint, la política de tareas Release-only y el verificador de manifiesto, ZIP/ELF, alineación y firma. No sustituye la APK de producción, no usa credenciales de producción y no publica una release. El término Premium identifica esta candidata experimental y no añade funciones de pago.

La clave efímera no permite actualizar una edición experimental firmada con otra clave; puede ser necesaria la desinstalación de esa edición exclusivamente, con pérdida de sus datos. El artefacto de Actions contiene únicamente la APK firmada; SHA-256 y certificado se registran en el log. No fusionar esta configuración en main ni dev.

## Sincronización con main (2026-12-05)
Base upstream: c12affc1ae0b6a4b357b5f4a39a74e15cfd45626. Se conserva el diseño y los módulos nuevos de main, incluidas las fuentes de Smart Voice Lite y calendario por país. El workflow aislado utiliza los mismos generadores fijados de calendario y audio básico y las comprobaciones de voz ligera del CI principal. No se compila el APK compañero de voz; el artefacto único sigue siendo TodUno-AstroTime4D-Release-Premium.apk. No se cambia main ni dev. La compatibilidad de la APK sincronizada queda pendiente de la ejecución CI.
