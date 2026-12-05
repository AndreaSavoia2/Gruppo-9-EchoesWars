// "Translator" from the game engine replay (backend/engine, public replay format)
// to the format used by the battle page (Replay.jsx).
//
// Engine format (simplified):
// {
//   status: "COMPLETED", result: "PLAYER_ONE_WIN", endReason: "DECK_EXHAUSTION", totalRounds: 34,
//   replay: {
//     players: [{ playerId, initialLife }, ...],
//     initialState: { players: [{ playerId, health, activeCard, deck: [...], discardPile: [...] }, ...] },
//     rounds: [{ round: 1, events: [{ type: "CARDS_PLAYED", phase: "PLAY", ... }, ...] }, ...]
//   }
// }
//
// Events used here (all the others are ignored):
//   CARDS_DRAWN / CARDS_PLAYED  → cards that enter the field      (cards[].playerId, instanceId)
//   COMBAT_RESOLVED             → damage of the clash            (cards[].instanceId, defenseBefore, defenseAfter)
//   EFFECT_TRIGGERED            → effect name for the message    (effect)
//   CARD_DESTROYED              → card goes to the discards      (playerId, instanceId)
//   CARD_REPLACED               → new card from the deck         (playerId, newInstanceId, newCardCode)
//   ROUND_ENDED                 → hit points at the end          (playersLife.playerOne / playerTwo)
//
// Page format: see getReplay() in matches.js.

import { EFFECTS } from '../data/cards'
import { translate, translateValue } from '../i18n/translate'

/**
 * true if the data is a replay produced by the game engine (and not already in the page format).
 * @param {any} data
 * @returns {boolean}
 */
export function isEngineReplay(data) {
  return Boolean(data?.replay?.rounds && data?.replay?.initialState)
}

/**
 * Turns an engine match result into the replay format of the battle page.
 * @param {object} result - engine result (with "replay")
 * @param {object} [options]
 * @param {string|number} [options.myUserId] - id of the logged user: it decides which side is "you"
 * @param {Object<string, object>} [options.cardsByCode] - card data by code (name, rarity, images...)
 * @param {string} [options.opponentName='Avversario'] - name shown above the opponent side
 * @param {number} [options.roundMax=100] - maximum number of rounds
 * @returns {{ roundMax: number, opponent: { name: string }, round: object[] }}
 */
