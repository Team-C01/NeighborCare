/**
 * Restituisce fino a due iniziali maiuscole ricavate da nome e cognome.
 */
export function inizialiPersona(nome, cognome, fallback = 'N') {
  const prima = nome?.trim()?.[0] ?? '';
  const seconda = cognome?.trim()?.[0] ?? '';
  return `${prima}${seconda}`.toUpperCase() || fallback;
}
