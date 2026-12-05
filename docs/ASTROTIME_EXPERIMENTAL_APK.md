# AstroTime 4D Release Premium experimental

Solo en feature/astrotime-4d. Variante Release con R8, reducción de recursos, firma experimental independiente, paquete com.aistudio.selenialunar.kxmpzq.astrotime4d y versión 0.0.4-astrotime4d-premium. Sin compilación Debug ni AAB. La validación reutiliza las pruebas Release, lint, la política de tareas Release-only y el verificador de manifiesto, ZIP/ELF, alineación y firma. No sustituye la APK de producción, no usa credenciales de producción y no publica una release. El término Premium identifica esta candidata experimental y no añade funciones de pago.

La clave efímera no permite actualizar una edición experimental firmada con otra clave; puede ser necesaria la desinstalación de esa edición exclusivamente, con pérdida de sus datos. El artefacto de Actions contiene únicamente la APK firmada; SHA-256 y certificado se registran en el log. No fusionar esta configuración en main ni dev.
