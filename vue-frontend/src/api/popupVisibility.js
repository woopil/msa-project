const POPUP_HIDE_PREFIX = 'msa.popup.hideToday.'

function todayKey() {
  return new Date().toISOString().slice(0, 10)
}

function getPopupHideKey(id) {
  return `${POPUP_HIDE_PREFIX}${id}`
}

export function hidePopupToday(id) {
  if (!id) return
  localStorage.setItem(getPopupHideKey(id), todayKey())
}

export function isPopupHiddenToday(id) {
  if (!id) return false
  return localStorage.getItem(getPopupHideKey(id)) === todayKey()
}

export function filterVisiblePopups(popups) {
  return popups.filter(popup => !isPopupHiddenToday(popup.id))
}
