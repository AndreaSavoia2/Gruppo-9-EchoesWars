import { apiGet } from './client'

/**
 * ✅ CONNECTED to the backend: the user data for the top bar.
 * It combines three calls:
 *   GET /auth/me                 → { id, username, email, role, selectedAvatarId, ... }
 *   GET /private/credits/balance → { balance }
 *   GET /private/decks           → no decks at all = first login (the starter deck is not chosen yet)
 * Returns to the pages:
 *   { name, email, credits, avatarId, avatar, firstLogin }
 * @returns {Promise<object>}
 */
export async function getUser() {
  const [me, balanceValue, decks] = await Promise.all([
    apiGet('/auth/me'),
    // If the credit wallet does not exist yet, we show 0 instead of blocking everything
    apiGet('/private/credits/balance').catch(() => ({ balance: 0 })),
    // If the deck list does not answer, we do not send the user to the welcome (null = "we do not know")
    apiGet('/private/decks').catch(() => null),
  ])
  return {
    name: me.username,
    email: me.email,
    credits: balanceValue?.balance ?? 0,
    avatarId: me.selectedAvatarId ?? null,
    // ⚠️ STILL MISSING IN THE BACKEND: the avatar image (there is only the id) → default icon
    avatar: null,
    // First login = the user has no decks yet: the welcome ends with the choice of the starter deck
    firstLogin: Array.isArray(decks) && decks.length === 0,
  }
}
