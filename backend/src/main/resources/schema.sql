CREATE TABLE IF NOT EXISTS utente_registrato (
    id_utente SERIAL PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    cognome VARCHAR(100) NOT NULL,
    data_nascita DATE,
    indirizzo VARCHAR(255),
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS comunita (
    id_comunita SERIAL PRIMARY KEY,
    identificativo VARCHAR(100) NOT NULL UNIQUE,
    nome VARCHAR(150) NOT NULL
);

CREATE TABLE IF NOT EXISTS neighbor (
    id_utente INTEGER PRIMARY KEY REFERENCES utente_registrato(id_utente) ON DELETE CASCADE,
    codice_neighbor VARCHAR(100) NOT NULL UNIQUE,
    stato_neighbor VARCHAR(30) NOT NULL
        CHECK (stato_neighbor IN ('IN_ATTESA_DI_VERIFICA', 'VERIFICATO', 'RIFIUTATO', 'DISATTIVATO')),
    tipo_documento VARCHAR(100),
    codice_documento VARCHAR(100),
    immagine_documento BYTEA,
    motivo_disattivazione VARCHAR(500),
    id_comunita INTEGER NOT NULL REFERENCES comunita(id_comunita)
);

CREATE TABLE IF NOT EXISTS beneficiario (
    id_utente INTEGER PRIMARY KEY REFERENCES utente_registrato(id_utente) ON DELETE CASCADE,
    codice_beneficiario VARCHAR(100) NOT NULL UNIQUE,
    id_comunita INTEGER NOT NULL REFERENCES comunita(id_comunita)
);

CREATE TABLE IF NOT EXISTS coordinatore (
    id_utente INTEGER PRIMARY KEY REFERENCES utente_registrato(id_utente) ON DELETE CASCADE,
    codice_coordinatore INTEGER NOT NULL UNIQUE,
    id_comunita INTEGER NOT NULL UNIQUE REFERENCES comunita(id_comunita)
);

CREATE TABLE IF NOT EXISTS richiesta (
    id_richiesta SERIAL PRIMARY KEY,
    codice_richiesta VARCHAR(100) NOT NULL UNIQUE,
    tipologia_commissione VARCHAR(150) NOT NULL,
    descrizione VARCHAR(2000),
    inizio_fascia_ritiro TIMESTAMP,
    fine_fascia_ritiro TIMESTAMP,
    inizio_fascia_consegna TIMESTAMP,
    fine_fascia_consegna TIMESTAMP,
    luogo_ritiro VARCHAR(255),
    luogo_consegna VARCHAR(255),
    data_ritiro TIMESTAMP,
    data_consegna TIMESTAMP,
    data_completamento TIMESTAMP,
    data_creazione TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    stato VARCHAR(30) NOT NULL
        CHECK (stato IN ('IN_ATTESA', 'ACCETTATA', 'RITIRATA', 'ANNULLATA', 'CONSEGNATA', 'COMPLETATA')),
    id_comunita INTEGER NOT NULL REFERENCES comunita(id_comunita),
    id_beneficiario INTEGER NOT NULL REFERENCES beneficiario(id_utente),
    id_neighbor INTEGER REFERENCES neighbor(id_utente),
    CONSTRAINT fascia_consegna_valida CHECK (
        inizio_fascia_consegna IS NULL
        OR fine_fascia_consegna IS NULL
        OR fine_fascia_consegna >= inizio_fascia_consegna
    )
);

ALTER TABLE richiesta
    ADD COLUMN IF NOT EXISTS inizio_fascia_ritiro TIMESTAMP;
ALTER TABLE richiesta
    ADD COLUMN IF NOT EXISTS fine_fascia_ritiro TIMESTAMP;

CREATE TABLE IF NOT EXISTS chat (
    id_chat SERIAL PRIMARY KEY,
    id_richiesta INTEGER NOT NULL UNIQUE REFERENCES richiesta(id_richiesta) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS messaggio (
    id_messaggio SERIAL PRIMARY KEY,
    testo VARCHAR(4000) NOT NULL,
    data_ora TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_chat INTEGER NOT NULL REFERENCES chat(id_chat) ON DELETE CASCADE,
    id_mittente INTEGER NOT NULL REFERENCES utente_registrato(id_utente)
);

CREATE TABLE IF NOT EXISTS notifica (
    id_notifica SERIAL PRIMARY KEY,
    codice_notifica VARCHAR(100) NOT NULL UNIQUE,
    titolo VARCHAR(200) NOT NULL,
    testo VARCHAR(2000) NOT NULL,
    tipo_notifica VARCHAR(40) NOT NULL CHECK (tipo_notifica IN (
        'RICHIESTA_ACCETTATA',
        'RICHIESTA_ANNULLATA',
        'RICHIESTA_RITIRATA',
        'RICHIESTA_CONSEGNATA',
        'RICHIESTA_COMPLETATA',
        'MESSAGGIO_RICEVUTO',
        'ESONERO_CONFERMATO',
        'VERIFICA_CONFERMATA',
        'DISATTIVAZIONE_CONFERMATA',
        'NEIGHBOR_RIFIUTATO'
    )),
    data_ora TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_destinatario INTEGER NOT NULL REFERENCES utente_registrato(id_utente)
);

CREATE INDEX IF NOT EXISTS idx_neighbor_comunita ON neighbor(id_comunita);
CREATE INDEX IF NOT EXISTS idx_beneficiario_comunita ON beneficiario(id_comunita);
CREATE INDEX IF NOT EXISTS idx_richiesta_comunita ON richiesta(id_comunita);
CREATE INDEX IF NOT EXISTS idx_richiesta_beneficiario ON richiesta(id_beneficiario);
CREATE INDEX IF NOT EXISTS idx_richiesta_neighbor ON richiesta(id_neighbor);
CREATE INDEX IF NOT EXISTS idx_richiesta_stato ON richiesta(stato);
CREATE INDEX IF NOT EXISTS idx_messaggio_chat_data ON messaggio(id_chat, data_ora);
CREATE INDEX IF NOT EXISTS idx_notifica_destinatario ON notifica(id_destinatario);
