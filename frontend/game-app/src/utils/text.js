import { currentLocale, translate } from '../i18n/translate'

/**
 * Initials to show in the avatar circle.
 * "@lyra_eco" → "LE"   ·   "Mario Rossi" → "MR"   ·   "ombra" → "OM"
 *
 * @param {string} [name='']
 * @returns {string}
 */
export function initials(name = '') {
  const words = name.replace('@', '').split(/[\s_.-]+/).filter(Boolean)
  if (words.length >= 2) return (words[0][0] + words[1][0]).toUpperCase()
  return (words[0] ?? '').slice(0, 2).toUpperCase()
}

/**
 * Readable date (in the chosen language): "Oggi, 21:30" · "Ieri, 18:05" · "12 nov, 09:10"
 *
 * @param {string} isoDate
 * @returns {string}
 */
export function readableDate(isoDate) {
  if (!isoDate) return ''
  const data = new Date(isoDate)
  const now = data.toLocaleTimeString(currentLocale(), { hour: '2-digit', minute: '2-digit' })

  const today = new Date()
  const yesterday = new Date()
  yesterday.setDate(today.getDate() - 1)
  const sameDay = (a, b) => a.toDateString() === b.toDateString()

  if (sameDay(data, today)) return translate('time.todayAt', { time: now })
  if (sameDay(data, yesterday)) return translate('time.yesterdayAt', { time: now })
  return `${data.toLocaleDateString(currentLocale(), { day: 'numeric', month: 'short' })}, ${now}`
}

/**
 * How long ago (in the chosen language): "oggi" · "ieri" · "3 giorni fa" · "1 settimana fa" · "2 mesi fa"
 *
 * @param {string} isoDate
 * @returns {string}
 */
export function timeAgo(isoDate) {
  if (!isoDate) return null
  const startOfDay = (d) => new Date(d.getFullYear(), d.getMonth(), d.getDate())
  const days = Math.round((startOfDay(new Date()) - startOfDay(new Date(isoDate))) / 86_400_000)

  if (days <= 0) return translate('time.today')
  if (days === 1) return translate('time.yesterday')
  if (days < 7) return translate('time.daysAgo', { count: days })
  const weeks = Math.floor(days / 7)
  if (weeks < 5) return weeks === 1 ? translate('time.oneWeekAgo') : translate('time.weeksAgo', { count: weeks })
  const months = Math.floor(days / 30)
  return months <= 1 ? translate('time.oneMonthAgo') : translate('time.monthsAgo', { count: months })
}

/**
 * Time left until a date: "20 h" · "45 min" · "47 h 59 min" (withMinutes = true)
 *
 * @param {string} isoDate
 * @param {boolean} [withMinutes=false]
 * @returns {string}
 */
export function timeLeft(isoDate, withMinutes = false) {
  const minutes = Math.max(0, Math.round((new Date(isoDate) - Date.now()) / 60_000))
  const hours = Math.floor(minutes / 60)
  if (hours === 0) return `${minutes} min`
  return withMinutes ? `${hours} h ${minutes % 60} min` : `${hours} h`
}

/**
 * Short date (in the chosen language): "3 novembre"
 *
 * @param {string} isoDate
 * @returns {string}
 */
export function shortDate(isoDate) {
  return new Date(isoDate).toLocaleDateString(currentLocale(), { day: 'numeric', month: 'long' })
}

/**
 * How long ago, for the requests (in the chosen language): "adesso" · "2 min fa" · "1 ora fa" · "5 ore fa" · then like timeAgo ("ieri"...)
 *
 * @param {string} isoDate
 * @returns {string}
 */
export function howLongAgo(isoDate) {
  const minutes = Math.max(0, Math.round((Date.now() - new Date(isoDate)) / 60_000))
  if (minutes < 1) return translate('time.now')
  if (minutes < 60) return translate('time.minutesAgo', { count: minutes })
  const hours = Math.floor(minutes / 60)
  if (hours < 24 && new Date(isoDate).toDateString() === new Date().toDateString()) return hours === 1 ? translate('time.oneHourAgo') : translate('time.hoursAgo', { count: hours })
  return timeAgo(isoDate)
}

/**
 * First letter in upper case: "aethyra" → "Aethyra"
 * @param {string} [text='']
 * @returns {string}
 */
export function capitalize(text = '') {
  return text.charAt(0).toUpperCase() + text.slice(1)
}
