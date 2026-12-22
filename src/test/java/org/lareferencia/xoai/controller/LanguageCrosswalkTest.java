package org.lareferencia.xoai.controller;

import java.io.File;
import java.io.StringReader;
import javax.xml.transform.dom.DOMResult;
import javax.xml.transform.stream.StreamSource;
import net.sf.saxon.TransformerFactoryImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import static org.junit.jupiter.api.Assertions.*;

class LanguageCrosswalkTest {
    private static final String XOAI = """
            <metadata xmlns="http://www.lyncode.com/xoai"><element name="dc">
              <element name="title">
                <element name="none">
                  <element name="es"><field name="value">Primero</field></element>
                  <field name="value">Segundo</field>
                </element>
                <element name="pt"><field name="value">Terceiro</field></element>
                <element name="alternative"><element name="en"><field name="value">Fourth</field></element></element>
              </element>
              <element name="rights"><element name="none">
                <field name="value">Right one</field>
                <element name="es"><field name="value">Right two</field></element>
              </element></element>
              <element name="publisher"><element name="none">
                <element name="pt"><field name="value">Press one</field></element>
                <field name="value">Press two</field>
              </element></element>
              <element name="subject"><element name="none"><element name="es"><field name="value">Mapas</field></element></element></element>
              <element name="description"><element name="none"><element name="es"><field name="value">Resumen</field></element></element></element>
            </element></metadata>""";

    private Document export(String format) throws Exception {
        var file = new File("config/crosswalks/oai/metadataFormats", format + ".xsl");
        var result = new DOMResult();
        new TransformerFactoryImpl().newTransformer(new StreamSource(file)).transform(new StreamSource(new StringReader(XOAI)), result);
        return (Document) result.getNode();
    }

    @ParameterizedTest
    @ValueSource(strings = {"rdf", "etdms", "didl", "mods", "mets", "qdc", "marc", "ore", "uketd_dc"})
    void keepsMainTitleWhenTheFirstValueHasALanguage(String format) throws Exception {
        String text = export(format).getDocumentElement().getTextContent();
        assertTrue(text.contains("Primero"), format);
        if (!format.equals("ore")) assertTrue(text.contains("Mapas"), format);
        if (format.equals("rdf") || format.equals("etdms") || format.equals("didl")) {
            assertTrue(text.contains("Resumen"), format);
            assertFalse(text.contains("Fourth"), "An alternative title is not a main title");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"rdf", "etdms", "didl", "qdc", "mods"})
    void doesNotSortMixedValuesByLanguageDepth(String format) throws Exception {
        var doc = export(format);
        var rights = doc.getElementsByTagNameNS("*", format.equals("mods") ? "accessCondition" : "rights");
        assertEquals(2, rights.getLength());
        assertEquals("Right one", rights.item(0).getTextContent());
        assertEquals("Right two", rights.item(1).getTextContent());
        if (!format.equals("mods")) {
            var publishers = doc.getElementsByTagNameNS("*", "publisher");
            assertEquals(2, publishers.getLength());
            assertEquals("Press one", publishers.item(0).getTextContent());
            assertEquals("Press two", publishers.item(1).getTextContent());
        }
    }

    @Test
    void metsUsesAUtcCreationTimestamp() throws Exception {
        var header = (Element) export("mets").getElementsByTagNameNS("*", "metsHdr").item(0);
        assertDoesNotThrow(() -> java.time.Instant.parse(header.getAttribute("CREATEDATE")));
    }

    @Test
    void dimOmitsPlaceholderQualifierAndKeepsNativeLanguageAndRealQualifier() throws Exception {
        var fields = export("dim").getElementsByTagNameNS("*", "field");
        var first = (Element) fields.item(0);
        assertFalse(first.hasAttribute("qualifier"));
        assertEquals("es", first.getAttribute("lang"));
        assertFalse(((Element) fields.item(1)).hasAttribute("lang"));
        assertEquals("pt", ((Element) fields.item(2)).getAttribute("lang"));
        assertEquals("alternative", ((Element) fields.item(3)).getAttribute("qualifier"));
        assertEquals("en", ((Element) fields.item(3)).getAttribute("lang"));
    }
}
