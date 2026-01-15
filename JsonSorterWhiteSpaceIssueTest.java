package org.reteoteigam;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.InputStream;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class JsonSorterWhiteSpaceIssueTest {

	private final ObjectMapper mapper = new ObjectMapper();

	@Test
	void testFullCycleWithResources() throws Exception {
		ClassLoader classLoader = getClass().getClassLoader();

		try (InputStream input = classLoader.getResourceAsStream("org/reteoteigam/input.json");
				InputStream expected = classLoader.getResourceAsStream("org/reteoteigam/expected.json")) {

			assertNotNull(input, "Ressource input.json fehlt!");
			assertNotNull(expected, "Ressource expected.json fehlt!");

			JsonNode inputNode = mapper.readTree(input);
			JsonNode expectedNode = mapper.readTree(expected);

			// Führt die Sortierung auf dem Input-Baum aus
			JsonSorterWhiteSpaceIssue.sortRecursive(inputNode, "displayName");

			// Vergleicht das Ergebnis mit der Erwartung
			assertEquals(expectedNode, inputNode, "Das sortierte JSON weicht von der Erwartung ab.");
		}
	}

	@Test
	void testCorruptJsonHandling() {
		ClassLoader classLoader = getClass().getClassLoader();
		InputStream corrupt = classLoader.getResourceAsStream("org/reteoteigam/corrupt.json");

		assertNotNull(corrupt, "Ressource corrupt.json fehlt!");

		// Prüft, ob bei ungültigem JSON-Format die korrekte Exception fliegt
		assertThrows(JsonParseException.class, () -> {
			mapper.readTree(corrupt);
		});
	}

	@Test
	void testNaturalSortLogicDirectly() {
		// Ein schneller Test für die Natural-Sort Logik ohne Datei-IO
		String json = "[{\"n\":\"Item 10\"}, {\"n\":\"Item 2\"}]";
		try {
			JsonNode node = mapper.readTree(json);
			JsonSorterWhiteSpaceIssue.sortRecursive(node, "n");

			assertEquals("Item 2", node.get(0).get("n").asText());
			assertEquals("Item 10", node.get(1).get("n").asText());
		} catch (Exception e) {
			fail("Test fehlgeschlagen: " + e.getMessage());
		}
	}

	@Test
	void testEmptyJsonDoesNotFail() throws Exception {
		String json = "{}";
		JsonNode node = mapper.readTree(json);
		assertDoesNotThrow(() -> JsonSorterWhiteSpaceIssue.sortRecursive(node, "displayName"));
	}
}