package org.lareferencia.xoai.controller;

import io.restassured.response.Response;
import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.apache.solr.common.SolrInputDocument;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.lareferencia.xoai.app.MainApp;
import org.lareferencia.xoai.support.SharedSolrContainer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest(classes = MainApp.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "xoai.config.path=config/application.properties.model")
class OaiProtocolIntegrationTest {

    private static final String HANDLE = "20.500.12345/public+record";
    private static final String OAI_NAMESPACE = "http://www.openarchives.org/OAI/2.0/";

    @LocalServerPort
    private int port;

    private static SolrClient solrClient;

    @DynamicPropertySource
    static void solrProperties(DynamicPropertyRegistry registry) {
        registry.add("solr.url", SharedSolrContainer::getSolrUrl);
    }

    @BeforeAll
    static void indexFixtures() throws Exception {
        String solrUrl = SharedSolrContainer.getSolrUrl();
        solrClient = new HttpSolrClient.Builder(solrUrl).build();
        solrClient.add(item(1, HANDLE, true));
        solrClient.add(item(2, "20.500.12345/private", false));
        solrClient.commit();
    }

    @AfterAll
    static void closeClient() throws Exception {
        if (solrClient != null) {
            solrClient.close();
        }
    }

    @Test
    void servesEveryOaiVerbAsXml() throws Exception {
        assertVerb("Identify", null, null);
        assertVerb("ListMetadataFormats", null, null);
        assertVerb("ListSets", null, null);
        assertVerb("ListIdentifiers", "metadataPrefix", "oai_dc");
        assertVerb("ListRecords", "metadataPrefix", "oai_dc");

        Response getRecord = request("GetRecord", "metadataPrefix", "oai_dc",
                "identifier", HANDLE);
        assertValidOaiEnvelope(getRecord.asString());
        getRecord.then().body(containsString("<GetRecord>"))
                .body(containsString("<identifier>" + HANDLE + "</identifier>"));
    }

    @Test
    void exportsOnlyFourthLevelLanguagesInBothRecordVerbs() throws Exception {
        String handle = "urn:languages:1";
        var record = item(4, handle, true);
        record.setField("item.collections", "languages");
        record.setField("item.compile", """
                <metadata xmlns="http://www.lyncode.com/xoai"><element name="dc">
                  <element name="title">
                    <element name="none">
                      <element name="es"><field name="value">Atlas</field></element>
                      <element name="ES"><field name="value">Atlas</field></element>
                      <field name="value">Atlas</field><field name="language">pt_BR</field>
                    </element>
                    <element name="pt-BR"><field name="value">Atlas</field></element>
                  </element>
                  <element name="language"><element name="iso"><field name="value">spa</field></element></element>
                  <element name="identifier"><element name="uri"><field name="value">https://example.org/1</field></element></element>
                </element></metadata>
                """);
        try {
            solrClient.add(record);
            solrClient.commit();
            for (Response response : List.of(
                    request("GetRecord", "metadataPrefix", "oai_dc", "identifier", handle),
                    request("ListRecords", "metadataPrefix", "oai_dc", "set", "languages"))) {
                response.then().statusCode(200);
                Document doc = parseXml(response.asString());
                String dc = "http://purl.org/dc/elements/1.1/";
                var titles = doc.getElementsByTagNameNS(dc, "title");
                assertEquals(2, titles.getLength());
                assertEquals("Atlas", titles.item(0).getTextContent());
                assertEquals("es", ((Element) titles.item(0)).getAttribute("xml:lang"));
                assertFalse(((Element) titles.item(1)).hasAttribute("xml:lang"));
                var language = (Element) doc.getElementsByTagNameNS(dc, "language").item(0);
                assertEquals("spa", language.getTextContent());
                assertFalse(language.hasAttribute("xml:lang"));
                var identifier = (Element) doc.getElementsByTagNameNS(dc, "identifier").item(0);
                assertEquals("https://example.org/1", identifier.getTextContent());
                assertFalse(identifier.hasAttribute("xml:lang"));
            }
        } finally {
            solrClient.deleteById(handle);
            solrClient.commit();
        }
    }

    @Test
    void reportsProtocolErrorsAsOaiXml() throws Exception {
        Response response = request("UnknownVerb");

        assertValidOaiEnvelope(response.asString());
        response.then().statusCode(200)
                .body(containsString("<error code=\"badVerb\""));
    }

