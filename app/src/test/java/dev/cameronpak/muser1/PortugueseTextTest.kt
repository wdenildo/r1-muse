package dev.cameronpak.muser1

import java.io.File
import org.junit.Assert.*
import org.junit.Test

/** Phone port: Portuguese (Brazil) is held to the same coverage as Italian. */
class PortugueseTextTest {
    @Test fun everyThreeLanguageTextHasPortuguese() {
        val literal = "\"((?:[^\"\\\\]|\\\\.)*)\""
        val call = Regex("\\b(?:t|funText|UiText\\.text)\\(\\s*(?:(?:this(?:@\\w+)?|context)\\s*,\\s*)?$literal\\s*,\\s*$literal\\s*,\\s*$literal")
        val english = File("src/main/java").walk().filter { it.extension == "kt" }.flatMap { file ->
            call.findAll(file.readText()).map { it.groupValues[3] } }
            .filterNot { '$' in it }.map { it.replace("\\n", "\n") }.toSet()
        assertTrue("found only ${english.size} texts", english.size > 200)
        assertEquals(emptyList<String>(), (english + UiText.rows.map { it[2] }).filterNot(PortugueseText::has).sorted())
    }
    @Test fun linesWithAValueKeepIt() {
        assertEquals("Bateria fraca: 12%", PortugueseText.of("Battery low: 12%"))
        assertEquals("Círculo, corte 10%", PortugueseText.of("Circle, cut 10%"))
        assertEquals("Sinal 3/4", PortugueseText.of("Signal 3/4"))
        assertEquals("chuva 40%", PortugueseText.of("40% rain"))
        assertEquals("Transcrevendo: Coreano", PortugueseText.of("Transcribing Korean"))
    }
    @Test fun otherLanguagesReachPortugueseAndUnknownTextPasses() {
        assertEquals("Cancelar", UiText.translate(DisplayLanguage.PT, "취소"))
        assertEquals("Cancelar", UiText.translate(DisplayLanguage.PT, "Cancel"))
        assertEquals("O trem sai às 9", UiText.translate(DisplayLanguage.PT, "O trem sai às 9"))
        assertEquals("Segure o personagem ou o Volume − para falar", UiText.translate(DisplayLanguage.PT, "Hold the character or Volume − to talk"))
    }
    @Test fun weatherAndWaitingInPortuguese() {
        assertEquals("Céu limpo", ClockWeather.description(DisplayLanguage.PT, 0))
        assertEquals("Tempestade", ClockWeather.description(DisplayLanguage.PT, 99))
        assertEquals("Pensando…", ReplyWaiting.phrase(WaitingTopic.THINKING, "pt", 0))
        assertEquals("Verificando o clima…", ReplyWaiting.phrase(ReplyWaiting.topic("vai chover amanhã?"), "pt", 0))
        assertEquals("Só um momento, vou verificar.", ReplyWaiting.voice("pt"))
    }
    @Test fun laterSettingsHavePortuguese() {
        val shown = listOf("Rotation", "Without Muse's voice", VoiceFallback.label(true), VoiceFallback.label(false)) + Tumble.entries.map { it.label }
        assertEquals(emptyList<String>(), shown.filterNot(PortugueseText::has))
    }
}
