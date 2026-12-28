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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DescriptionCrosswalkTest {
    // Both layouts can occur in a single record after local transformations.
    private static final String XOAI = """
            <metadata xmlns="http://www.lyncode.com/xoai">
              <element name="dc"><element name="description">
                <element name="none"><field name="value">Description</field></element>
                <element name="provenance"><field name="value">Legacy note</field></element>
                <element name="provenance"><element name="none"><field name="value">Nested note</field></element></element>
                <element name="abstract"><element name="es"><field name="value">Resumen</field></element></element>
              </element></element>
              <element name="repository"><field name="baseURL">https://example.org/oai</field></element>
            </metadata>
            """;

    private Document export(String format) throws Exception {
        var stylesheet = new File("config/crosswalks/oai/metadataFormats", format + ".xsl");
        var transformer = new TransformerFactoryImpl().newTransformer(new StreamSource(stylesheet));
        var result = new DOMResult();
        transformer.transform(new StreamSource(new StringReader(XOAI)), result);
        return (Document) result.getNode();
    }

    @ParameterizedTest
    @ValueSource(strings = {"oai_dc", "rdf", "etdms", "didl"})
    void keepsDescriptionsAndAbstractsWithoutAdministrativeNotes(String format) throws Exception {
        var descriptions = export(format).getElementsByTagNameNS("*", "description");
        assertEquals(2, descriptions.getLength());
        assertEquals("Description", descriptions.item(0).getTextContent());
        assertEquals("Resumen", descriptions.item(1).getTextContent());
    }

    @Test
    void keepsOaiHarvestProvenance() throws Exception {
        var origin = export("oai_dc").getElementsByTagName("originDescription");
        assertEquals(1, origin.getLength());
        assertTrue(origin.item(0).getTextContent().contains("https://example.org/oai"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"xoai", "dim"})
    void preservesBothNotesInFullMetadataFormats(String format) throws Exception {
        String text = export(format).getDocumentElement().getTextContent();
        assertTrue(text.contains("Legacy note"));
        assertTrue(text.contains("Nested note"));
    }
}
