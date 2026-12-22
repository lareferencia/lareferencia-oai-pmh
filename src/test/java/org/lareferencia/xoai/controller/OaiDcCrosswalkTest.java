package org.lareferencia.xoai.controller;

import java.io.File;
import java.io.StringReader;
import javax.xml.XMLConstants;
import javax.xml.transform.Transformer;
import javax.xml.transform.dom.DOMResult;
import javax.xml.transform.stream.StreamSource;
import net.sf.saxon.TransformerFactoryImpl;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class OaiDcCrosswalkTest {
    private static final String DC = "http://purl.org/dc/elements/1.1/";
    private final Transformer transformer;

    OaiDcCrosswalkTest() throws Exception {
        var stylesheet = new File("config/crosswalks/oai/metadataFormats/oai_dc.xsl");
        transformer = new TransformerFactoryImpl().newTransformer(new StreamSource(stylesheet));
    }

    private Document exportDc(String fields) throws Exception {
        String xml = """
            <metadata xmlns="http://www.lyncode.com/xoai"><element name="dc">%s</element></metadata>
            """.formatted(fields);
        var result = new DOMResult();
        transformer.transform(new StreamSource(new StringReader(xml)), result);
        return (Document) result.getNode();
    }

    private static void assertValues(Document doc, String term, String... expected) {
        var nodes = doc.getElementsByTagNameNS(DC, term);
        assertEquals(expected.length, nodes.getLength(), term);
        for (int i = 0; i < expected.length; i++) {
            var element = (Element) nodes.item(i);
            assertEquals(expected[i], element.getTextContent(), term);
        }
    }

    private static void assertLanguages(Document doc, String term, String... expected) {
        var nodes = doc.getElementsByTagNameNS(DC, term);
        assertEquals(expected.length, nodes.getLength());
        for (int i = 0; i < expected.length; i++) {
            var element = (Element) nodes.item(i);
            if (expected[i].isEmpty()) assertFalse(element.hasAttributeNS(XMLConstants.XML_NS_URI, "lang"));
            else assertEquals(expected[i], element.getAttributeNS(XMLConstants.XML_NS_URI, "lang"));
        }
    }

    @Test
    void groupsByOutputLanguageAndExactTextInDocumentOrder() throws Exception {
        var doc = exportDc("""
            <element name="title">
              <element name="none">
                <element name="pt_BR"><field name="value">Atlas</field></element>
                <field name="value">Atlas</field>
                <element name="pt-br"><field name="value">Atlas</field></element>
                <element name="es"><field name="value">Atlas</field></element>
              </element>
              <element name="en"><field name="value">Native</field></element>
              <element name="alternative">
                <element name="none"><field name="value">Plain</field></element>
                <element name="*"><field name="value">Star</field></element>
                <element name="bad lang"><field name="value">Invalid</field></element>
              </element>
            </element>
            """);
        assertValues(doc, "title", "Atlas", "Atlas", "Atlas", "Native", "Plain", "Star", "Invalid");
        assertLanguages(doc, "title", "pt-BR", "", "es", "", "", "", "");
    }

    @Test
    void exportsAllFifteenTermsWithFourthLevelLanguages() throws Exception {
        String[] terms = "title creator subject description publisher contributor date type format identifier source language relation coverage rights".split(" ");
        var fields = new StringBuilder();
        for (String term : terms) {
            fields.append("""
                    <element name="%s"><element name="none"><element name="es">
                      <field name="value">%s</field>
                    </element></element></element>
                    """.formatted(term, term));
        }
        var doc = exportDc(fields.toString());
        for (String term : terms) {
            assertValues(doc, term, term);
            assertLanguages(doc, term, "es");
        }
    }

    @Test
    void collapsesLegacyAndNestedTitlesButKeepsTranslationsAndResourceLanguages() throws Exception {
        var doc = exportDc("""
            <element name="title">
              <element name="none">
                <field name="value">Atlas</field><field name="language">es</field>
                <field name="value">Atlas</field><field name="language">pt_BR</field>
              </element>
              <element name="spa"><field name="value">Atlas</field></element>
              <element name="alternative">
                <element name="en"><field name="value">Atlas</field></element>
                <element name="fr"><field name="value">Atlas géographique</field></element>
              </element>
            </element>
            <element name="subject"><element name="es"><field name="value">Atlas</field></element></element>
            <element name="language">
              <element name="iso"><field name="value">spa</field></element>
              <element name="none"><field name="value">spa</field><field name="value">por</field></element>
            </element>
            """);
        assertValues(doc, "title", "Atlas", "Atlas", "Atlas géographique");
        assertLanguages(doc, "title", "", "en", "fr");
        assertValues(doc, "subject", "Atlas");
        assertValues(doc, "language", "spa", "por");
    }

    @Test
    void comparesExactTextAndKeepsFirstOutputOrder() throws Exception {
        var doc = exportDc("""
            <element name="title"><element name="none">
              <field name="value">Atlas</field>
              <field name="value">atlas</field>
              <field name="value"> Atlas </field>
              <field name="value">Atlas</field>
              <field name="value">Juan  Pérez</field>
              <field name="value">Juan Pérez</field>
              <field name="value">Juan Perez</field>
            </element></element>
            """);
        assertValues(doc, "title", "Atlas", "atlas", " Atlas ", "Juan  Pérez", "Juan Pérez", "Juan Perez");
    }

    @Test
    void deduplicatesAfterMappingWithinEachRecord() throws Exception {
        String fields = """
            <element name="creator"><element name="none"><field name="value">Ana</field></element></element>
            <element name="contributor"><element name="author">
              <field name="value">Ana</field>
              <element name="es"><field name="value">Ana</field></element>
            </element></element>
            <element name="identifier">
              <element name="uri"><field name="value">https://example.org/1</field></element>
              <element name="none"><field name="value">https://example.org/1</field></element>
            </element>
            <element name="date">
              <element name="issued"><element name="none"><field name="value">2024</field></element></element>
              <element name="accepted"><element name="none"><field name="value">2024</field></element></element>
            </element>
            """;
        // Reusing the transformer must never suppress a value in the next record.
        for (int record = 0; record < 2; record++) {
            var doc = exportDc(fields);
            assertValues(doc, "creator", "Ana", "Ana");
            assertLanguages(doc, "creator", "", "es");
            assertValues(doc, "identifier", "https://example.org/1");
            assertValues(doc, "date", "2024");
            assertEquals(1, doc.getElementsByTagName("about").getLength());
        }
    }
}
