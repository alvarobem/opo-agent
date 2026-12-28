package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import io.github.alvarobem.opoagent.ingestion.adapter.out.boe.dto.BlockDto;
import io.github.alvarobem.opoagent.ingestion.adapter.out.boe.dto.BlockVersionDto;
import io.github.alvarobem.opoagent.ingestion.adapter.out.boe.dto.NormIndexDto;
import io.github.alvarobem.opoagent.ingestion.adapter.out.boe.dto.NormMetadataDto;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException.Kind;
import io.github.alvarobem.opoagent.ingestion.domain.Block;
import io.github.alvarobem.opoagent.ingestion.domain.NormIndex;
import io.github.alvarobem.opoagent.ingestion.domain.NormMetadata;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Turns BOE XML bodies into domain objects. The body is data, never instructions: DOCTYPE declarations (and with
 * them external entities) are refused. Every problem is reported as {@link Kind#MALFORMED_RESPONSE}.
 * The XML is first read into adapter DTOs (raw strings, nothing validated); the DTO's {@code toDomain()} is the
 * single point where dates are parsed per source format and the domain validates.
 */
final class BoeXmlParser {

    NormMetadata metadata(String xml) {
        return guarded(() -> metadataDto(xml).toDomain());
    }

    NormIndex index(String normId, String xml) {
        return guarded(() -> indexDto(normId, xml).toDomain());
    }

    Block block(String xml) {
        return guarded(() -> blockDto(xml).toDomain());
    }

    private static NormMetadataDto metadataDto(String xml) throws Exception {
        var node = child(data(xml), "metadatos");
        return new NormMetadataDto(
                text(node, "identificador"),
                text(node, "titulo"),
                text(node, "rango"),
                text(node, "fecha_publicacion"),
                optionalText(node, "fecha_vigencia").orElse(null),
                text(node, "fecha_actualizacion"),
                text(node, "estatus_derogacion"),
                text(node, "estatus_anulacion"),
                text(node, "url_html_consolidada"));
    }

    private static NormIndexDto indexDto(String normId, String xml) throws Exception {
        var entries = new ArrayList<NormIndexDto.EntryDto>();
        for (Element block : children(data(xml), "bloque")) {
            entries.add(new NormIndexDto.EntryDto(
                    text(block, "id"),
                    optionalText(block, "titulo").orElse(""),
                    text(block, "fecha_actualizacion")));
        }
        return new NormIndexDto(normId, entries);
    }

    private static BlockDto blockDto(String xml) throws Exception {
        var node = child(data(xml), "bloque");
        var versions = new ArrayList<BlockVersionDto>();
        for (Element version : children(node, "version")) {
            versions.add(new BlockVersionDto(
                    versionText(version),
                    attribute(version, "fecha_publicacion"),
                    optionalAttribute(version, "fecha_vigencia"),
                    attribute(version, "id_norma")));
        }
        return new BlockDto(attribute(node, "id"), attribute(node, "tipo"),
                Optional.ofNullable(optionalAttribute(node, "titulo")).orElse(""), versions);
    }

    /** Paragraph-level text of a version, one line per element, footnotes ({@code blockquote}) left out. */
    private static String versionText(Element version) {
        return children(version, null).stream()
                .filter(element -> !"blockquote".equals(element.getTagName()))
                .map(element -> element.getTextContent().strip().replaceAll("\\s+", " "))
                .filter(line -> !line.isEmpty())
                .collect(Collectors.joining("\n"));
    }

    private static Element data(String xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        return child(document.getDocumentElement(), "data");
    }

    private static Element child(Element parent, String name) {
        return children(parent, name).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing <" + name + "> in <" + parent.getTagName() + ">"));
    }

    /** Child elements named {@code name}, or all child elements when {@code name} is null. */
    private static List<Element> children(Element parent, String name) {
        var result = new ArrayList<Element>();
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element element && (name == null || name.equals(element.getTagName()))) {
                result.add(element);
            }
        }
        return result;
    }

    private static String text(Element parent, String name) {
        return optionalText(parent, name)
                .orElseThrow(() -> new IllegalStateException("Missing <" + name + ">"));
    }

    private static Optional<String> optionalText(Element parent, String name) {
        return children(parent, name).stream()
                .map(element -> element.getTextContent().strip())
                .filter(value -> !value.isEmpty())
                .findFirst();
    }

    private static String attribute(Element element, String name) {
        var value = optionalAttribute(element, name);
        if (value == null) {
            throw new IllegalStateException("Missing attribute " + name + " on <" + element.getTagName() + ">");
        }
        return value;
    }

    private static String optionalAttribute(Element element, String name) {
        return element.hasAttribute(name) && !element.getAttribute(name).isBlank() ? element.getAttribute(name) : null;
    }

    private static <T> T guarded(ThrowingSupplier<T> parse) {
        try {
            return parse.get();
        } catch (BoeAccessException e) {
            throw e;
        } catch (Exception e) {
            throw new BoeAccessException(Kind.MALFORMED_RESPONSE, "Unexpected BOE response: " + e.getMessage(), e);
        }
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T> {
        T get() throws Exception;
    }
}
