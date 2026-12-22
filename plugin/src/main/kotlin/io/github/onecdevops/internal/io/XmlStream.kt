package io.github.onecdevops.internal.io

import java.io.File
import javax.xml.stream.XMLInputFactory
import javax.xml.stream.XMLStreamConstants
import javax.xml.stream.XMLStreamReader

/**
 * Parses this XML file with DTD and external entities disabled, positions an [XMLStreamReader] at its
 * root element, and invokes [block].
 */
internal inline fun <T> File.readRootElement(block: XMLStreamReader.() -> T): T? {
    inputStream().buffered().use { stream ->
        val factory = XMLInputFactory.newInstance().apply {
            setProperty(XMLInputFactory.SUPPORT_DTD, false)
            setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false)
        }
        val reader = factory.createXMLStreamReader(stream)
        try {
            while (reader.hasNext()) {
                if (reader.next() == XMLStreamConstants.START_ELEMENT) {
                    return reader.block()
                }
            }
            return null
        } finally {
            reader.close()
        }
    }
}

/**
 * Iterates over direct child elements of the current element, passing each child's local name to [action].
 */
internal inline fun XMLStreamReader.forEachChild(action: (String) -> Unit) {
    while (hasNext()) {
        when (next()) {
            XMLStreamConstants.START_ELEMENT -> {
                action(localName)
                if (eventType == XMLStreamConstants.START_ELEMENT) skipElement()
            }

            XMLStreamConstants.END_ELEMENT -> return
        }
    }
}

/**
 * Advances to the first direct child element with local name [name] and returns `true`,
 * or `false` if none is found.
 */
internal fun XMLStreamReader.stepIntoChild(name: String): Boolean {
    while (hasNext()) {
        when (next()) {
            XMLStreamConstants.START_ELEMENT -> {
                if (localName == name) return true
                skipElement()
            }

            XMLStreamConstants.END_ELEMENT -> return false
        }
    }
    return false
}

/**
 * Advances to the first direct child element and returns its local name, or `null` if the current element
 * has no children.
 */
internal fun XMLStreamReader.firstChildTag(): String? {
    while (hasNext()) {
        when (next()) {
            XMLStreamConstants.START_ELEMENT -> return localName
            XMLStreamConstants.END_ELEMENT -> return null
        }
    }
    return null
}

/**
 * Skips the remainder of the current element, including nested children, stopping at its matching end tag.
 */
internal fun XMLStreamReader.skipElement() {
    var depth = 1
    while (depth > 0 && hasNext()) {
        when (next()) {
            XMLStreamConstants.START_ELEMENT -> depth++
            XMLStreamConstants.END_ELEMENT -> depth--
        }
    }
}
