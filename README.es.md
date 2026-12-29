![Play Account Switcher: una tarjeta que sale de una cartera de cuero](docs/banner-es.jpg)

# Play Account Switcher

**Elige qué cuenta de Google paga las compras dentro de las apps en un teléfono Android con root. Sin desinstalar apps, sin cerrar sesión, sin borrar datos.**

[English](README.md) | [Türkçe](README.tr.md) | [Deutsch](README.de.md) | [Français](README.fr.md) | **Español** | [Italiano](README.it.md) | [Português](README.pt.md) | [Русский](README.ru.md)

> [!IMPORTANT]
> Se necesita **root**. La app modifica una base de datos interna de Play Store; una actualización de Play Store puede hacer que deje de funcionar.
> Por ahora probada en un solo teléfono: consulta [Probado con](#probado-con). Sin relación con Google.

| Guía | Cuentas | Ajustes | Colores |
|---|---|---|---|
| ![Guía animada: una mano saca una tarjeta del bolsillo y luego desliza hacia los lados](docs/guide-es.gif) | ![Pantalla principal: la cuenta que paga fuera de la cartera, las demás en el bolsillo](docs/main-es.jpg) | ![Ajustes: idioma, color del cuero, privacidad, botón, restauración](docs/settings-es.jpg) | ![La misma pantalla en cuero burdeos](docs/color-es.jpg) |

*Las cuentas y fotos de las capturas son datos de ejemplo, tomados en una copia de la app creada para ello.*

## Por qué existe

Tengo dos cuentas de Google en el teléfono y el saldo está en la segunda. Todas las apps instaladas seguían cobrando en la primera. Lo habitual es reinstalar la app desde la otra cuenta, cerrar sesión en la primera o borrar los datos de Play Store. No quería hacer nada de eso.

Play Store guarda una cuenta para cada app instalada. Play Account Switcher cambia ese registro en todas las apps a la vez.

## Qué hace

- Muestra cada cuenta de Google del teléfono como una tarjeta. Desliza una tarjeta hacia arriba y esa cuenta pasa a pagar.
- Cambia todas las apps **que ya están en la biblioteca de Play de esa cuenta** y no toca las demás. El contador indica cuántas: `64/64 apps cambiadas`.
- Guarda la cuenta original de cada app y puede restaurarlas todas.
- Botón de Ajustes rápidos: con un toque pasa a la cuenta siguiente.
- Puede ocultar los correos y los nombres de las tarjetas.
- Inglés, turco, alemán, francés, español, italiano, portugués y ruso. Usa el idioma del sistema hasta que elijas otro.
- Seis colores de cuero.

### Qué no hace

- No compra nada, no cambia precios, no mueve saldo entre cuentas ni evita el pago.
- No puede usar una cuenta que nunca haya obtenido la app. Abre la página de la app en Play Store con esa cuenta e instálala una vez; así aparecerá en su biblioteca.
- No cambia la cuenta que usas **dentro** de un juego o una app, solo la cuenta en la que cobra Google Play.
- Solo funciona con el usuario principal del teléfono, no con perfiles de trabajo ni otros usuarios.

## Requisitos

- Android 12 (API 31) o posterior
- Root con el comando `su`. Probado con KernelSU; Magisk debería funcionar, pero no se ha probado
- Google Play Store y al menos dos cuentas de Google con la sesión iniciada

### Probado con

| | |
|---|---|
| Teléfono | POCO F7 (25053PC47G) |
| Sistema | Android 16 (API 36), HyperOS OS3.0.11.0.WOLCNXM, parche de seguridad 2026-01-01 |
| Root | KernelSU 3.0.1 (32967) |
| Google Play Store | 48.1.28-31 (84812830) |
| Servicios de Google Play | 26.49.34 (264934035) |
| Google Services Framework | 16-13928101 |

Si funciona o falla en otro teléfono o versión de Play Store, abre una issue con estos datos.

## Instalación y uso

1. Descarga el APK desde [Releases](https://github.com/furkan-karapinar/Play-Account-Switcher/releases) e instálalo.
2. Ábrela y permite el acceso root. En KernelSU, activa el superusuario para Play Account Switcher en la app de gestión.
3. Desliza hacia los lados hasta encontrar la cuenta y luego desliza su tarjeta hacia arriba. Una breve guía animada lo muestra la primera vez; el signo de interrogación de abajo a la izquierda la vuelve a abrir.
4. Si tenías abierto un juego o una app, ciérralo y vuelve a abrirlo.
5. Antes de confirmar una compra, comprueba la cuenta que aparece en la ventana de pago de Google Play.

**Para deshacerlo:** Ajustes → Restaurar las cuentas originales. Hazlo antes de desinstalar Play Account Switcher; desinstalarla no devuelve las cuentas a su estado anterior.

## Cómo funciona

```mermaid
flowchart TD
    A["Se desliza una tarjeta hacia arriba"] --> B["su, y app_process ejecuta Core como root"]
    B --> C["Se fuerza la detención de Play Store"]
    C --> D["Se guarda la cuenta original de cada app"]
    D --> E["Se escribe la cuenta nueva en localappstate.db,<br/>en una sola transacción"]
    E --> F["Se devuelven a Play Store el propietario del archivo y la etiqueta SELinux"]
    F --> G["Play Store lee el registro nuevo al volver a iniciarse"]
```

Aquí importan dos bases de datos de Play Store:

- `localappstate.db` tiene una fila por app, con una columna `account`.
- `library.db` indica qué cuenta tiene cada app.

Según las pruebas, Play Store cobra en la cuenta de `localappstate.db` **si** esa cuenta tiene la app. Si no, usa la primera cuenta que la tenga. Por eso Play Account Switcher solo toca las apps que tiene la cuenta elegida, y el contador sigue la misma regla.

Play Store guarda estos registros en memoria, así que se detiene antes del cambio. Sus datos no se borran.

No hay servicio en segundo plano ni módulo de Xposed. [`Core.java`](src/tr/playhesap/Core.java) es la única parte que se ejecuta como root. Arranca, hace una sola tarea y termina.

## Permisos

| Permiso | Para qué |
|---|---|
| Root | Leer y cambiar los registros de Play Store, leer la lista de cuentas |
| `QUERY_ALL_PACKAGES` | Contar solo las apps que siguen instaladas |
| `INTERNET` | Descargar la foto de perfil en grande desde el servidor de imágenes de Google, una vez por foto |

Aparte de esa descarga, la app no hace peticiones de red. No tiene servidor, analíticas ni anuncios.

## Archivos que lee y cambia

**Lee**

| Archivo | Qué obtiene |
|---|---|
| `/data/system_de/0/accounts_de.db` | Nombres de las cuentas de Google. Las contraseñas y los tokens de sesión están en otro archivo, que nunca se abre |
| `…/com.android.vending/databases/library.db` | Qué cuenta tiene cada app |
| `…/com.android.vending/databases/localappstate.db` | La cuenta registrada para cada app |
| `…/com.android.vending/shared_prefs/finsky.xml` | País de Play de cada cuenta, para el símbolo de la moneda |
| `…/com.google.android.gms/files/images/people/` | Foto de perfil pequeña |
| `…/com.google.android.gms/files/managed/mdisync/` | Nombre y dirección de la foto de perfil |

**Cambia**

| Archivo | Qué cambia |
|---|---|
| `…/com.android.vending/databases/localappstate.db` | Solo la columna `account` de la tabla `appstate` |
| `/data/adb/playhesap/ilk-yedek.tsv` | Lo crea la app: la cuenta original de cada app. Se borra después de restaurar |
| Datos propios de Play Account Switcher | Idioma, color, ocultación, última cuenta elegida, fotos de perfil descargadas |

`…` equivale a `/data/data`.

## Compilación

Necesitas Bash (Git Bash en Windows), JDK 17 o posterior y el SDK de Android con platform 36 y build-tools 36.0.0. No usa Gradle ni bibliotecas.

```bash
git clone https://github.com/furkan-karapinar/Play-Account-Switcher.git
cd Play-Account-Switcher
./build.sh
```

Esto genera `PlayAccountSwitcher.apk`, firmado con tu clave de depuración de Android (`~/.android/debug.keystore`). Define `ANDROID_HOME` si el SDK no está en su carpeta predeterminada. Un APK compilado por ti no puede actualizar el de Releases, porque las claves de firma son distintas.

| Archivo | Función |
|---|---|
| `Core.java` | Parte root: lee y escribe las bases de datos, copia de seguridad, restauración |
| `Wallet.java` | Ejecuta `Core` y convierte su salida en cuentas |
| `MainActivity.java` | Pantalla de la cartera y deslizamientos |
| `GuideActivity.java` | Guía animada |
| `CardView.java`, `PocketView.java`, `Skin.java` | Dibujo: tarjetas, bolsillo, cuero |
| `SettingsActivity.java`, `Prefs.java` | Ajustes e idiomas |
| `SwitchTile.java` | Botón de Ajustes rápidos |

Para añadir un idioma, copia `res/values/strings.xml` en `res/values-xx/`, tradúcelo y añade `xx` a `LANGUAGES` en `Prefs.java`.

## Estado

Escrita para mi propio teléfono, donde la uso. Se agradecen issues y pull requests; no puedo prometer soporte para todos los teléfonos ni todas las versiones de Play Store. Úsala bajo tu responsabilidad.

## Licencia

[MIT](LICENSE), © Furkan Karapınar. Puedes usar, modificar y compartir el código siempre que conserves el aviso de copyright y el texto de la licencia. La fuente Rubik tiene la [SIL Open Font License](licenses/Rubik-OFL.txt).

Google Play y Android son marcas de Google LLC. Google no ha creado ni respalda este proyecto.
