# PsBell Launcher — versión 1.1

Launcher Android nativo, sin dependencias de terceros.

## Incluye
- Pantalla de inicio seleccionable como launcher predeterminado.
- Reloj y fecha en español, actualizados automáticamente.
- Widget de clima actual con Open-Meteo (sin clave API); ciudad editable tocando el widget e icono según condiciones.
- Familia de iconos PsBell dibujados en tiempo real: mantienen colores asociados a cada app, pero usan formas, fondos y símbolos uniformes propios.
- Favoritos: YouTube, Spotify, Netflix, Steam, WhatsApp, Telegram, Discord y Play Store.
- Dock con Teléfono, Mensajes, Chrome y Cámara.
- Cajón de aplicaciones con búsqueda y apertura de aplicaciones instaladas.
- Widget musical con título/artista y controles anterior, reproducir/pausar y siguiente mediante Android MediaSession.

## Activar controles de música
La primera vez, toca la tarjeta musical y habilita **PsBell controles multimedia** en el acceso a notificaciones de Android. Android requiere este permiso especial para que un launcher pueda leer las sesiones multimedia activas y enviar controles al reproductor. Luego abre Spotify, YouTube Music u otro reproductor compatible. Los controles dependen de que la aplicación exponga una sesión multimedia activa.

## Clima
Necesita conexión a Internet. La ciudad inicial es Temuco y se puede cambiar tocando el widget del tiempo.

## Compilar en GitHub
1. Crea un repositorio vacío en GitHub.
2. Sube el contenido de esta carpeta, incluida la carpeta oculta `.github`.
3. Abre la pestaña **Actions** y ejecuta **Build PsBell Launcher APK** (o espera el build automático tras subir a `main`).
4. Descarga el artefacto `PsBell-Launcher-debug` de la ejecución completada. Dentro estará `app-debug.apk`.

## Compilar localmente
Requisitos: Android Studio reciente, JDK 17 y Android SDK Platform 35. Abre esta carpeta en Android Studio y ejecuta **Build > Build Bundle(s) / APK(s) > Build APK(s)**. El APK queda en `app/build/outputs/apk/debug/app-debug.apk`.

## Notas
- Los controles multimedia requieren que el usuario active manualmente el acceso especial a notificaciones. PsBell no lee ni muestra el contenido de las notificaciones; usa el permiso únicamente para consultar sesiones de reproducción activas.
- Los iconos de PsBell son diseños vectoriales dibujados por la aplicación y no dependen del icono original instalado.
- El cajón de aplicaciones muestra los nombres de las aplicaciones instaladas y permite abrirlas.
