# Inicio Canales: un inicio estilo Wii para Android TV

Pantalla de inicio con canales en una rejilla de 4×3, barra inferior curva con reloj y fecha, y botones redondos. Es
una app ligera (unos 28 KB) para teles y cajas con Android 8.0 o superior.

*In English: an unofficial, Wii-inspired home screen for Android TV, in plain Java with no dependencies and no
INTERNET permission. The interface is in Spanish. Not affiliated with Nintendo; no Nintendo assets.*

![Menú estilo Wii en un TV BOX con Android 10](captura.jpg)

*Captura real a 1280×720, con el hueco de una app tapado.*

## Qué hace

- Muestra las apps instaladas como canales, con su banner de TV o con su icono y su nombre. Admite varias páginas.
- **OK** abre el canal. **OK mantenido** o **Menú** permite moverlo, quitarlo del inicio o ver su información.
- Botones: todas las apps, red y ajustes.
- **OK mantenido** (o **Menú**) sobre el engranaje abre el inicio original o quita este.
- Funciona con mando; también tiene código para ratón y pantalla táctil.
- Java puro, sin dependencias ni servicios en segundo plano.

## Permisos y privacidad

No pide permiso de internet y no recoge ni envía datos. Solo declara:

- `ACCESS_NETWORK_STATE`: mostrar si la tele está conectada por wifi o por cable.
- `REQUEST_DELETE_PACKAGES`: abrir la ventana de Android para desinstalar este inicio. Android siempre pide confirmación.

## Instalar

No hace falta compilar nada. Necesitas una tele o caja con Android 8.0 o superior y una computadora con
[Platform-Tools](https://developer.android.com/tools/releases/platform-tools), el paquete de Google que incluye `adb`.

1. Descarga [`inicio-canales.apk`](https://github.com/Emmanuel121003/inicio-canales/releases/latest/download/inicio-canales.apk).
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

Para quitarla:

```
adb uninstall casa.inicio.canales
```

## Compilar (Windows)

Hace falta Android Studio, la plataforma 34 y build-tools 36.0.0:

```powershell
powershell -ExecutionPolicy Bypass -File compilar.ps1
```

La primera vez crea `firma.jks`, una clave local que no se sube. Consérvala: Android exige la misma firma para
actualizar la app. Un APK compilado por ti no se instala encima del publicado aquí; antes hay que desinstalar ese.

## Probado

En un TV BOX genérico Allwinner (`titan-p1`) con Android 10, 1 GB de RAM y salida a 1280×720, con teclas enviadas por
ADB: navegación, mover, quitar y volver a poner canales, todas las apps, red, ajustes, abrir el inicio original y
arrancar con él tras reiniciar.

Sin probar: el mando físico, el ratón, la pantalla táctil, varias páginas y otras teles.

El orden inicial y los nombres en español de algunas apps están en `App.java`.

## Origen y licencia

Nació al limpiar una caja con [cleanyourtv](https://github.com/Gathin23/cleanyourtv). Licencia [MIT](LICENSE).

Proyecto independiente, sin relación con Nintendo. No incluye imágenes, sonidos ni tipografías de la consola.
