@file:Suppress("SpellCheckingInspection")

package com.boardgamegeek.util

import android.content.Context
import com.boardgamegeek.R
import com.boardgamegeek.extensions.ensureHttpsScheme
import java.util.Locale

/**
 * Converts XML returned from the BGG API into HTML.
 */
class XmlApiMarkupConverter(context: Context? = null) {
    private val replacerList: List<Replaceable>

    init {
        val spoiler = context?.getString(R.string.spoiler) ?: "Spoiler"

        replacerList = buildList {
            add(SimpleReplacer("\\n", "<br/>"))
            add(SimpleReplacer("\\[hr\\]", "<hr/>"))
            add(SimpleReplacer("\\[clear\\]", "<div style=\"clear:both\"></div>"))

            fun addPair(tag: String, replacementTag: String = tag) {
                add(SimpleReplacer.createStart(tag, replacementTag))
                add(SimpleReplacer.createEnd(tag, replacementTag))
            }

            addPair("b")
            addPair("i")
            addPair("u")
            addPair("-", "strike")
            add(SimpleReplacer("\\[floatleft\\]", "<div style=\"float:left\">"))
            add(SimpleReplacer("\\[/floatleft\\]", "</div>"))
            addPair("center")
            add(SimpleReplacer("\\[floatright\\]", "<div style=\"float:right\">"))
            add(SimpleReplacer("\\[/floatright\\]", "</div>"))
            add(WrapperReplacer("\\[COLOR=([^#].*?)\\]", "<span style=\"color:", "\">"))
            add(WrapperReplacer("\\[COLOR=#(.*?)\\]", "<span style=\"color:#", "\">"))
            add(SimpleReplacer("\\[/COLOR\\]", "</span>"))
            add(WrapperReplacer("\\[BGCOLOR=([^#].*?)\\]", "<span style=\"background-color:", "\">"))
            add(WrapperReplacer("\\[BGCOLOR=#(.*?)\\]", "<span style=\"background-color#:", "\">"))
            add(SimpleReplacer("\\[/BGCOLOR\\]", "</span>"))

            // TODO: determine when image is a PNG
            add(WrapperReplacer("\\[ImageID=(\\d+).*?\\]", "<div style=\"display:inline\"><img src=\"${IMAGES_URL}pic", "_t.jpg\"/></div>"))
            add(WrapperReplacer("\\[IMG\\](.*?)\\[/IMG\\]", "<div style=\"display:inline\"><img src=\"", "\"/></div>"))

            // TODO: YouTube, Vimeo, tweet, mp3
            add(GeekUrlReplacer())
            add(GeekLinkReplacer.createNumeric("thing"))
            add(GeekLinkReplacer.createNumeric("thread"))
            add(GeekLinkReplacer.createNumeric("article", "reply")) // TODO: add #id
            add(GeekLinkReplacer.createNumeric("geeklist", "GeekList"))
            add(GeekLinkReplacer.createNumeric("filepage", "file"))
            add(GeekLinkReplacer.createNumeric("person"))
            add(GeekLinkReplacer.createNumeric("company"))
            add(GeekLinkReplacer.createNumeric("property"))
            add(GeekLinkReplacer.createNumeric("family"))
            add(GeekLinkReplacer.createNumeric("guild"))
            add(GeekLinkReplacer.createAlpha("user"))
            add(GeekLinkReplacer.createNumeric("question", "GeekQuestion"))
            add(GeekLinkReplacer.createNumeric("media", "podcast episode"))
            add(GeekLinkReplacer.createNumeric("blog"))
            add(GeekLinkReplacer.createNumeric("blogpost", "blog post"))

            add(SimpleReplacer("\\[q\\]", "Quote:<blockquote>"))
            add(WrapperReplacer("\\[q=\"(.*?)\"\\]", "", " wrote:<blockquote>"))
            add(SimpleReplacer("\\[/q\\]", "</blockquote>"))
            add(SimpleReplacer("\\[o\\]", "<details><summary>$spoiler</summary>"))
            add(SimpleReplacer("\\[/o\\]", "</details>"))
            addPair("c", "tt")
            add(UrlReplacer())
            add(UrlReplacer2())

            // TODO: roll
            // TODO: size isn't working
            add(WrapperReplacer("\\[size=(.*?)\\]", "<span font-size=\"", "px\">"))
            add(SimpleReplacer("\\[/size\\]", "</span>"))

            add(SimpleReplacer.createCustomImage("\\:\\)\\s", "smile.gif"))
            add(SimpleReplacer.createCustomImage("\\:\\(\\s", "sad.gif"))
            add(SimpleReplacer.createCustomImage("\\:D\\s", "biggrin.gif"))
            add(SimpleReplacer.createCustomImage("\\:p\\s", "tongue.gif"))
            add(SimpleReplacer.createCustomImage("\\;\\)\\s", "wink.gif"))
            add(SimpleReplacer.createImage("what", "rock.gif"))
            add(SimpleReplacer.createGif("wow"))
            add(SimpleReplacer.createGif("angry"))
            add(SimpleReplacer.createGif("cool"))
            add(SimpleReplacer.createGif("laugh"))
            add(SimpleReplacer.createGif("meeple"))
            add(SimpleReplacer.createGif("surprise"))
            add(SimpleReplacer.createGif("blush"))
            add(SimpleReplacer.createGif("snore"))
            add(SimpleReplacer.createGif("cry"))
            add(SimpleReplacer.createGif("kiss"))
            add(SimpleReplacer.createGif("modest"))
            add(SimpleReplacer.createGif("whistle"))
            add(SimpleReplacer.createGif("devil"))
            add(SimpleReplacer.createGif("soblue"))
            add(SimpleReplacer.createGif("yuk"))
            add(SimpleReplacer.createGif("gulp"))
            add(SimpleReplacer.createGif("shake"))
            add(SimpleReplacer.createGif("arrrh"))
            add(SimpleReplacer.createGif("zombie"))
            add(SimpleReplacer.createGif("robot"))
            add(SimpleReplacer.createGif("ninja"))
            add(SimpleReplacer.createGif("sauron"))
            add(SimpleReplacer.createGif("goo"))
            add(SimpleReplacer.createImage("star", "star_yellow.gif"))
            add(SimpleReplacer.createImage("halfstar", "star_yellowhalf.gif"))
            add(SimpleReplacer.createImage("nostar", "star_white.gif"))
            add(SimpleReplacer.createImage("gg", "geekgold.gif"))
            add(SimpleReplacer.createGif("bag"))
            add(SimpleReplacer.createGif("bacon"))
            add(SimpleReplacer.createGif("caravan"))

            fun addCamelImage(color: String) = add(SimpleReplacer.createImage("${color}camel", "camel_$color.gif"))
            addCamelImage("mint")
            addCamelImage("lime")
            addCamelImage("grape")
            addCamelImage("lemon")
            addCamelImage("orange")
            add(SimpleReplacer.createGif("goldencamel"))

            fun addTajImage(color: String) = add(SimpleReplacer.createImage("${color}taj", "taj_$color.gif"))
            addTajImage("blue")
            addTajImage("brown")
            addTajImage("gray")
            addTajImage("maroon")
            addTajImage("tan")
            addTajImage("white")

            add(SimpleReplacer.createImage("thumbsup", "thumbs-up.gif"))
            add(SimpleReplacer.createImage("thumbsdown", "thumbs-down.gif"))
            add(SimpleReplacer.createGif("coffee"))
            add(SimpleReplacer.createGif("tobacco"))
            add(SimpleReplacer.createGif("indigo"))
            add(SimpleReplacer.createGif("sugar"))
            add(SimpleReplacer.createGif("corn"))
            add(SimpleReplacer.createGif("colonist"))
            add(SimpleReplacer.createGif("1vp"))
            add(SimpleReplacer.createGif("5vp"))
            add(SimpleReplacer.createGif("1db"))
            add(SimpleReplacer.createGif("5db"))

            for (i in 0..9) {
                add(SimpleReplacer.createImage("d10-$i", "d10-$i.gif"))
            }

            add(SimpleReplacer.createImage("city", "ttr_city.gif"))
            fun addTrainImage(color: String) = add(SimpleReplacer.createImage("${color}train", "ttr_$color.gif"))
            addTrainImage("red")
            addTrainImage("green")
            addTrainImage("blue")
            addTrainImage("yellow")
            addTrainImage("black")
            addTrainImage("purple")
            addTrainImage("white")

            add(SimpleReplacer.createGif("wood"))
            add(SimpleReplacer.createGif("wheat"))
            add(SimpleReplacer.createGif("sheep"))
            add(SimpleReplacer.createGif("ore"))
            add(SimpleReplacer.createGif("brick"))
            add(SimpleReplacer.createGif("cinnamon"))
            add(SimpleReplacer.createGif("clove"))
            add(SimpleReplacer.createGif("ginger"))
            add(SimpleReplacer.createGif("nutmeg"))
            add(SimpleReplacer.createGif("pepper"))
            add(SimpleReplacer.createGif("coal"))
            add(SimpleReplacer.createGif("oil"))
            add(SimpleReplacer.createGif("trash"))
            add(SimpleReplacer.createGif("nuclear"))

            for (i in 1..6) {
                add(SimpleReplacer.createImage("d6-$i", "die-white-$i.gif"))
                add(SimpleReplacer.createImage("bd6-$i", "die-black-$i.gif"))
            }

            add(SimpleReplacer.createPng("tankard"))
            add(SimpleReplacer.createPng("jug"))
            add(SimpleReplacer.createPng("chalice"))
            add(SimpleReplacer.createGif("worker"))
            add(SimpleReplacer.createGif("building"))
            add(SimpleReplacer.createGif("aristocrat"))
            add(SimpleReplacer.createGif("trade"))
            add(SimpleReplacer.createPng("arrowN"))
            add(SimpleReplacer.createPng("arrowNE"))
            add(SimpleReplacer.createPng("arrowE"))
            add(SimpleReplacer.createPng("arrowSE"))
            add(SimpleReplacer.createPng("arrowS"))
            add(SimpleReplacer.createPng("arrowSW"))
            add(SimpleReplacer.createPng("arrowW"))
            add(SimpleReplacer.createPng("arrowNW"))
            add(SimpleReplacer.createPng("power"))
            add(SimpleReplacer.createPng("XBA"))
            add(SimpleReplacer.createPng("XBB"))
            add(SimpleReplacer.createPng("XBX"))
            add(SimpleReplacer.createPng("XBY"))
            add(SimpleReplacer.createPng("PSC"))
            add(SimpleReplacer.createPng("PSS"))
            add(SimpleReplacer.createPng("PST"))
            add(SimpleReplacer.createPng("PSX"))
            add(SimpleReplacer.createPng("WiiH"))
            add(SimpleReplacer.createPng("Wii1"))
            add(SimpleReplacer.createPng("Wii2"))
            add(SimpleReplacer.createPng("WiiA"))
            add(SimpleReplacer.createPng("WiiB"))
            add(SimpleReplacer.createPng("WiiC"))
            add(SimpleReplacer.createPng("WiiX"))
            add(SimpleReplacer.createPng("WiiY"))
            add(SimpleReplacer.createPng("WiiZ"))
            add(SimpleReplacer.createPng("Wii\\+"))
            add(SimpleReplacer.createPng("Wii-"))
            add(SimpleReplacer.createImage("!block", "bang_block.png"))
            add(SimpleReplacer.createImage("\\?block", "question_block.png"))
            add(SimpleReplacer.createImage("blank", "tiles/BLANK.gif"))
            add(UpperCaseReplacer("\\:([A-Za-z])\\:", "<img src=\"${STATIC_IMAGES_URL}tiles/", ".gif\"/>"))
            add(WrapperReplacer("\\:k([A-Za-z])\\:", "<img src=\"${STATIC_IMAGES_URL}k", ".png\"/>"))
        }
    }

