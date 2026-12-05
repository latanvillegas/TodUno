# Política de privacidad de TodUno

**Actualización en borrador para la próxima versión:** 30 de noviembre de 2026. Esta revisión describe las funciones en desarrollo del PR #36; no corresponde a una nueva publicación.

TodUno es una aplicación Android para consultar un calendario lunar, observar fenómenos astronómicos, utilizar relojes, temporizadores y una calculadora científica. Esta política describe el comportamiento de la aplicación según el código Android publicado en este repositorio.

## Información que conserva la aplicación

- Las notas del calendario y sus recordatorios se guardan localmente mediante una base de datos Room.
- El historial de la calculadora, los husos horarios seleccionados y las preferencias se guardan en el dispositivo.
- Los temporizadores adicionales guardan nombres y vencimientos localmente; el respaldo JSON incluye duración y tiempo restante y restaura los temporizadores pausados.
- Las alarmas recurrentes del reloj guardan sus horas, días, estado y próxima ejecución en preferencias locales independientes. Se pueden eliminar desde el reloj. Se incluyen en la exportación JSON manual, sin la fecha absoluta de la próxima ejecución; no se incluyen en las reglas actuales de transferencia entre dispositivos.
- Las coordenadas manuales del observatorio y del reloj se usan para cálculos locales y se conservan temporalmente en el estado de la interfaz; no se envían a servidores ni se añaden a la base de datos.
- La aplicación puede generar un archivo JSON cuando el usuario elige exportar una copia de sus datos. El usuario decide dónde guardar o compartir dicho archivo mediante el selector de archivos de Android.

## Conexiones y terceros

La versión Android documentada no declara el permiso `android.permission.INTERNET` y sus funciones principales se ejecutan sin conexión. El código actual no incluye una integración activa de anuncios, analítica ni cuentas remotas. Los servicios del propio sistema operativo y los componentes instalados en el dispositivo pueden tener políticas independientes.

## Permisos

- **Alarmas exactas:** acceso especial opcional para programar los avisos semanales a la hora elegida; si se deniega se usa programación aproximada.
- **Notificaciones:** avisos de temporizador, notas, alarmas recurrentes y eventos lunares, previa autorización del usuario cuando Android lo exige.
- **Vibración:** avisos del temporizador y notificaciones.
- **Micrófono:** permiso opcional para reconocimiento local de Android. FUTO Voice Input, si el usuario lo selecciona o está instalado en modo Automático, recibe su propia solicitud de reconocimiento y gestiona sus permisos, captura y modelos. TodUno solo recibe el texto devuelto; no almacena grabaciones ni consultas. Las respuestas usan voces instaladas de un motor externo de Android que declaran no necesitar red; no se utiliza un servicio remoto automáticamente. TodUno Voice Engine es un complemento opcional separado, sin permiso de Internet; conserva los modelos seleccionados por el usuario en su almacenamiento privado y devuelve texto reconocido o síntesis mediante las interfaces de Android. Los demás proveedores tienen sus propias políticas y pueden necesitar red para descargar modelos. Los sonidos importados y preferencias se guardan localmente; el sonido queda fuera de copias automáticas. Alarmas, notas y temporizadores solo se modifican tras confirmación. Los anuncios periódicos son de primer plano. TodUno incluye además clips básicos de voz sintetizados en tiempo de compilación, sin necesidad de instalar motores o modelos para reproducirlos. Preparar el asistente puede solicitar al servicio Android la descarga de idioma, únicamente tras acción explícita del usuario.
- **Inicio del dispositivo:** reprogramar recordatorios después de reiniciar.

La aplicación no solicita permisos de ubicación ni de acceso general al almacenamiento.

## Copias de seguridad del sistema

El manifiesto conserva `android:allowBackup="true"` para permitir transferencias compatibles entre dispositivos. La configuración excluye el directorio privado de la aplicación de **las copias automáticas en la nube**. En Android 12 o superior, las reglas separadas permiten la transferencia entre dispositivos de la base de datos y preferencias; en Android 11 o anterior, las reglas de copia automática excluyen los datos de la aplicación. Las funciones de exportación y restauración JSON siguen disponibles para realizar respaldos manuales. Los proveedores y mecanismos de transferencia del sistema operativo aplican sus propios controles y políticas.

## Conservación y control

Las notas, historial y preferencias permanecen en el dispositivo mientras la aplicación conserve sus datos. La aplicación permite borrar las notas y el historial desde sus funciones correspondientes y exportar o restaurar un respaldo local. Desinstalar la aplicación normalmente elimina los datos locales, sin garantizar la eliminación de archivos JSON exportados o de copias administradas por Android.

## Contacto

Para dudas o solicitudes relativas a esta política, abre una incidencia en el [repositorio del proyecto](https://github.com/latanvillegas/TodUno/issues).

**Antes de distribuir en una tienda:** el editor debe validar esta política frente al APK final y facilitar un contacto de soporte que cumpla las exigencias de la tienda. Si se integran anuncios, analítica, servicios online o nuevas categorías de datos, esta política debe actualizarse antes de publicar.

La consulta meteorológica es opcional: solo al pulsar el enlace se abre el navegador externo con coordenadas manuales. TodUno no realiza solicitudes de red; permite importar un JSON de pronóstico seleccionado por el usuario. El proveedor externo aplica sus propios términos. El perfil del horizonte es manual, no se obtiene GPS ni se consulta un servicio de relieve.
