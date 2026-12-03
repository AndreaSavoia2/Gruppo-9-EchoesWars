# EchoesWars Engine 1.1.0

Deterministic Java 25 command-line simulation engine.

## Build and run

From `backend/engine`, with JDK 25 and Maven:

```bash
mvn clean verify
java -jar target/engine-1.1.0.jar data/input/match.json data/output/match-result.json
```

The paths are optional; the paths above are the defaults. Exit code 0 indicates success; 1 indicates an error. Use distinct output paths for concurrent challenges.

## Integration contract

See `schemas/` and `data/input/match.json` (48 official card definitions and two valid 30-card decks). The CLI validates the deck size, maximum three copies, two echoes and cost limit 98. Player order is preserved. `rules.initialLife` and `rules.maxRounds` configure the simulation; healing retains its original 20 HP cap. Rule metadata is informational. The seed is a signed 64-bit integer; JavaScript clients must preserve integer precision when transporting values outside the safe integer range.

The result uses `COMPLETED` and `PLAYER_ONE_WIN`, `PLAYER_TWO_WIN` or `DRAW`. A draw has an explicit null `winnerUserId`. Final life fields are clamped to zero; replay state retains raw engine values. A round-limit draw is completed normally.

The public replay contains players, rounds, initialState and finalState. Card codes and enum values use the official English vocabulary. Internal replay reconstruction and the compact codec retain their original format; the public replay is a separate wire representation. The nested replay schema is intentionally open until the frontend defines every event field.

`GameFactory.createChallenge` validates production decks; `create` is the lower-level simulation entry point used by small test fixtures. The parser also accepts legacy Italian enum names, but public examples and schemas use official English codes.
