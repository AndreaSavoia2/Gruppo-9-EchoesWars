package it.echoeswar.management.deck.payload.response;

import io.swagger.v3.oas.annotations.media.Schema;
import it.echoeswar.management.catalog.payload.response.CardResponse;
import it.echoeswar.management.deck.enumerated.StarterDeckCode;
import lombok.Builder;

import java.util.List;

/**
 * One official starter-deck template available before the player makes their irreversible choice.
 */
@Builder
@Schema(
        name = "StarterDeckResponse",
        description = "An official starter deck template and its persisted composition."
)
public record StarterDeckResponse(

        @Schema(description = "Stable starter-deck identifier.", example = "VARKHUN")
        StarterDeckCode code,

        @Schema(description = "Starter deck display name.", example = "Varkhun")
        String name,

        @Schema(description = "Applied deck-rule identifier.", example = "1", format = "int64")
        long deckRuleId,

        @Schema(description = "Applied deck-rule code.", example = "1.0")
        String deckRuleCode,

        @Schema(description = "Total number of cards in the starter deck.", example = "30")
        int totalCards,

        @Schema(description = "Total play cost of all starter cards.", example = "98")
        int totalCost,

        @Schema(description = "Factions explicitly associated with this deck.")
        List<DeckFactionResponse> factions,

        @Schema(description = "Distinct catalog cards and their quantities.")
        List<CardResponse> cards
) {
}
