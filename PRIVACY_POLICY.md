# Política de Privacidad de GanadoPro

**Última actualización:** 31 de diciembre de 2026  
**Aplicación:** GanadoPro (`com.aistudio.ganaderia.vrmkqp`)  
**Contacto:** Anchetad02@gmail.com

En **GanadoPro** respetamos tu privacidad y la confidencialidad de la información de tu finca. Esta política explica qué datos se utilizan, cómo se protegen y cómo puedes eliminarlos en cualquier momento.

## 1. Datos que recopilamos y procesamos
- **Cuenta de Google (opcional):** Si eliges iniciar sesión con Google, usamos tu identificador de usuario, nombre y correo electrónico únicamente para autenticar tu sesión y aislar tu hato privado en la nube.
- **Perfil de la finca:** Nombre de la finca y nombre del propietario que tú ingresas para personalizar encabezados y exportaciones.
- **Registros ganaderos:** Animales, lotes, vacunaciones, baños de aspersión, pesajes, servicios/inseminaciones, preñeces, partos y catálogo del Banco de Semen.
- **Calendario (opcional):** Solo si activas la sincronización de agenda, solicitamos permiso de calendario del dispositivo (`READ_CALENDAR` / `WRITE_CALENDAR`) o el permiso específico de eventos de Google Calendar (`calendar.events`) para crear o actualizar recordatorios de sanidad y reproducción.
- **Google Drive (opcional):** Solo si activas el respaldo en Drive, solicitamos el permiso mínimo `drive.file`, que permite acceder únicamente a los archivos de respaldo (JSON/Excel) creados por GanadoPro.

## 2. Cómo usamos y almacenamos tus datos
- Tus registros se almacenan en tu dispositivo (base de datos local) y, cuando inicias sesión con Google, se sincronizan en **Firebase Cloud Firestore** bajo una ruta privada vinculada exclusivamente a tu cuenta.
- **No vendemos, alquilamos ni compartimos** tus datos con terceros ni mostramos publicidad.
- No utilizamos permisos de ubicación, cámara, micrófono ni acceso amplio a fotos o archivos del teléfono.

## 3. Seguridad y cifrado
- Todas las comunicaciones con Firebase, Google Drive y Google Calendar viajan cifradas mediante **HTTPS/TLS**.
- Las reglas de seguridad de la base de datos bloquean por defecto cualquier acceso no autenticado y restringen la lectura y escritura únicamente al propietario de cada hato.
- En compilaciones de producción, los registros de diagnóstico excluyen correos electrónicos, identificadores de usuario y tráfico HTTP.

## 4. Eliminación de cuenta y datos
Puedes eliminar tus datos en cualquier momento de dos formas:
1. **Desde la aplicación:** Abre el menú de **Cuenta** (icono de perfil en la parte superior) → **Eliminar cuenta y datos** (o **Eliminar todos los datos locales** si trabajas sin cuenta en la nube). Esta acción elimina de forma permanente todos tus registros en la nube y en el dispositivo, además de tu cuenta de autenticación en Firebase.
2. **Por correo electrónico:** Escribe a **Anchetad02@gmail.com** con el asunto *"Eliminar datos GanadoPro"* indicando el correo de tu cuenta de Google. Procesaremos la solicitud en un plazo máximo de 7 días hábiles.

Nota: Los archivos de respaldo que hayas guardado en tu propia cuenta de Google Drive o eventos creados en tu calendario personal permanecen bajo tu control y puedes eliminarlos directamente desde Google Drive o Google Calendar.

## 5. Privacidad de menores
GanadoPro es una herramienta profesional de gestión agropecuaria y no está dirigida a menores de 13 años.

## 6. Cambios a esta política
Podemos actualizar esta política cuando añadamos nuevas funciones o requisitos regulatorios. La versión más reciente siempre estará disponible dentro de la aplicación y en esta página pública.
