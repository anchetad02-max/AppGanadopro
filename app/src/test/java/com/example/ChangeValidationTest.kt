package com.example

import com.example.ui.components.ChangeActionType
import com.example.ui.components.PendingChangeRequest
import com.example.ui.components.formatChangeCountLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangeValidationTest {

    @Test
    fun formatChangeCountLabelHandlesSingularAndPlural() {
        assertEquals("1 animal", formatChangeCountLabel(1, "animal", "animales"))
        assertEquals("4 animales", formatChangeCountLabel(4, "animal", "animales"))
        assertEquals("1 unidad", formatChangeCountLabel(1, "unidad", "unidades"))
        assertEquals("0 unidades", formatChangeCountLabel(0, "unidad", "unidades"))
    }

    @Test
    fun pendingChangeRequestUsesDefaultTitlesAndValidarRechazarLabels() {
        var executed = false
        val request = PendingChangeRequest(
            type = ChangeActionType.DELETE,
            summary = "Se eliminará este registro.",
            onConfirm = { executed = true }
        )
        assertEquals("Validar eliminación", request.title)
        assertEquals("ELIMINAR", request.type.badgeLabel)
        assertEquals("Validar", request.confirmLabel)
        assertEquals("Rechazar", request.rejectLabel)
        assertFalse(executed)

        request.onConfirm()
        assertTrue(executed)
    }

    @Test
    fun actionTypesHaveDistinctSpanishBadges() {
        assertEquals("AÑADIR", ChangeActionType.ADD.badgeLabel)
        assertEquals("MODIFICAR", ChangeActionType.UPDATE.badgeLabel)
        assertEquals("ELIMINAR", ChangeActionType.DELETE.badgeLabel)
    }
}