    @Test
    void excludesPrivateRecordsFromTheDefaultContext() {
        request("ListIdentifiers", "metadataPrefix", "oai_dc")
                .then().statusCode(200)
                .body(containsString(HANDLE))
                .body(org.hamcrest.Matchers.not(containsString("20.500.12345/private")));
    }

    @Test
    void rejectsPrivateRecordLookupAndReportsStoredEarliestDate() {
        request("GetRecord", "metadataPrefix", "oai_dc", "identifier", "20.500.12345/private")
                .then().statusCode(200).body(containsString("<error code=\"idDoesNotExist\""));
        request("Identify").then().statusCode(200)
                .body(containsString("<earliestDatestamp>2026-08-02T10:15:30Z</earliestDatestamp>"));
    }

    @Test
    void exposesTransientDeletionsWithoutMetadata() throws Exception {
        request("Identify").then().statusCode(200).body(containsString("<deletedRecord>transient</deletedRecord>"));
        String handle = "urn:withdrawn:1";
        SolrInputDocument deleted = item(3, handle, true);
        deleted.removeField("item.compile");
        deleted.setField("item.deleted", true);
        deleted.setField("item.collections", "withdrawn");
        deleted.setField("item.lastmodified", "2026-08-03T11:00:00Z");
        try {
            solrClient.add(deleted);
            solrClient.commit();
            for (String verb : List.of("ListIdentifiers", "ListRecords", "GetRecord")) {
                Response response = verb.equals("GetRecord")
                        ? request(verb, "metadataPrefix", "oai_dc", "identifier", handle)
                        : request(verb, "metadataPrefix", "oai_dc", "set", "withdrawn", "from", "2026-08-03");
                response.then().statusCode(200).body(containsString("<header status=\"deleted\">"))
                        .body(containsString("<identifier>" + handle + "</identifier>"))
                        .body(containsString("<datestamp>2026-08-03T11:00:00Z</datestamp>"))
                        .body(containsString("<setSpec>withdrawn</setSpec>"))
                        .body(org.hamcrest.Matchers.not(containsString("<metadata>")));
                assertValidOaiEnvelope(response.asString());
            }
        } finally {
            solrClient.deleteById(handle);
            solrClient.commit();
        }
    }

