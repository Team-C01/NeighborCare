const VALIDATORI = {
  nome: /^[a-zA-ZÀ-ÖØ-öø-ÿ' -]{2,50}$/,
  cognome: /^[a-zA-ZÀ-ÖØ-öø-ÿ' -]{2,50}$/,
  indirizzo: /^[a-zA-Z0-9\/' ,\-]{4,100}$/,
  emailCaratteri: /^[a-zA-Z0-9._+@-]{6,100}$/,
  emailFormato: /^[A-Za-z0-9]+(?:[._+-][A-Za-z0-9]+)*@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)*\.[A-Za-z]{2,}$/,
  password: /^[a-zA-Z0-9 !"#$%&'()*+,\-./:;<=>?@\[\]\\\]^_`{|}~]{8,60}$/,
};

export function dataMassimaNascita() {
  const oggi = new Date();
  const anno = oggi.getFullYear() - 18;
  const mese = oggi.getMonth();
  const giorno = Math.min(
    oggi.getDate(),
    new Date(anno, mese + 1, 0).getDate(),
  );
  return `${anno}-${String(mese + 1).padStart(2, '0')}-${String(giorno).padStart(2, '0')}`;
}

export function validaCampo(nomeCampo, valore) {
  const etichette = {
    nome: 'Il nome',
    cognome: 'Il cognome',
    dataNascita: 'La data di nascita',
    indirizzo: "L'indirizzo",
    email: "L'email",
    password: 'La password',
  };
  if (!valore) {
    return `${etichette[nomeCampo]} è obbligatorio.`;
  }

  const limiti = {
    nome: [2, 50],
    cognome: [2, 50],
    indirizzo: [4, 100],
    email: [6, 100],
    password: [8, 60],
  };
  if (nomeCampo === 'dataNascita') {
    const [anno, mese, giorno] = valore.split('-').map(Number);
    const data = new Date(anno, mese - 1, giorno);
    if (
      Number.isNaN(data.getTime())
      || data.getFullYear() !== anno
      || data.getMonth() !== mese - 1
      || data.getDate() !== giorno
    ) {
      return 'Inserire una data di nascita valida.';
    }
    if (valore < '1900-01-01') {
      return 'La data di nascita deve essere uguale o successiva al 01/01/1900.';
    }
    if (valore > dataMassimaNascita()) {
      return 'La data di nascita deve rispettare il requisito minimo di 18 anni.';
    }
    return '';
  }

  const [minimo, massimo] = limiti[nomeCampo];
  if (valore.length < minimo || valore.length > massimo) {
    return `${etichette[nomeCampo]} deve contenere da ${minimo} a ${massimo} caratteri.`;
  }
  const pattern = nomeCampo === 'email'
    ? VALIDATORI.emailCaratteri
    : VALIDATORI[nomeCampo];
  if (!pattern.test(valore)) {
    return `${etichette[nomeCampo]} contiene caratteri non consentiti.`;
  }
  if (nomeCampo === 'email' && !VALIDATORI.emailFormato.test(valore)) {
    return 'Inserire un indirizzo email valido.';
  }
  return '';
}
