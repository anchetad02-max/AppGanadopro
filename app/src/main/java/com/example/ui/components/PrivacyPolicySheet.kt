package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun PrivacyPolicySheet(
    onDismiss: () -> Unit
) {
    GuardedFormSheet(
        title = "Política de privacidad",
        subtitle = "GanadoPro • Actualizada el 31/12/2026",
        hasUnsavedChanges = false,
        onDismiss = onDismiss,
        footerCloseLabel = "Entendido"
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "Privacidad protegida",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Tus datos son privados, se cifran en tránsito y nunca se venden ni se comparten con terceros.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        PolicySection(
            title = "1. Datos que se utilizan",
            body = "• Cuenta de Google (opcional): nombre, correo e identificador de usuario para autenticar tu sesión y mantener tu hato separado.\n" +
                "• Perfil de la finca: nombre de la finca y del propietario que ingresas.\n" +
                "• Registros ganaderos: animales, lotes, vacunas, baños de aspersión, pesajes, servicios, preñeces, partos y Banco de Semen.\n" +
                "• Calendario y Google Drive (opcionales): solo si activas la sincronización o el respaldo; se solicitan permisos mínimos (eventos de calendario y archivos creados por la app)."
        )

        PolicySection(
            title = "2. Almacenamiento y seguridad",
            body = "Los datos se guardan en tu dispositivo y, si inicias sesión con Google, en Firebase Cloud Firestore bajo una ruta privada accesible únicamente por tu cuenta. Todas las conexiones usan HTTPS/TLS y las reglas del servidor bloquean cualquier acceso no autorizado. La app no contiene anuncios ni solicita ubicación, cámara ni micrófono."
        )

        PolicySection(
            title = "3. Eliminación de cuenta y datos",
            body = "Puedes borrar tus registros en la nube, tus datos locales y tu cuenta desde el menú Cuenta → \"Eliminar cuenta y datos\" (o \"Eliminar todos los datos locales\" en modo dispositivo). También puedes solicitar la eliminación escribiendo a Anchetad02@gmail.com."
        )

        PolicySection(
            title = "4. Archivos externos y contacto",
            body = "Los respaldos en Google Drive y los eventos agregados a tu calendario permanecen bajo tu control en tus apps de Google. GanadoPro está orientada a uso profesional agropecuario y no está dirigida a menores de 13 años.\n\nContacto: Anchetad02@gmail.com"
        )
    }
}

@Composable
private fun PolicySection(
    title: String,
    body: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
