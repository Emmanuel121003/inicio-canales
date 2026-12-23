# Inicio Canales: un inicio estilo Wii para Android TV

Pantalla de inicio con canales en una rejilla de 4×3, barra inferior curva con reloj y fecha, y botones para la Play Store, tu cuenta y los ajustes. Es
una app ligera (unos 32 KB) para teles y cajas con Android 8.0 o superior.

*In English: an unofficial, Wii-inspired home screen for Android TV, in plain Java with no dependencies and no
INTERNET permission. The interface follows the TV's language: Spanish, or English for any other. The published APKs
(1.0 and 1.1) are still Spanish only; build from source to get English. Not affiliated with Nintendo; no Nintendo assets.*

![Inicio Canales 1.1: canales, Play Store, cuenta, reloj y ajustes](captura.jpg)

*Versión 1.1 dibujada en un PC con el motor de Android Studio; todavía no es una captura de una tele.*

[Limpiar la tele antes](#antes-de-instalar-limpiar-la-tele-opcional) · [Instalar](#instalar) · [Cómo se usa](#cómo-se-usa) · [Poner tu foto](#poner-tu-foto) ·
[Actualizar](#actualizar-desde-la-10) · [Volver atrás](#volver-al-inicio-anterior-o-desinstalar) · [Compilar](#compilar-windows)

## Cómo se usa

La primera página tiene tus canales. Las siguientes, el resto de las apps instaladas.

| Quiero… | Con el mando | Con ratón o pantalla táctil |
|---|---|---|
| Abrir una app | **OK** sobre su canal | Tocarla |
| Ver las demás apps | **Derecha** en el último canal de la fila | Arrastrar hacia la izquierda, o tocar la flecha |
| Volver a la primera página | **Atrás** | Arrastrar hacia la derecha |
| Ir a la barra de abajo | **Abajo** desde la última fila con canales | Tocar el botón |
| Mover un canal | Mantener **OK** → **Mover**, flechas y **OK** | Mantener pulsado → **Mover** (se mueve con las flechas) |
| Quitarlo de la primera página | Mantener **OK** → **Quitar del inicio** (no se desinstala) | Mantener pulsado |
| Ponerlo en la primera página | Mantener **OK** → **Poner en el inicio** | Mantener pulsado |

La tecla **Menú** hace lo mismo que mantener **OK**.

Los botones de la barra, de izquierda a derecha:

- **Play Store:** la abre, si está instalada.
- **Cuenta de Google:** abre las cuentas de la tele. Manteniendo **OK** se elige la foto.
- **Ajustes:** abre los de la tele. Manteniendo **OK** salen la red, el inicio original y quitar este inicio.

## Idioma

Usa el de la tele: español si está en español e inglés en los demás casos. Los APK publicados hasta ahora (1.0 y 1.1) solo
están en español; el inglés saldrá en la próxima versión. Los textos están en `res/values/textos.xml` (inglés) y
`res/values-es/textos.xml` (español). Para añadir otro idioma, copia el primero a `res/values-XX/`, con el código del
idioma en el nombre de la carpeta y en el texto `lang`.

## Poner tu foto

Android no permite que un inicio lea la foto de tu cuenta de Google, así que al principio sale una silueta. Hay dos formas
de ponerla; la imagen se recorta en cuadrado por el centro y no sale de la tele.

- **Desde la tele:** mantén **OK** sobre el botón de la cuenta y pulsa **Elegir la foto**. Hace falta una app de galería.
- **Desde la computadora**, con el inicio ya abierto una vez:

  ```
  adb push foto.jpg /sdcard/Android/data/casa.inicio.canales/files/cuenta.jpg
  ```

  Abre cualquier app y vuelve al inicio para verla.

Para quitarla, mantén **OK** sobre el mismo botón y pulsa **Quitar la foto**.

## Permisos y privacidad

No pide permiso de internet y no recoge ni envía datos. Solo declara:

- `REQUEST_DELETE_PACKAGES`: abrir la ventana de Android para desinstalar este inicio. Android siempre pide confirmación.

## Antes de instalar: limpiar la tele (opcional)

El orden es primero la limpieza y después este inicio, que también funciona sin ella. La limpieza se hace con
[cleanyourtv](https://github.com/Gathin23/cleanyourtv/blob/main/README.es.md), un proyecto independiente que desactiva la
publicidad y las apps de relleno. No desinstala nada y guarda un registro para deshacerlo.

**Con un asistente de programación** (Claude Code, Codex, Gemini CLI…):

1. Activa la depuración ADB en la tele, como en el paso 2 de [Instalar](#instalar).
2. En la computadora, descarga el proyecto y abre esa carpeta en el asistente:

   ```
   git clone https://github.com/Gathin23/cleanyourtv
   ```

3. Pega el contenido de [`PROMPT.md`](https://github.com/Gathin23/cleanyourtv/blob/main/PROMPT.md) con tu modelo de tele y añade:

   > Haz solo la limpieza. No instales el launcher ni desactives el inicio original. Pregúntame antes de desactivar algo.

**A mano, en Windows.** Hacen falta Python 3 y una lista para tu modelo en la carpeta
[`examples`](https://github.com/Gathin23/cleanyourtv/tree/main/examples). Ábrela antes y borra las líneas de las apps que
uses. Después, dentro de la carpeta del proyecto y con la IP de tu tele:

```powershell
python -m venv tools\venv
tools\venv\Scripts\python.exe -m pip install -r tools\requirements.txt
powershell -ExecutionPolicy Bypass -File tools\disable.ps1 -TvHost IP_DE_TU_TELE examples\TU_TELE\debloat.txt
```

Para deshacerlo:

```powershell
powershell -ExecutionPolicy Bypass -File tools\restore.ps1 -TvHost IP_DE_TU_TELE examples\TU_TELE\debloat.txt
```

**Ten en cuenta:**

- No uses la lista de otro modelo: puede desactivar algo que tu tele necesita. Si la tuya no está, hazlo con el asistente.
- Omite el paso de cleanyourtv que instala su propio launcher; en su lugar va este.
- Deja activos el inicio original y la depuración ADB hasta terminar la instalación.
- Comprueba que la tele funciona bien (imagen, sonido, mando y wifi) antes de seguir.

## Instalar

No hace falta compilar nada. Necesitas una tele o caja con Android 8.0 o superior y una computadora con
[Platform-Tools](https://developer.android.com/tools/releases/platform-tools), el paquete de Google que incluye `adb`.

1. Descarga [`inicio-canales.apk` 1.1](https://github.com/Emmanuel121003/inicio-canales/releases/download/v1.1/inicio-canales.apk).
   Es una versión preliminar. Si prefieres la que ya se probó en una caja, usa la
   [1.0](https://github.com/Emmanuel121003/inicio-canales/releases/tag/v1.0), que tiene otros botones.
2. En la tele, activa las opciones de desarrollador (pulsa varias veces **Número de compilación** en la información del
   dispositivo) y, dentro de ellas, la depuración ADB. El nombre de los menús cambia según la marca.
3. Conecta por USB o por red, con la IP de tu tele, y acepta el aviso que sale en su pantalla:

   ```
   adb connect IP_DE_TU_TELE:5555
   ```

4. Instala la app y ponla como inicio:

   ```
   adb install -r inicio-canales.apk
   adb shell cmd package set-home-activity --user 0 casa.inicio.canales/.HomeActivity
   ```

5. Al terminar, vuelve a desactivar la depuración ADB en la tele.

No hace falta desactivar el inicio original. Conviene dejarlo activo: si desinstalas esta app, la tele puede volver a él.
Algunas teles, como las Fire TV, no permiten cambiar el inicio de esta forma.

## Actualizar desde la 1.0

Descarga el APK nuevo y ejecuta `adb install -r inicio-canales.apk`. Se instala encima: conserva el orden de los canales
y sigue siendo el inicio. Si Android dice que las firmas no coinciden, la que tienes la compilaste tú: hay que
desinstalarla antes.

## Volver al inicio anterior o desinstalar

- **Solo mirar el original:** mantén **OK** sobre Ajustes → **Abrir el inicio original**.
- **Quitar esta app desde la tele:** mantén **OK** sobre Ajustes → **Quitar este inicio** y confirma.
- **Quitarla desde la computadora:** `adb uninstall casa.inicio.canales`

Al desinstalarla se borran también el orden de los canales y la foto.

## Si algo falla

- **`adb devices` no muestra la tele:** revisa que la depuración siga activada y acepta el aviso en su pantalla.
- **Muestra `unauthorized`:** falta aceptar ese aviso.
- **Hay más de un dispositivo:** añade `-s IP_DE_TU_TELE:5555` detrás de `adb` en cada orden.
- **El botón Inicio abre el de antes:** repite la orden `set-home-activity` del paso 4.
- **«La Play Store no está instalada»:** este inicio no la instala; solo la abre si la tele la trae.

## Compilar (Windows)

Hace falta Android Studio, la plataforma 34 y build-tools 36.0.0:

```powershell
powershell -ExecutionPolicy Bypass -File compilar.ps1
```

La primera vez crea `firma.jks`, una clave local que no se sube. Consérvala: Android exige la misma firma para
actualizar la app. Un APK compilado por ti no se instala encima del publicado aquí; antes hay que desinstalar ese.

## Probado

- **1.1:** solo en un PC, con el motor de dibujo de Android Studio: navegación, menús, mover y quitar canales, pasar de
  página arrastrando y recorte de la foto. Falta probar en una tele la Play Store, las cuentas, elegir la foto, el mando
  físico, el ratón y la fluidez.
- **Inglés:** en el mismo banco de pruebas del PC, con el idioma en español, en inglés y en francés. Falta en una tele,
  también cambiar el idioma con el inicio abierto.
- **1.0:** en un TV BOX genérico Allwinner (`titan-p1`) con Android 10, 1 GB de RAM y salida a 1280×720, con teclas
  enviadas por ADB.

El orden inicial de los canales está en `App.java`.

## Origen y licencia

Nació al limpiar una caja con [cleanyourtv](https://github.com/Gathin23/cleanyourtv). Licencia [MIT](LICENSE).

Proyecto independiente, sin relación con Nintendo. No incluye imágenes, sonidos ni tipografías de la consola.
