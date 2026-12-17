package com.sebastianstrus.chesshub.localization

import com.sebastianstrus.chesshub.data.language.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Keeps the 50 languages complete: a missing text or placeholder would only be noticed by the people who speak it. */
class TranslationsTest {

    private val resources = File("src/main/res")

    private val languages = resources.listFiles { file -> File(file, "strings.xml").exists() }!!.sortedBy { it.name }

    /** All texts of a language. The forms of a plural follow its name after a slash. */
    private fun texts(directory: File): Map<String, String> = buildMap {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(directory, "strings.xml"))
        val entries = document.documentElement.childNodes
        for (index in 0 until entries.length) {
            val entry = entries.item(index) as? Element ?: continue
            if (entry.getAttribute("translatable") == "false") continue
            val name = entry.getAttribute("name")
            if (entry.tagName == "string") {
                put(name, entry.textContent)
            } else {
                val forms = entry.getElementsByTagName("item")
                for (form in 0 until forms.length) {
                    val item = forms.item(form) as Element
                    put("$name/${item.getAttribute("quantity")}", item.textContent)
                }
            }
        }
    }

    private fun Map<String, String>.names() = keys.map { it.substringBefore('/') }.toSet()

    private val placeholder = Regex("""%(\d+\$)?[sd]""")

    private fun placeholders(text: String) =
        placeholder.findAll(text.replace("%%", "")).map { it.value.replace(Regex("""\d+\$"""), "") }.sorted().toList()

    private val english = texts(File(resources, "values"))

    @Test
    fun `every language has every text`() {
        assertEquals(50, languages.size)
        for (language in languages) assertEquals(language.name, english.names(), texts(language).names())
    }

    @Test
    fun `no text is empty`() {
        for (language in languages) for ((name, text) in texts(language)) {
            assertTrue("${language.name}: $name", text.isNotBlank())
        }
    }

    @Test
    fun `placeholders are the same as in English`() {
        for (language in languages) for ((name, text) in texts(language)) {
            // The form for a single thing may be written without the number.
            val (base, quantity) = name.substringBefore('/') to name.substringAfter('/', "")
            val expected = placeholders(english[name] ?: english.getValue("$base/other"))
            val actual = placeholders(text)
            val isFine = actual == expected || quantity in setOf("zero", "one", "two") && actual.size < expected.size
            assertTrue("${language.name}: $name: $text", isFine)
        }
    }

    @Test
    fun `every plural has a form for all other numbers`() {
        for (language in languages) {
            val texts = texts(language)
            for (name in texts.keys.filter { '/' in it }.map { it.substringBefore('/') }.toSet()) {
                assertTrue("${language.name}: $name", "$name/other" in texts)
            }
        }
    }

    @Test
    fun `Android and the settings offer the same languages`() {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(resources, "xml/locales_config.xml"))
        val offered = document.getElementsByTagName("locale")
        val names = List(offered.length) { (offered.item(it) as Element).getAttribute("android:name") }
        assertEquals(names.toSet(), AppLanguage.entries.map { it.tag }.toSet())
        assertEquals(languages.size, names.size)
    }
}
