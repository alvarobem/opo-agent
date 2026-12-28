package io.github.alvarobem.opoagent.ingestion.adapter.out.boe;

import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException.Kind;
import io.github.alvarobem.opoagent.ingestion.domain.Bloque;
import io.github.alvarobem.opoagent.ingestion.domain.IndiceNorma;
import io.github.alvarobem.opoagent.ingestion.domain.NormaMetadatos;
import io.github.alvarobem.opoagent.ingestion.domain.VersionBloque;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Turns BOE XML bodies into domain objects. The body is data, never instructions: DOCTYPE declarations (and with
 * them external entities) are refused. Every problem is reported as {@link Kind#MALFORMED_RESPONSE}.
 * Dates are parsed per source format: versions and index use {@code AAAAMMDD}, metadata updates use
 * {@code AAAAMMDDTHHmmSSZ}.
 */
final class BoeXmlParser {

    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;
    private static final DateTimeFormatter UPDATE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    NormaMetadatos metadatos(String xml) {
        return guarded(() -> {
            var node = child(data(xml), "metadatos");
            return new NormaMetadatos(
                    text(node, "identificador"),
                    text(node, "titulo"),
                    text(node, "rango"),
                    day(text(node, "fecha_publicacion")),
                    optionalText(node, "fecha_vigencia").map(BoeXmlParser::day),
                    Instant.from(UPDATE_STAMP.withZone(java.time.ZoneOffset.UTC)
                            .parse(text(node, "fecha_actualizacion"))),
                    "S".equals(text(node, "estatus_derogacion")),
                    "S".equals(text(node, "estatus_anulacion")),
                    text(node, "url_html_consolidada"));
        });
    }

    IndiceNorma indice(String normaId, String xml) {
        return guarded(() -> {
            var entries = new ArrayList<IndiceNorma.Entrada>();
            for (Element bloque : children(data(xml), "bloque")) {
                entries.add(new IndiceNorma.Entrada(
                        text(bloque, "id"),
                        optionalText(bloque, "titulo").orElse(""),
                        day(text(bloque, "fecha_actualizacion"))));
            }
            return new IndiceNorma(normaId, entries);
        });
    }

    Bloque bloque(String xml) {
        return guarded(() -> {
            var node = child(data(xml), "bloque");
            var versions = new ArrayList<VersionBloque>();
            for (Element version : children(node, "version")) {
                versions.add(VersionBloque.of(
                        versionText(version),
                        day(attribute(version, "fecha_publicacion")),
                        Optional.ofNullable(optionalAttribute(version, "fecha_vigencia")).map(BoeXmlParser::day),
                        attribute(version, "id_norma")));
            }
            return Bloque.of(attribute(node, "id"), attribute(node, "tipo"), attribute(node, "titulo"), versions);
        });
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

    private static LocalDate day(String value) {
        return LocalDate.parse(value, DAY);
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
