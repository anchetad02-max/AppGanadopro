# Guía de publicación en Google Play — GanadoPro

Todo el código de privacidad, eliminación de cuenta/datos, reglas R8 y protección de registros de producción ya quedó listo dentro del proyecto. Solo faltan estos pasos externos en **Google Play Console** y **Firebase / Google Cloud**:

## 1. Publicar la Política de Privacidad (URL HTTPS)
Ya tienes la página lista en:
- `public/privacy-policy.html` (página web lista para publicar)
- `PRIVACY_POLICY.md` (versión en texto)

Súbela a un alojamiento HTTPS gratuito (por ejemplo **GitHub Pages**, **Firebase Hosting** o **Netlify**) y pega esa URL en:
- **Play Console → Contenido de la app → Política de privacidad**
- **Play Console → Contenido de la app → Eliminación de cuenta** (puedes usar la misma URL terminada en `#eliminar-datos`)

## 2. Formulario de Seguridad de los Datos (Data Safety)
Marca **Sí** a la recopilación de datos (opcional según funciones usadas) y declara:
- **Cifrado en tránsito:** **Sí** (todo viaja por HTTPS/TLS).
- **Eliminación de datos:** **Sí**, disponible dentro de la app (`Cuenta → Eliminar cuenta y datos`) y por correo (`Anchetad02@gmail.com`).
- **¿Se comparten datos con terceros o se usan para publicidad?** **No**.
- **Tipos de datos:**
  - **Información personal → Nombre / Dirección de correo electrónico / ID de usuario** — *Opcional (al iniciar sesión con Google)* — Propósito: funcionalidad de la app y gestión de cuenta.
  - **Calendario → Eventos del calendario** — *Opcional (solo si activas la sincronización)* — Propósito: funcionalidad de la app.
  - **Archivos y documentos** — *Opcional (solo si activas respaldo en Google Drive con `drive.file`)* — Propósito: funcionalidad de la app (respaldo).

## 3. Huellas SHA-1 / SHA-256 en Firebase (obligatorio para Google Sign-In)
1. Sube tu primer **AAB** en *Prueba interna* de Play Console.
2. Ve a **Configuración → Integridad de la app → Firma de aplicaciones de Play** y copia las huellas **SHA-1** y **SHA-256** del *certificado de firma de la app*.
3. Agrégalas en **Firebase Console → Configuración del proyecto → GanadoPro (`com.aistudio.ganaderia.vrmkqp`)**.
4. Descarga el `google-services.json` actualizado solo si cambiaste de proyecto Firebase.

## 4. Pantalla de consentimiento OAuth (Google Cloud)
En Google Cloud Console (proyecto `gen-lang-client-0573878842`):
- Configura el nombre **GanadoPro**, correo de soporte (`Anchetad02@gmail.com`) y el enlace de la **Política de privacidad**.
- Como la app usa `https://www.googleapis.com/auth/drive.file` y `https://www.googleapis.com/auth/calendar.events`, verifica si la consola pide enviar la verificación de la app antes de pasar de "Prueba" a "Producción".

## 5. Actualizaciones y endurecimiento opcional en release
- **No configures `UPDATE_MANIFEST_URL`** en compilaciones de Google Play (la app oculta automáticamente el botón de actualización externa cuando está vacío).
- **Ofuscación R8:** Las reglas completas ya están listas en `app/proguard-rules.pro`. Cuando compiles un *release* firmado en Android Studio, puedes activar `isMinifyEnabled = true` en `app/build.gradle.kts` y probar el APK/AAB final antes de publicarlo.
- **Firebase App Check (recomendado):** En Firebase Console → *App Check*, registra la app Android con **Play Integrity** para proteger tu cuota de Firestore frente a abusos.
