// The 5 menu entries: we write them ONCE only
// and they are used both by the side bar (desktop) and by the bottom menu (mobile).
// "path" = the address of the page (e.g. /collection)
// "labelKey" = key of the text in src/i18n (the page shows t(labelKey))
// "notification" = which counter of useUser().notifications shows the purple dot
export const menuItems = [
  { id: 'play', labelKey: 'menu.play', icon: '/icons/play.png', path: '/' },
  { id: 'collection', labelKey: 'menu.collection', icon: '/icons/collection.svg', path: '/collection' },
  { id: 'shop', labelKey: 'menu.shop', icon: '/icons/shop.svg', path: '/shop' },
  { id: 'trades', labelKey: 'menu.trades', icon: '/icons/trade.svg', path: '/trades', notification: 'trades' },
  { id: 'friends', labelKey: 'menu.friends', icon: '/icons/friends.svg', path: '/friends', notification: 'requests' },
]

// On mobile "Gioca" (play) is in the middle: here we only write the order.
export const mobileOrder = ['shop', 'collection', 'play', 'trades', 'friends']