    fun toHtml(text: String, prewrap: Boolean = true): String {
        if (text.isEmpty()) return ""
        var replacedText = text
        for (replacer in replacerList) {
            replacedText = replacer.replace(replacedText)
        }
        return if (prewrap)
            "<div style=\"white-space: pre-wrap\">$replacedText</div>"
        else
            replacedText
    }

    fun strip(text: String): String {
        if (text.isEmpty()) return ""
        var strippedText = text
        for (replacer in replacerList) {
            strippedText = replacer.strip(strippedText)
        }
        return strippedText
    }

    private interface Replaceable {
        fun replace(text: String): String
        fun strip(text: String): String
    }

    private class SimpleReplacer(pattern: String, private val replacement: String) : Replaceable {
        private val regex = Regex(pattern, RegexOption.IGNORE_CASE)

        override fun replace(text: String) = text.replace(regex, replacement)
        override fun strip(text: String) = text.replace(regex, "")

        companion object {
            fun createStart(tag: String, replacementTag: String = tag) = SimpleReplacer("\\[$tag\\]", "<$replacementTag>")
            fun createEnd(tag: String, replacementTag: String = tag) = SimpleReplacer("\\[/$tag\\]", "</$replacementTag>")
            fun createGif(image: String) = SimpleReplacer("\\:$image\\:", "<img src=\"$STATIC_IMAGES_URL$image.gif\"/>")
            fun createPng(image: String) = SimpleReplacer("\\:$image\\:", "<img src=\"$STATIC_IMAGES_URL$image.png\"/>")
            fun createImage(image: String, imageFile: String) = SimpleReplacer("\\:$image\\:", "<img src=\"$STATIC_IMAGES_URL$imageFile\"/>")
            fun createCustomImage(image: String, imageFile: String) = SimpleReplacer(image, "<img src=\"$STATIC_IMAGES_URL$imageFile\"/>")
        }
    }

