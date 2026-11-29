# Vivo — cliente Android de directos (Kotlin + Compose)

Inicio (más vistos), Siguiendo (tus canales en directo), Explorar, Buscar y ver directo con chat (leer y escribir).
Usa solo vías oficiales: API Helix, reproductor embebido, chat IRC y login OAuth.

## Arrancar
1. Entra en https://dev.twitch.tv/console y crea una aplicación:
   - Tipo de cliente: **Public** (necesario para el login por código de dispositivo, no requiere secreto).
   - URL de redirección OAuth: `http://localhost` (el formulario la exige, no se usa).
2. En `local.properties`: `twitch.clientId=TU_CLIENT_ID`
3. Abre la carpeta en Android Studio y ejecuta. Pulsa "Iniciar sesión", autoriza en el navegador y vuelve a la app.

Scopes: user:read:follows, chat:read, chat:edit. El token se guarda en SharedPreferences privadas.
Seguir/dejar de seguir no está disponible: Twitch retiró esa función de su API pública.
Marca propia: no uses el nombre ni logos del original. Revisa sus términos para desarrolladores antes de distribuir.

## Instalar en tu móvil
**Opción A, Android Studio (cable o Wi-Fi):**
1. Móvil: Ajustes > Acerca del teléfono > toca 7 veces "Número de compilación"; luego Opciones de desarrollador > activa "Depuración USB" (o "Depuración inalámbrica").
2. Conecta el móvil, acepta el aviso en pantalla, elige tu móvil arriba en Android Studio y pulsa Run.
**Opción B, sin Android Studio:** sube la carpeta a un repo de GitHub, añade el secreto `TWITCH_CLIENT_ID` (Settings > Secrets > Actions) y ejecuta el workflow "Build APK". Descarga `vivo-debug-apk`, pásalo al móvil e instálalo (permitir fuentes desconocidas).
