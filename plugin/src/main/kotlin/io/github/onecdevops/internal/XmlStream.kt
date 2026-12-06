package io.github.onecdevops.internal

import java.io.File
import javax.xml.stream.XMLInputFactory
import javax.xml.stream.XMLStreamConstants
import javax.xml.stream.XMLStreamReader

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

internal fun XMLStreamReader.firstChildTag(): String? {
    while (hasNext()) {
        when (next()) {
            XMLStreamConstants.START_ELEMENT -> return localName
            XMLStreamConstants.END_ELEMENT -> return null
        }
    }
    return null
}

internal fun XMLStreamReader.skipElement() {
    var depth = 1
    while (depth > 0 && hasNext()) {
        when (next()) {
            XMLStreamConstants.START_ELEMENT -> depth++
            XMLStreamConstants.END_ELEMENT -> depth--
        }
    }
}