    private class WrapperReplacer(pattern: String, private val prefix: String, private val suffix: String) : Replaceable {
        private val regex = Regex(pattern, RegexOption.IGNORE_CASE)

        override fun replace(text: String) = text.replace(regex) { "$prefix${it.groupValues[1]}$suffix" }
        override fun strip(text: String) = text.replace(regex) { it.groupValues[1] }
    }

    private class UpperCaseReplacer(pattern: String, private val prefix: String, private val suffix: String) : Replaceable {
        private val regex = Regex(pattern, RegexOption.IGNORE_CASE)

        override fun replace(text: String) = text.replace(regex) {
            "$prefix${it.groupValues[1].uppercase(Locale.getDefault())}$suffix"
        }
        override fun strip(text: String) = text.replace(regex) {
            it.groupValues[1].uppercase(Locale.getDefault())
        }
    }

    private class UrlReplacer : Replaceable {
        private val regex = Regex("\\[url](.*?)\\[/url]", RegexOption.IGNORE_CASE)

        override fun replace(text: String) = text.replace(regex) {
            val url = it.groupValues[1].ensureHttpsScheme()
            "<a href=\"$url\">$url</a>"
        }

        override fun strip(text: String) = text.replace(regex) {
            it.groupValues[1].ensureHttpsScheme().orEmpty()
        }
    }

