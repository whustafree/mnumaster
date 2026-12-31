package com.whustafree.mnumaster

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL

internal data class NewsItem(val title: String, val link: String, val date: String, val source: String)

/** Lector RSS/Atom local. Solo accede a la red si el usuario añadió fuentes. */
internal object RssRepository {

    suspend fun fetch(feeds: List<String>): List<NewsItem> = withContext(Dispatchers.IO) {
        feeds.flatMap { url -> runCatching { load(url) }.getOrDefault(emptyList()) }
            .sortedByDescending { it.date }
            .take(60)
    }

    suspend fun preview(url: String): String? = withContext(Dispatchers.IO) {
        runCatching { load(url).firstOrNull()?.title }.getOrNull()
    }

    fun parseOpml(xml: String): List<String> {
        val result = mutableListOf<String>()
        runCatching {
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(StringReader(xml))
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name.equals("outline", true)) {
                    val xmlUrl = parser.getAttributeValue(null, "xmlUrl")
                        ?: parser.getAttributeValue(null, "xmlurl")
                    if (!xmlUrl.isNullOrBlank() && xmlUrl.startsWith("http")) result.add(xmlUrl)
                }
                event = parser.next()
            }
        }
        return result.distinct()
    }

    fun toOpml(feeds: List<String>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<opml version=\"2.0\"><head><title>mnumaster feeds</title></head><body>\n")
        feeds.forEach { append("<outline type=\"rss\" xmlUrl=\"").append(escape(it)).append("\" />\n") }
        append("</body></opml>\n")
    }

    private fun escape(s: String) = s.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;")

    private fun load(url: String): List<NewsItem> {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 6000
        conn.readTimeout = 6000
        conn.setRequestProperty("User-Agent", "mnumaster/1.0")
        val xml = conn.inputStream.bufferedReader().use { it.readText() }
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(StringReader(xml))
        val items = mutableListOf<NewsItem>()
        var tag = ""
        var title = ""
        var link = ""
        var date = ""
        var inItem = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name.lowercase()
                    if (tag == "item" || tag == "entry") { inItem = true; title = ""; link = ""; date = "" }
                    if (inItem && (tag == "title" || tag == "link" || tag == "pubdate" || tag == "published" || tag == "updated")) {
                        val text = if (tag == "link" && parser.attributeCount > 0) {
                            (0 until parser.attributeCount).firstOrNull { parser.getAttributeName(it) == "href" }
                                ?.let { parser.getAttributeValue(it) }.orEmpty()
                        } else {
                            parser.nextText().ifEmpty { "" }
                        }
                        when (tag) {
                            "title" -> title = strip(text)
                            "link" -> if (link.isBlank()) link = text.trim()
                            else -> if (date.isBlank()) date = text.trim()
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name.lowercase() in listOf("item", "entry") && inItem) {
                        if (title.isNotBlank()) items.add(NewsItem(title, link, date, URL(url).host))
                        inItem = false
                    }
                    tag = ""
                }
            }
            event = parser.next()
        }
        return items.take(25)
    }

    private fun strip(html: String): String = html
        .replace(Regex("<[^>]+>"), "")
        .replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&lt;", "<").replace("&gt;", ">")
        .replace("\\s+".toRegex(), " ").trim()
}