    @Test
    void distinguishesWholeDaysFromExplicitMidnight() {
        request("ListIdentifiers", "metadataPrefix", "oai_dc", "from", "2026-08-02", "until", "2026-08-02")
                .then().statusCode(200).body(containsString(HANDLE));
        request("ListIdentifiers", "metadataPrefix", "oai_dc", "until", "2026-08-02T00:00:00Z")
                .then().statusCode(200).body(containsString("noRecordsMatch"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-02-31", "2026-08-02T00:00:00Z", "2026-08-02T25:00:00Z",
            "2026-08-02T12:00:00.000Z", "2026-08-02suffix", "2026-08-04"})
    void rejectsInvalidMixedOrReversedRanges(String from) throws Exception {
        Response response = request("ListRecords", "metadataPrefix", "oai_dc", "from", from, "until", "2026-08-03");
        response.then().statusCode(200).body(containsString("<error code=\"badArgument\""));
        assertValidOaiEnvelope(response.asString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"oai_dc/2026-02-31T12:00:00.000Z///100", "oai_dc////100", "////100", "oai_dc////-1"})
    void rejectsInvalidContinuation(String token) {
        request("ListRecords", "resumptionToken", token)
                .then().statusCode(200).body(containsString("badResumptionToken"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2025-02-29", "2026-01-01T24:00:00Z", "2026-01-01T00:00:00.000Z",
            "2026-08-02T10:15:30+01:00", "0000-01-01"})
    void rejectsSingleInvalidBoundOnPost(String until) {
        given().port(port).formParam("verb", "ListIdentifiers").formParam("metadataPrefix", "oai_dc")
                .formParam("until", until).when().post("/request")
                .then().statusCode(200).body(containsString("badArgument"));
    }

    @Test
    void rejectsOutOfRangeSetPagesAndExtraTokenArguments() {
        request("ListSets", "resumptionToken", "////100")
                .then().statusCode(200).body(containsString("badResumptionToken"));
        request("ListIdentifiers", "resumptionToken", "oai_dc////100", "metadataPrefix", "oai_dc")
                .then().statusCode(200).body(containsString("badArgument"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ListIdentifiers", "ListRecords"})
    void preservesTheSelectedSecondAcrossPages(String verb) throws Exception {
        List<SolrInputDocument> documents = new ArrayList<>();
        Set<String> expected = new HashSet<>();
        for (int i = 0; i < 103; i++) {
            String identifier = "urn:page:" + i;
            SolrInputDocument document = item(100 + i, identifier, true);
            document.setField("item.collections", "pageTest");
            if (i == 0) document.setField("item.lastmodified", "2026-08-02T10:15:29.999Z");
            else if (i == 102) document.setField("item.lastmodified", "2026-08-02T10:15:31Z");
            else {
                expected.add(identifier);
                if (i == 101) document.setField("item.lastmodified", "2026-08-02T10:15:30.999Z");
            }
            documents.add(document);
        }
        try {
            solrClient.add(documents);
            solrClient.commit();
            Response first = request(verb, "metadataPrefix", "oai_dc", "set", "pageTest",
                    "from", "2026-08-02T10:15:30Z", "until", "2026-08-02T10:15:30Z");
            first.then().statusCode(200).body(containsString("<" + verb + ">"));
            Document page = assertValidOaiEnvelope(first.asString());
            List<String> identifiers = identifiers(page);
            assertEquals(100, identifiers.size());
            String token = page.getElementsByTagNameNS(OAI_NAMESPACE, "resumptionToken").item(0).getTextContent();
            Response second = request(verb, "resumptionToken", token);
            second.then().statusCode(200).body(containsString("<" + verb + ">"));
            identifiers.addAll(identifiers(assertValidOaiEnvelope(second.asString())));
            assertEquals(101, identifiers.size());
            assertEquals(expected, new HashSet<>(identifiers));
        } finally {
            solrClient.deleteByQuery("item.collections:pageTest");
            solrClient.commit();
        }
    }

    private static List<String> identifiers(Document page) {
        NodeList nodes = page.getElementsByTagNameNS(OAI_NAMESPACE, "identifier");
        List<String> identifiers = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) identifiers.add(nodes.item(i).getTextContent());
        return identifiers;
    }

    private void assertVerb(String verb, String parameter, String value) throws Exception {
        Response response = parameter == null
                ? request(verb)
                : request(verb, parameter, value);

        response.then().statusCode(200).body(containsString("<" + verb + ">"));
        assertValidOaiEnvelope(response.asString());
    }

    private Response request(String verb, String... parameters) {
        io.restassured.specification.RequestSpecification request = given()
                .port(port)
                .queryParam("verb", verb);
        for (int i = 0; i < parameters.length; i += 2) {
            request.queryParam(parameters[i], parameters[i + 1]);
        }
        return request.when().get("/request");
    }

    private static Document parseXml(String body) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        return factory.newDocumentBuilder()
                .parse(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));
    }

    private static Document assertValidOaiEnvelope(String body) throws Exception {
        Document document = parseXml(body);
        assertEquals("OAI-PMH", document.getDocumentElement().getLocalName());
        removeExtensionContainers(document, "metadata", "about", "description", "setDescription");

        SchemaFactory schemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        schemaFactory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        Schema schema = schemaFactory.newSchema(
                OaiProtocolIntegrationTest.class.getResource("/oai/OAI-PMH.xsd"));
        schema.newValidator().validate(new DOMSource(document));
        return document;
    }

    private static void removeExtensionContainers(Document document, String... localNames) {
        for (String localName : localNames) {
            NodeList nodes = document.getElementsByTagNameNS(OAI_NAMESPACE, localName);
            while (nodes.getLength() > 0) {
                Node node = nodes.item(0);
                node.getParentNode().removeChild(node);
            }
        }
    }

    private static SolrInputDocument item(int id, String handle, boolean isPublic) {
        SolrInputDocument document = new SolrInputDocument();
        document.addField("item.id", id);
        document.addField("item.handle", handle);
        document.addField("item.public", isPublic);
        document.addField("item.deleted", false);
        document.addField("item.lastmodified", Instant.parse("2026-08-02T10:15:30Z").toString());
        document.addField("item.communities", "community:test");
        document.addField("item.collections", "collection:test");
        document.addField("item.compile", "<metadata xmlns=\"http://www.lyncode.com/xoai\">"
                + "<element name=\"dc\"><element name=\"title\"><element name=\"none\">"
                + "<field name=\"value\">Test title</field></element></element></element>"
                + "</metadata>");
        return document;
    }
}