    private class UrlReplacer2 : Replaceable {
        private val regex = Regex("\\[url=(.*?)](.*?)\\[/url]", RegexOption.IGNORE_CASE)

        override fun replace(text: String) = text.replace(regex) {
            val url = it.groupValues[1].ensureHttpsScheme()
            val displayText = it.groupValues[2]
            val content = displayText.ifEmpty { url.toString() }
            "<a href=\"$url\">$content</a>"
        }

        override fun strip(text: String) = text.replace(regex) {
            it.groupValues[2].ifBlank { it.groupValues[1].ensureHttpsScheme().orEmpty() }
        }
    }

    private class GeekUrlReplacer : Replaceable {
        private val regex = Regex("\\[geekurl=(.*?)](.*?)\\[/geekurl]", RegexOption.IGNORE_CASE)

        override fun replace(text: String) = text.replace(regex) {
            val path = it.groupValues[1]
            val displayText = it.groupValues[2]
            val content = displayText.ifEmpty { path }
            "<a href=\"$BASE_URL$path\">$content</a>"
        }

        override fun strip(text: String) = text.replace(regex) {
            it.groupValues[2].ifEmpty { it.groupValues[1] }
        }
    }

    private class GeekLinkReplacer private constructor(
        pattern: String,
        private val url: String,
        private val displayPrefix: String
    ) : Replaceable {
        private val regex = Regex(pattern, RegexOption.IGNORE_CASE)

        override fun replace(text: String) = text.replace(regex) {
            val id = it.groupValues[1]
            val displayText = it.groupValues[2]
            val content = displayText.ifBlank { "$displayPrefix $id" }
            "<a href=\"$url$id\">$content</a>"
        }

        override fun strip(text: String) = text.replace(regex) {
            val id = it.groupValues[1]
            val displayText = it.groupValues[2]
            displayText.ifBlank { "$displayPrefix $id" }
        }

        companion object {
            fun createAlpha(path: String) = GeekLinkReplacer("\\[$path=(.*?)\\](.*?)\\[/$path\\]", "$BASE_URL/$path/", path)
            fun createNumeric(path: String, display: String = path) = GeekLinkReplacer("\\[$path=(\\d+)\\](.*?)\\[/$path\\]", "$BASE_URL/$path/", display)
        }
    }

    companion object {
        private const val BASE_URL = "https://boardgamegeek.com"
        private const val STATIC_IMAGES_URL = "https://cf.geekdo-static.com/images/"
        private const val IMAGES_URL = "https://cf.geekdo-images.com/images/"
    }
}
