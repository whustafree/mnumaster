package com.whustafree.mnumaster

import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.SystemInstruction
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest

/** Asistente en dispositivo con Gemini Nano (ML Kit GenAI / AICore).
 *  Si el teléfono no tiene el modelo disponible, devuelve null y se usa el motor de reglas local. */
internal object OnDeviceAi {

    private val KEYS = mapOf(
        "communication" to "comunicación",
        "social" to "redes sociales",
        "photo" to "fotos y vídeo",
        "games" to "juegos",
        "productivity" to "productividad y estudio",
        "shopping" to "compras",
        "finance" to "finanzas y banca",
        "health" to "salud y deporte",
        "travel" to "viajes y mapas",
        "tools" to "herramientas y sistema",
    )

    suspend fun available(): Boolean = runCatching {
        Generation.getClient().checkStatus() != 0
    }.getOrDefault(false)

    /** Traduce una orden libre a una clave de carpeta, o null si no se puede. */
    suspend fun folderKeyFor(prompt: String): String? = runCatching {
        val model = Generation.getClient()
        if (model.checkStatus() == 0) return null
        val instruction = buildString {
            append("Eres el organizador de un launcher de Android. ")
            append("Dada una orden del usuario, devuelve SOLO una de estas claves en minúsculas, sin explicación: ")
            append(KEYS.keys.joinToString(", "))
            append(". Si la orden no pide organizar apps por tipo, devuelve NINGUNA.")
        }
        val response = model.generateContent(
            generateContentRequest(SystemInstruction(instruction), TextPart(prompt)) {}
        )
        val text = response.candidates.firstOrNull()?.text?.trim()?.lowercase() ?: return null
        KEYS.keys.firstOrNull { key -> text == key || text.contains(key) }
    }.getOrNull()

    /** Palabra clave en español que entiende el motor de reglas del núcleo Rust. */
    fun keywordFor(key: String): String = KEYS[key] ?: key
}
