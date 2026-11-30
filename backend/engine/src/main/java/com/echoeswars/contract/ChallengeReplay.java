package com.echoeswars.contract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.fasterxml.jackson.databind.node.NullNode;
import java.util.ArrayList;
import java.util.List;

/** Converts a replay snapshot at the wire boundary, leaving reconstruction unchanged. */
public final class ChallengeReplay {
    private ChallengeReplay() {}

    public static void convert(JsonNode node) {
        if (node.isArray()) {
            node.forEach(ChallengeReplay::convert);
        } else if (node instanceof ObjectNode object) {
            List<String> fields = new ArrayList<>();
            object.fieldNames().forEachRemaining(fields::add);
            for (String field : fields) {
                JsonNode value = object.get(field);
                convert(value);
                switch (field) {
                    case "cardId" -> rename(object, field, "cardCode", value);
                    case "sourceCardId" -> rename(object, field, "sourceCardCode", value);
                    case "newCardId" -> rename(object, field, "newCardCode", value);
                    case "echo" -> rename(object, field, "echoCode", text(CardCodes.echoCode(value.asText())));
                    case "school" -> rename(object, field, "schoolCode", text(CardCodes.schoolCode(value.asText())));
                    case "effect" -> { if (value.isTextual()) object.set(field, text(CardCodes.effectCode(value.asText()))); }
                    case "lastDestroyedSchool" -> { if (value.isTextual()) object.set(field, text(CardCodes.schoolCode(value.asText()))); }
                    default -> { }
                }
            }
        }
    }

    private static JsonNode text(String value) {
        return value == null ? NullNode.getInstance() : TextNode.valueOf(value);
    }

    private static void rename(ObjectNode object, String oldName, String newName, JsonNode value) {
        object.remove(oldName);
        object.set(newName, value);
    }
}
