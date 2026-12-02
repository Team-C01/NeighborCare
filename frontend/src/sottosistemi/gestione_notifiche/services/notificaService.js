export async function ottieniNotifiche(signal) {
  const risposta = await fetch('/api/notifiche', {
    method: 'GET',
    headers: {
      Accept: 'application/json',
    },
    credentials: 'same-origin',
    signal,
  });

  if (!risposta.ok) {
    throw new Error('Impossibile caricare le notifiche.');
  }

  return risposta.json();
}
