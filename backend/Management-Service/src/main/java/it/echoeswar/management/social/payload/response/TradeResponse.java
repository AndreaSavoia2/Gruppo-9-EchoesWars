package it.echoeswar.management.social.payload.response;

import io.swagger.v3.oas.annotations.media.Schema;
import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.enumerated.TierCode;
import it.echoeswar.management.social.entity.Trade;
import it.echoeswar.management.social.enumerated.TradeStatus;
import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

/**
 * Safe representation of a card-trade proposal visible only to its two participants.
 */
@Schema(
        name = "TradeResponse",
        description = "One-for-one card-trade proposal and its lifecycle state."
)
@Builder
public record TradeResponse(

        @Schema(description = "Trade-proposal identifier.", example = "42")
        Long id,

        @Schema(description = "Identifier of the user who offered the card.", format = "uuid")
        UUID senderUserId,

        @Schema(description = "Public username of the user who offered the card.", example = "andrea.savoia")
        String senderUsername,

        @Schema(description = "Identifier of the designated trade recipient.", format = "uuid")
        UUID recipientUserId,

        @Schema(description = "Public username of the designated trade recipient.", example = "mario.rossi")
        String recipientUsername,

        @Schema(description = "Card offered by the sender.", example = "1")
        Long offeredCardId,

        @Schema(description = "Card requested from the recipient.", example = "2")
        Long requestedCardId,

        @Schema(description = "Rarity shared by both cards.", example = "RARE")
        TierCode rarity,

        @Schema(description = "Current proposal lifecycle state.", example = "PENDING")
        TradeStatus status,

        @Schema(description = "Time at which the proposal was created in UTC.", format = "date-time")
        Instant createdAt,

        @Schema(description = "Time at which a pending proposal expires in UTC.", format = "date-time")
        Instant expiresAt,

        @Schema(description = "Time at which the card transfer completed in UTC; absent otherwise.", format = "date-time")
        Instant completedAt,

        @Schema(description = "Last proposal update time in UTC.", format = "date-time")
        Instant updatedAt
) {

        public static TradeResponse from(Trade trade) {
                Card requestedCard = trade.getRequestedCard();

                return TradeResponse.builder()
                        .id(trade.getId())
                        .senderUserId(trade.getSenderUser().getId())
                        .senderUsername(trade.getSenderUser().getUsername())
                        .recipientUserId(trade.getRecipientUser().getId())
                        .recipientUsername(trade.getRecipientUser().getUsername())
                        .offeredCardId(trade.getOfferedCard().getId())
                        .requestedCardId(requestedCard == null ? null : requestedCard.getId())
                        .rarity(trade.getOfferedCard().getTier().getCode())
                        .status(trade.getStatus())
                        .createdAt(trade.getCreatedAt())
                        .expiresAt(trade.getExpiresAt())
                        .completedAt(trade.getCompletedAt())
                        .updatedAt(trade.getUpdatedAt())
                        .build();
        }
}
