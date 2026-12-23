# Inicio Canales: un inicio estilo Wii para Android TV

Pantalla de inicio con canales en una rejilla de 4×3, barra inferior curva con reloj y fecha, y botones para la Play Store, tu cuenta y los ajustes. Es
una app ligera (unos 32 KB) para teles y cajas con Android 8.0 o superior.

*In English: an unofficial, Wii-inspired home screen for Android TV, in plain Java with no dependencies and no
INTERNET permission. The interface is in Spanish. Not affiliated with Nintendo; no Nintendo assets.*

![Inicio Canales 1.1: canales, Play Store, cuenta, reloj y ajustes](captura.jpg)

*Versión 1.1 dibujada en un PC con el motor de Android Studio; todavía no es una captura de una tele.*

[Instalar](#instalar) · [Cómo se usa](#cómo-se-usa) · [Poner tu foto](#poner-tu-foto) ·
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
- **1.0:** en un TV BOX genérico Allwinner (`titan-p1`) con Android 10, 1 GB de RAM y salida a 1280×720, con teclas
  enviadas por ADB.

El orden inicial y los nombres en español de algunas apps están en `App.java`.

## Origen y licencia

Nació al limpiar una caja con [cleanyourtv](https://github.com/Gathin23/cleanyourtv). Licencia [MIT](LICENSE).

Proyecto independiente, sin relación con Nintendo. No incluye imágenes, sonidos ni tipografías de la consola.
