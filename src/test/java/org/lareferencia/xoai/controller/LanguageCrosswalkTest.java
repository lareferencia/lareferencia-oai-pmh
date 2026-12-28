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
        return export(format, XOAI);
    }

    private Document export(String format, String xml) throws Exception {
        var file = new File("config/crosswalks/oai/metadataFormats", format + ".xsl");
        var result = new DOMResult();
        new TransformerFactoryImpl().newTransformer(new StreamSource(file)).transform(new StreamSource(new StringReader(xml)), result);
        return (Document) result.getNode();
    }

    private static final String MIXED = """
            <metadata xmlns="http://www.lyncode.com/xoai"><element name="dc">
              <element name="title">
                <field name="value">First</field>
                <element name="none">
                  <element name="es"><field name="value">Spanish</field></element>
                  <field name="value">Second</field>
                </element>
                <field name="value">Third</field>
                <field name="value">Second</field>
                <field name="value">Spanish</field>
                <field name="other">Hidden</field>
              </element>
              <element name="subject"><field name="value">Maps</field></element>
              <element name="description">
                <field name="value">Public</field>
                <element name="provenance"><field name="value">Internal</field></element>
              </element>
            </element></metadata>""";

    @ParameterizedTest
    @ValueSource(strings = {"rdf", "etdms", "didl", "mods", "mets", "qdc", "marc", "ore", "uketd_dc"})
    void directValuesFollowTheSameSelectionAsUnqualifiedValues(String format) throws Exception {
        var text = export(format, MIXED).getDocumentElement().getTextContent();
        assertTrue(text.contains("First"));
        assertFalse(text.contains("Hidden"));
        assertFalse(text.contains("Internal"));
        if (!format.equals("ore")) assertTrue(text.contains("Maps"));
        if (format.equals("mets")) {
            assertFalse(text.contains("Spanish"));
        } else {
            assertTrue(text.indexOf("First") < text.indexOf("Spanish"));
            assertTrue(text.indexOf("Spanish") < text.indexOf("Third"));
        }
    }

    @Test
    void rdfKeepsDirectAndNestedPeerReviewValuesInOrder() throws Exception {
        var doc = export("rdf", """
                <metadata xmlns="http://www.lyncode.com/xoai"><element name="dc">
                  <element name="peerreviewed">
                    <field name="value">yes</field>
                    <element name="none"><field name="value">no</field></element>
                  </element>
                </element></metadata>""");
        var fields = doc.getElementsByTagNameNS("*", "peerreviewed");
        assertEquals(2, fields.getLength());
        assertEquals("yes", fields.item(0).getTextContent());
        assertEquals("no", fields.item(1).getTextContent());
    }

    @Test
    void oaiDcDeduplicatesDirectAndPlainValuesWithoutLosingTranslations() throws Exception {
        var doc = export("oai_dc", MIXED);
        var titles = doc.getElementsByTagNameNS("http://purl.org/dc/elements/1.1/", "title");
        assertEquals(5, titles.getLength());
        assertEquals("First", titles.item(0).getTextContent());
        assertFalse(((Element) titles.item(0)).hasAttribute("xml:lang"));
        assertEquals("Spanish", titles.item(1).getTextContent());
        assertEquals("es", ((Element) titles.item(1)).getAttribute("xml:lang"));
        assertEquals("Second", titles.item(2).getTextContent());
        assertEquals("Third", titles.item(3).getTextContent());
        assertEquals("Spanish", titles.item(4).getTextContent());
        assertFalse(((Element) titles.item(4)).hasAttribute("xml:lang"));
        assertFalse(doc.getDocumentElement().getTextContent().contains("Internal"));
    }

    @Test
    void dimWrapsDirectValuesWithoutGuessingLanguageOrQualifier() throws Exception {
        var doc = export("dim", MIXED);
        var fields = doc.getElementsByTagNameNS("http://www.dspace.org/xmlns/dspace/dim", "field");
        var first = (Element) fields.item(0);
        assertEquals("dc", first.getAttribute("mdschema"));
        assertEquals("title", first.getAttribute("element"));
        assertFalse(first.hasAttribute("lang"));
        assertFalse(first.hasAttribute("qualifier"));
        assertEquals("First", first.getTextContent());
        assertEquals("es", ((Element) fields.item(1)).getAttribute("lang"));
        assertEquals("Third", fields.item(3).getTextContent());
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
