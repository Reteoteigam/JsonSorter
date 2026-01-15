package org.reteoteigam;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.core.util.Separators;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JsonSorterWhiteSpaceIssue {

	// Wir konfigurieren den Mapper ohne das globale INDENT_OUTPUT,
	// da wir den Printer manuell beim Schreiben mitgeben.
	private static final ObjectMapper mapper = new ObjectMapper();

	public static void main(String[] args) {
		// ... (Argument-Check und Einlesen bleibt gleich)

		try {
			File inputFile = new File(args[0]);
			JsonNode rootNode = mapper.readTree(inputFile);
			sortRecursive(rootNode, args[1]);

			String outputFileName = args[0].replaceFirst("(\\.[^.]+)$", "_sorted$1");

			// Hier nutzen wir unseren maßgeschneiderten Printer
			mapper.writer(createCustomPrinter())
				  .writeValue(new File(outputFileName), rootNode);

			System.out.println("Erfolg: Datei mit angepassten Whitespaces gespeichert.");
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	/**
	 * Erstellt einen Printer, der:
	 * 1. "key": "value" schreibt (statt "key" : "value")
	 * 2. [] schreibt (statt [ ])
	 */
	private static DefaultPrettyPrinter createCustomPrinter() {
		// 1. Wir definieren die Separatoren separat
		Separators separators = Separators.createDefaultInstance()
										  .withObjectFieldValueSeparator(':'); // Erzeugt "key": "value"

		// 2. Wir nutzen den Standard-Konstruktor und überschreiben die Methoden
		DefaultPrettyPrinter printer = new DefaultPrettyPrinter() {
			@Override
			public DefaultPrettyPrinter createInstance() {
				return new DefaultPrettyPrinter(this);
			}

			@Override
			public void writeEndArray(JsonGenerator g, int nrOfValues) throws IOException {
				if (!_arrayIndenter.isInline()) {
					--_nesting;
				}
				if (nrOfValues > 0) {
					_arrayIndenter.writeIndentation(g, _nesting);
				}
				g.writeRaw(']');
			}

			@Override
			public void writeEndObject(JsonGenerator g, int nrOfFields) throws IOException {
				if (!_objectIndenter.isInline()) {
					--_nesting;
				}
				if (nrOfFields > 0) {
					_objectIndenter.writeIndentation(g, _nesting);
				}
				g.writeRaw('}');
			}
		};

		// 3. Jetzt wenden wir die Separatoren und Indenter über die Setter/Fluent-API an
		printer = printer.withSeparators(separators);

		DefaultPrettyPrinter.Indenter indenter = new DefaultIndenter("  ", "\n");
		printer.indentObjectsWith(indenter);
		printer.indentArraysWith(indenter);

		return printer;
	}

	// ... (sortRecursive, getSortValue und compareNatural bleiben identisch)

	static void sortRecursive(JsonNode node, String sortKey) {
		if (node.isObject()) {
			node.fields().forEachRemaining(entry -> sortRecursive(entry.getValue(), sortKey));
		} else if (node.isArray()) {
			ArrayNode arrayNode = (ArrayNode) node;
			List<JsonNode> elements = new ArrayList<>();
			arrayNode.forEach(elements::add);

			elements.sort((n1, n2) -> compareNatural(getSortValue(n1, sortKey), getSortValue(n2, sortKey)));

			arrayNode.removeAll();
			for (JsonNode element : elements) {
				arrayNode.add(element);
				sortRecursive(element, sortKey);
			}
		}
	}

	private static String getSortValue(JsonNode node, String sortKey) {
		if (node.has(sortKey) && node.get(sortKey).isTextual()) {
			return node.get(sortKey).asText();
		}
		return "";
	}

	private static int compareNatural(String s1, String s2) {
		Pattern pattern = Pattern.compile("(\\d+)|(\\D+)");
		Matcher m1 = pattern.matcher(s1);
		Matcher m2 = pattern.matcher(s2);

		while (m1.find() && m2.find()) {
			String chunk1 = m1.group();
			String chunk2 = m2.group();
			int result;
			if (Character.isDigit(chunk1.charAt(0)) && Character.isDigit(chunk2.charAt(0))) {
				result = Long.valueOf(chunk1).compareTo(Long.valueOf(chunk2));
			} else {
				result = chunk1.compareToIgnoreCase(chunk2);
			}
			if (result != 0) return result;
		}
		return s1.length() - s2.length();
	}
}