import { apiDelete, apiGet, apiPost } from './client'
import { cardFromBackend } from './backend'
import { replayFromEngine } from './replay'
import { capitalize } from '../utils/text'
import { translate } from '../i18n/translate'

// Matches: random matchmaking, match result and battle replay.
//
// How a random match works with the backend:
//   1. POST /matchmaking/requests { deckId }        → a "search" starts (status SEARCHING)
//   2. GET  /matchmaking/requests/{id} every 2 s    → when an opponent is found: status MATCHED + matchId
//   3. GET  /matches/{matchId}                      → result + replay of the battle (simulated by the game engine)

// Credits given at the end of a match (same rules as the backend, MatchCreditRewardService)
const CREDITS = { victory: 10, draw: 5, defeat: 2 }

/**
 * Starts the search for a random opponent with the chosen deck.
 * CONNECTED: POST /matchmaking/requests { deckId } → { id, deckId, status, matchId, expiresAt }
 * @param {string|number} deckId
 * @returns {Promise<{ id: number }>} the search (its id is used by getSearch)
 */
export function startRandomMatch(deckId) {
  return apiPost('/matchmaking/requests', { deckId: Number(deckId) })
}

/**
 * The search still running for the logged user (if there is one).
 * CONNECTED: GET /matchmaking/requests/current → same shape as getSearch · 404 = no search
 * @returns {Promise<object>}
 */
export function getCurrentSearch() {
  return apiGet('/matchmaking/requests/current')
}

/**
 * Status of a search.
 * CONNECTED: GET /matchmaking/requests/{id}
 *   → { status: "SEARCHING" | "MATCHED" | "CANCELLED" | "EXPIRED", matchId, expiresAt }
 * @param {string|number} id - id of the search
 * @returns {Promise<object>}
 */
export function getSearch(id) {
  return apiGet(`/matchmaking/requests/${id}`)
}

/**
 * Stops a search.
 * CONNECTED: DELETE /matchmaking/requests/{id}
 * Today the backend CORS does not allow DELETE from the browser: the search goes on
 * until it expires (2 minutes). ChooseRandomDeck handles it (see getCurrentSearch).
 * @param {string|number} id - id of the search
 * @returns {Promise<null>}
 */
export function cancelSearch(id) {
  return apiDelete(`/matchmaking/requests/${id}`)
}

/**
 * Downloads everything about a match: the match, who I am and the challenge
 * (the challenge has the usernames of the two players).
 * @param {string|number} id - id of the match
 * @returns {Promise<{ match: object, me: object, challenge: object|null }>}
 */
async function loadMatch(id) {
  const [match, me] = await Promise.all([apiGet(`/matches/${id}`), apiGet('/auth/me')])
  const challenge = match?.challengeId ? await apiGet(`/challenges/${match.challengeId}`).catch(() => null) : null
  return { match, me, challenge }
}

/**
 * Which player I am in the match: 0 = player one (challenger), 1 = player two.
 * @param {object} match
 * @param {object} me
 * @param {object|null} challenge
 * @returns {0|1}
 */
function mySide(match, me, challenge) {
  const fromReplay = match.replay?.players?.findIndex((p) => String(p.playerId) === String(me.id))
  if (fromReplay === 0 || fromReplay === 1) return fromReplay
  return challenge && String(challenge.challengedUserId) === String(me.id) ? 1 : 0
}

/**
 * Status and result of a match, in the page format.
 * CONNECTED: GET /matches/{id} (+ GET /auth/me, GET /challenges/{challengeId})
 * Page format:
 * {
 *   id, status: "in_progress" | "finished" | "interrupted",
 *   myDeck, opponent: { name, deck },
 *   outcome: "victory" | "defeat" | "draw", myHp, opponentHp, creditsEarned, round, roundMax,
 *   playedOn, myCardsLeft, opponentCardsLeft, endReason   (endReason is shown to the user, in Italian)
 * }
 * @param {string|number} id
 * @returns {Promise<object>}
 */
export async function getMatch(id) {
  const { match, me, challenge } = await loadMatch(id)
  const side = mySide(match, me, challenge)
  const other = 1 - side

  const names = [challenge?.challengerUsername, challenge?.challengedUsername]
  const decks = [match.challengerDeckName, match.challengedDeckName].map((name) => capitalize(name ?? ''))
  const lives = [match.playerOneFinalLife, match.playerTwoFinalLife]
  const finalPlayers = match.replay?.finalState?.players ?? []

  const status = match.status === 'COMPLETED' ? 'finished' : ['FAILED', 'ABORTED'].includes(match.status) ? 'interrupted' : 'in_progress'
  const outcome =
    match.result === 'DRAW' ? 'draw' : String(match.winnerUserId) === String(me.id) ? 'victory' : match.result ? 'defeat' : null
  const endReason = translate(lives[side] === 0 || lives[other] === 0 ? 'api.endHp' : (match.totalRounds ?? 0) >= 100 ? 'api.endRounds' : 'api.endCards')

  return {
    id: match.id,
    status,
    myDeck: decks[side] ?? '',
    opponent: { name: names[other] ? `@${names[other]}` : translate('api.opponent'), deck: decks[other] ?? '' },
    outcome,
    myHp: lives[side] ?? 0,
    opponentHp: lives[other] ?? 0,
    creditsEarned: outcome ? CREDITS[outcome] : 0,
    round: match.totalRounds ?? 0,
    roundMax: 100,
    playedOn: match.endedAt ?? match.startedAt ?? match.createdAt,
    myCardsLeft: finalPlayers[side]?.deck?.length ?? 0,
    opponentCardsLeft: finalPlayers[other]?.deck?.length ?? 0,
    endReason,
  }
}

/**
 * Animated battle of the match, round by round, in the format of the battle page.
 * CONNECTED: GET /matches/{id} → "replay" (game engine format) + "cardDefinitions" (the cards of the match).
 * The engine format is translated by replay.js.
 * @param {string|number} id
 * @returns {Promise<{ roundMax: number, opponent: { name: string }, round: object[] }>}
 */
export async function getReplay(id) {
  const { match, me, challenge } = await loadMatch(id)
  const side = mySide(match, me, challenge)
  const opponent = side === 0 ? challenge?.challengedUsername : challenge?.challengerUsername
  const cardsByCode = Object.fromEntries((match.cardDefinitions ?? []).map((c) => [c.code, cardFromBackend(c)]))
  return replayFromEngine(match, {
    myUserId: me.id,
    cardsByCode,
    opponentName: opponent ? `@${opponent}` : translate('api.opponent'),
    roundMax: 100,
  })
}