export function replayFromEngine(result, { myUserId, cardsByCode = {}, opponentName = translate('api.opponent'), roundMax = 100 } = {}) {
  const { replay } = result
  const playerIds = replay.players.map((p) => String(p.playerId))
  // If the user is not found (e.g. an old test file) we show the match from the point of view of player one
  const me = Math.max(0, playerIds.indexOf(String(myUserId)))
  const opp = 1 - me
  const sideOf = (playerId) => playerIds.indexOf(String(playerId))

  // Every card instance of the match (full data: attack, defense, effect...), by instanceId
  const instances = new Map()
  const owners = new Map() // instanceId → side index (0 or 1)
  const sides = replay.initialState.players.map((p) => {
    const side = sideOf(p.playerId)
    for (const card of [p.activeCard, ...(p.deck ?? []), ...(p.discardPile ?? [])]) {
      if (!card) continue
      instances.set(card.instanceId, card)
      owners.set(card.instanceId, side)
    }
    return {
      hp: p.health,
      deck: (p.deck ?? []).length,
      discards: (p.discardPile ?? []).length,
      last: null, // instanceId of the last discarded card
      active: p.activeCard ? { id: p.activeCard.instanceId, def: p.activeCard.currentDefense ?? p.activeCard.defense } : null,
    }
  })
  // initialState.players follows the engine order: put each side in its place
  const bySide = []
  replay.initialState.players.forEach((p, i) => (bySide[sideOf(p.playerId)] = sides[i]))

  /**
   * Card data for <CardImage>, with the current DEF.
   * @param {string} instanceId
   * @param {number} [def]
   * @returns {object}
   */
  const cardOf = (instanceId, def) => {
    const instance = instances.get(instanceId) ?? {}
    const code = instance.cardCode
    const info = cardsByCode[code] ?? {}
    return {
      ...info, // name, rarity, images, effect... from the card data of the backend
      id: instanceId,
      code,
      name: info.name ?? code ?? '?',
      atk: instance.attack ?? info.atk,
      def: def ?? instance.currentDefense ?? instance.defense ?? info.def,
      cost: instance.cost ?? info.cost,
      echo: info.echo ?? instance.echoCode,
      school: info.school ?? instance.schoolCode,
      rarity: info.rarity ?? 'Comune',
      effect: info.effect ?? instance.effect ?? null,
    }
  }

  /**
   * One side of the field in the page format.
   * @param {object} side
   * @param {boolean} [withCard=true] - false to show the field empty (card just destroyed)
   * @returns {object}
   */
  const snapshot = (side, withCard = true) => ({
    hp: side.hp,
    deckCount: side.deck,
    discardCount: side.discards,
    lastDiscarded: side.last ? cardOf(side.last) : null,
    card: withCard && side.active ? cardOf(side.active.id, side.active.def) : null,
  })

  const rounds = []
  for (const { round: count, events } of replay.rounds) {
    let beginning = null
    let after = null
    const damage = [0, 0]
    const destroyed = [false, false]
    const hpBefore = [bySide[0].hp, bySide[1].hp]
    const effects = []

    const takeBeginning = () => {
      if (!beginning) beginning = { you: snapshot(bySide[me]), opponent: snapshot(bySide[opp]) }
    }
    const takeAfter = () => {
      if (!after) after = { you: snapshot(bySide[me], !destroyed[me]), opponent: snapshot(bySide[opp], !destroyed[opp]) }
    }

    for (const event of events) {
      switch (event.type) {
        case 'CARDS_DRAWN':
        case 'CARDS_PLAYED':
          for (const card of event.cards ?? []) {
            const side = bySide[sideOf(card.playerId)]
            if (!side || side.active?.id === card.instanceId) continue
            owners.set(card.instanceId, sideOf(card.playerId))
            if (!instances.has(card.instanceId)) instances.set(card.instanceId, { instanceId: card.instanceId, cardCode: card.cardCode })
            const instance = instances.get(card.instanceId)
            side.active = { id: card.instanceId, def: instance.currentDefense ?? instance.defense }
            side.deck = Math.max(0, side.deck - 1)
          }
          break
        case 'COMBAT_RESOLVED':
          takeBeginning()
          for (const card of event.cards ?? []) {
            const index = owners.get(card.instanceId)
            if (index === undefined) continue
            damage[index] = Math.max(0, card.defenseBefore - card.defenseAfter)
            if (bySide[index].active?.id === card.instanceId) bySide[index].active.def = card.defenseAfter
          }
          break
        case 'EFFECT_TRIGGERED':
          if (event.effect) effects.push(EFFECTS[event.effect] ? translateValue(EFFECTS[event.effect][0]) : event.effect)
          break
        case 'CARD_DESTROYED': {
          const index = sideOf(event.playerId)
          if (index < 0) break
          destroyed[index] = true
          bySide[index].discards += 1
          bySide[index].last = event.instanceId
          break
        }
        case 'CARD_REPLACED': {
          takeAfter() // the "after" moment shows the empty field, before the new card arrives
          const index = sideOf(event.playerId)
          if (index < 0) break
          owners.set(event.newInstanceId, index)
          if (!instances.has(event.newInstanceId)) instances.set(event.newInstanceId, { instanceId: event.newInstanceId, cardCode: event.newCardCode })
          const instance = instances.get(event.newInstanceId)
          bySide[index].active = { id: event.newInstanceId, def: instance.currentDefense ?? instance.defense }
          bySide[index].deck = Math.max(0, bySide[index].deck - 1)
          break
        }
        case 'ROUND_ENDED': {
          const life = event.playersLife ?? {}
          // playerOne / playerTwo follow the order of replay.players
          if (life.playerOne !== undefined) bySide[sideOf(playerIds[0])].hp = life.playerOne
          if (life.playerTwo !== undefined) bySide[sideOf(playerIds[1])].hp = life.playerTwo
          break
        }
        default:
          break
      }
    }
    takeBeginning()
    takeAfter()
    // The hit points of "after" are the ones at the END of the round
    after.you.hp = bySide[me].hp
    after.opponent.hp = bySide[opp].hp

    rounds.push({
      count,
      ...beginning,
      yourDamage: damage[me],
      opponentDamage: damage[opp],
      outcome: outcomeText({
        youDestroyed: destroyed[me],
        oppDestroyed: destroyed[opp],
        youLost: Math.max(0, hpBefore[me] - bySide[me].hp),
        oppLost: Math.max(0, hpBefore[opp] - bySide[opp].hp),
        effects,
        opponentName,
      }),
      after,
    })
  }

  return { roundMax, opponent: { name: opponentName }, round: rounds }
}

/**
 * End of round message (in Italian, it is shown to the user). null = nothing to say.
 * @param {object} round
 * @param {boolean} round.youDestroyed
 * @param {boolean} round.oppDestroyed
 * @param {number} round.youLost - HP lost by you in this round
 * @param {number} round.oppLost - HP lost by the opponent in this round
 * @param {string[]} round.effects - names of the effects triggered
 * @param {string} round.opponentName
 * @returns {{ title: string, detail: string }|null}
 */
function outcomeText({ youDestroyed, oppDestroyed, youLost, oppLost, effects, opponentName }) {
  const lost = []
  if (youLost > 0) lost.push(translate('api.youLose', { hp: youLost }))
  if (oppLost > 0) lost.push(translate('api.opponentLoses', { name: opponentName, hp: oppLost }))
  const effectText = effects.length ? translate('api.effect', { names: [...new Set(effects)].join(', ') }) : ''
  const detail = [lost.join(' · '), effectText].filter(Boolean).join(' · ')

  let title = null
  if (youDestroyed && oppDestroyed) title = translate('api.bothDestroyed')
  else if (youDestroyed) title = translate('api.yourCardDestroyed')
  else if (oppDestroyed) title = translate('api.opponentCardDestroyed')
  else if (detail) title = translate('api.clash')

  return title ? { title, detail: detail || translate('api.noHpLost') } : null
}
