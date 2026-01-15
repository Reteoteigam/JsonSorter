package org.reteoteigam;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JsonSorter {

	private static final ObjectMapper mapper = new ObjectMapper()
			.enable(SerializationFeature.INDENT_OUTPUT);

	public static void main(String[] args) {
		if (args.length < 2) {
			System.err.println("Fehler: Zu wenige Argumente.");
			System.out.println("Nutzung: java org.example.JsonSorter <dateipfad> <sortierschlüssel>");
			System.exit(1);
		}

		String inputPath = args[0];
		String sortKey = args[1];
		File inputFile = new File(inputPath);

		if (!inputFile.exists()) {
			System.err.println("Fehler: Datei '" + inputPath + "' nicht gefunden.");
			return;
		}

		try {
			JsonNode rootNode = mapper.readTree(inputFile);
			sortRecursive(rootNode, sortKey);

			String outputFileName = inputPath.replaceFirst("(\\.[^.]+)$", "_sorted$1");
			mapper.writeValue(new File(outputFileName), rootNode);
			System.out.println("Erfolg: Sortiert in " + outputFileName);

		} catch (Exception e) {
			System.err.println("Fehler bei der Verarbeitung: " + e.getMessage());
		}
	}

	// Package-private für den Zugriff im Test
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