package org.lareferencia.xoai.controller;

import java.io.File;
import java.io.StringReader;
import javax.xml.transform.dom.DOMResult;
import javax.xml.transform.stream.StreamSource;
import net.sf.saxon.TransformerFactoryImpl;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import static org.junit.jupiter.api.Assertions.assertEquals;

class OaiDcCrosswalkTest {
    @Test
    void keepsFirstOccurrencePerTermLanguageAndExactLiteralWithinEachRecord() throws Exception {
        var stylesheet = new File("config/crosswalks/oai/metadataFormats/oai_dc.xsl");
        var transformer = new TransformerFactoryImpl().newTransformer(new StreamSource(stylesheet));
        String xml = """
            <metadata xmlns="http://www.lyncode.com/xoai"><element name="dc">
              <element name="title">
                <element name="pt_BR"><field name="value">Atlas</field></element>
                <element name="spa"><field name="value">Atlas</field><field name="value">atlas</field></element>
                <element name="alternative"><element name="pt-br"><field name="value">Atlas</field></element></element>
              </element>
              <element name="subject"><element name="spa"><field name="value">Atlas</field></element></element>
              <element name="date">
                <element name="issued"><element name="none"><field name="value">2024</field></element></element>
                <element name="accepted"><element name="none"><field name="value">2024</field></element></element>
              </element>
            </element></metadata>
            """;
        for (int record = 0; record < 2; record++) {
            var result = new DOMResult();
            transformer.transform(new StreamSource(new StringReader(xml)), result);
            var doc = (Document) result.getNode();
            String dc = "http://purl.org/dc/elements/1.1/";
            var titles = doc.getElementsByTagNameNS(dc, "title");
            assertEquals(3, titles.getLength());
            assertEquals("pt-BR", ((Element) titles.item(0)).getAttribute("xml:lang"));
            assertEquals("spa", ((Element) titles.item(1)).getAttribute("xml:lang"));
            assertEquals("atlas", titles.item(2).getTextContent());
            assertEquals(1, doc.getElementsByTagNameNS(dc, "subject").getLength());
            var dates = doc.getElementsByTagNameNS(dc, "date");
            assertEquals(1, dates.getLength());
            assertEquals(0, dates.item(0).getAttributes().getLength());
            assertEquals(1, doc.getElementsByTagName("about").getLength());
        }
    }
}
