#!/usr/bin/env python3
"""Popola il database locale di NeighborCare con una comunità e utenti fittizi."""

from __future__ import annotations

import argparse
import os
import shutil
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parents[2]
DEFAULT_COMPOSE_FILE = ROOT_DIR / "backend" / "compose.yaml"


@dataclass(frozen=True)
class UtenteFittizio:
    ruolo: str
    nome: str
    cognome: str
    data_nascita: str
    indirizzo: str
    email: str
    codice: str | int
    stato_neighbor: str | None = None
    tipo_documento: str | None = None
    codice_documento: str | None = None


COMUNITA_DEFAULT = ("COM-001", "Quartiere Centro")

UTENTI_DEFAULT: tuple[UtenteFittizio, ...] = (
    UtenteFittizio(
        ruolo="BENEFICIARIO",
        nome="Mario",
        cognome="Rossi",
        data_nascita="1958-04-12",
        indirizzo="Via Roma 10, Salerno",
        email="beneficiario@example.test",
        codice="BEN-001",
    ),
    UtenteFittizio(
        ruolo="NEIGHBOR",
        nome="Luisa",
        cognome="Verdi",
        data_nascita="1988-09-23",
        indirizzo="Via Garibaldi 25, Salerno",
        email="neighbor@example.test",
        codice="NEI-001",
        stato_neighbor="VERIFICATO",
        tipo_documento="Carta d'identita",
        codice_documento="DOC-NEI-001",Q
    ),
    UtenteFittizio(
        ruolo="NEIGHBOR",
        nome="Carlo",
        cognome="Neri",
        data_nascita="1992-01-15",
        indirizzo="Corso Mazzini 4, Salerno",
        email="neighbor.attesa@example.test",
        codice="NEI-002",
        stato_neighbor="IN_ATTESA_DI_VERIFICA",
        tipo_documento="Patente",
        codice_documento="DOC-NEI-002",
    ),
    UtenteFittizio(
        ruolo="COORDINATORE",
        nome="Giulia",
        cognome="Bianchi",
        data_nascita="1980-06-30",
        indirizzo="Piazza Duomo 1, Salerno",
        email="coordinatore@example.test",
        codice=1001,
    ),
)


def sql_literal(value: str) -> str:
    """Restituisce un letterale SQL con escaping delle virgolette singole."""
    if "\x00" in value:
        raise ValueError("I valori SQL non possono contenere byte NUL.")
    return "'" + value.replace("'", "''") + "'"


def genera_sql(password: str, utenti: tuple[UtenteFittizio, ...] = UTENTI_DEFAULT) -> str:
    """Genera lo script SQL idempotente per popolare comunità e utenti fittizi."""
    ident_comunita, nome_comunita = COMUNITA_DEFAULT
    password_sql = sql_literal(password)

    cte_blocks = [
        "com AS (\n"
        "  INSERT INTO comunita (identificativo, nome)\n"
        f"  VALUES ({sql_literal(ident_comunita)}, {sql_literal(nome_comunita)})\n"
        "  ON CONFLICT (identificativo) DO UPDATE SET nome = EXCLUDED.nome\n"
        "  RETURNING id_comunita\n"
        ")"
    ]

    for idx, utente in enumerate(utenti, start=1):
        u_alias = f"u_{idx}"
        r_alias = f"r_{idx}"
        cte_blocks.append(
            f"{u_alias} AS (\n"
            "  INSERT INTO utente_registrato "
            "(nome, cognome, data_nascita, indirizzo, email, password_hash)\n"
            f"  VALUES ({sql_literal(utente.nome)}, {sql_literal(utente.cognome)}, "
            f"{sql_literal(utente.data_nascita)}::date, {sql_literal(utente.indirizzo)}, "
            f"{sql_literal(utente.email)}, crypt({password_sql}, gen_salt('bf', 10)))\n"
            "  ON CONFLICT (email) DO UPDATE SET\n"
            "    nome = EXCLUDED.nome,\n"
            "    cognome = EXCLUDED.cognome,\n"
            "    data_nascita = EXCLUDED.data_nascita,\n"
            "    indirizzo = EXCLUDED.indirizzo,\n"
            "    password_hash = EXCLUDED.password_hash\n"
            "  RETURNING id_utente\n"
            ")"
        )

        if utente.ruolo == "BENEFICIARIO":
            role_stmt = (
                f"{r_alias} AS (\n"
                "  INSERT INTO beneficiario (id_utente, codice_beneficiario, id_comunita)\n"
                f"  SELECT {u_alias}.id_utente, {sql_literal(str(utente.codice))}, com.id_comunita\n"
                f"  FROM {u_alias}, com\n"
                "  ON CONFLICT (id_utente) DO NOTHING\n"
                ")"
            )
        elif utente.ruolo == "NEIGHBOR":
            stato = utente.stato_neighbor or "VERIFICATO"
            tipo_doc = sql_literal(utente.tipo_documento or "Carta d'identita")
            cod_doc = sql_literal(utente.codice_documento or f"DOC-{utente.codice}")
            role_stmt = (
                f"{r_alias} AS (\n"
                "  INSERT INTO neighbor (id_utente, codice_neighbor, stato_neighbor, "
                "tipo_documento, codice_documento, id_comunita)\n"
                f"  SELECT {u_alias}.id_utente, {sql_literal(str(utente.codice))}, "
                f"{sql_literal(stato)}, {tipo_doc}, {cod_doc}, com.id_comunita\n"
                f"  FROM {u_alias}, com\n"
                "  ON CONFLICT (id_utente) DO NOTHING\n"
                ")"
            )
        elif utente.ruolo == "COORDINATORE":
            role_stmt = (
                f"{r_alias} AS (\n"
                "  INSERT INTO coordinatore (id_utente, codice_coordinatore, id_comunita)\n"
                f"  SELECT {u_alias}.id_utente, {int(utente.codice)}, com.id_comunita\n"
                f"  FROM {u_alias}, com\n"
                "  ON CONFLICT (id_utente) DO NOTHING\n"
                ")"
            )
        else:
            raise ValueError(f"Ruolo non supportato: {utente.ruolo}")

        cte_blocks.append(role_stmt)

    emails_sql = ", ".join(sql_literal(u.email) for u in utenti)
    return (
        "BEGIN;\n"
        "CREATE EXTENSION IF NOT EXISTS pgcrypto;\n\n"
        "WITH\n"
        + ",\n".join(cte_blocks)
        + "\nSELECT u.id_utente, u.nome, u.cognome, u.email,\n"
        "       COALESCE(\n"
        "         n.stato_neighbor,\n"
        "         CASE\n"
        "           WHEN b.id_utente IS NOT NULL THEN 'BENEFICIARIO'\n"
        "           WHEN c.id_utente IS NOT NULL THEN 'COORDINATORE'\n"
        "         END\n"
        "       ) AS ruolo_stato\n"
        "FROM utente_registrato u\n"
        "LEFT JOIN neighbor n ON n.id_utente = u.id_utente\n"
        "LEFT JOIN beneficiario b ON b.id_utente = u.id_utente\n"
        "LEFT JOIN coordinatore c ON c.id_utente = u.id_utente\n"
        f"WHERE u.email IN ({emails_sql})\n"
        "ORDER BY u.id_utente;\n\n"
        "COMMIT;\n"
    )


def esegui_sql(sql: str, args: argparse.Namespace) -> str:
    """Esegue lo script SQL tramite Docker Compose o psql locale."""
    env = os.environ.copy()
    if args.local_psql:
        if not shutil.which("psql"):
            raise RuntimeError("Comando 'psql' non trovato nel PATH.")
        env["PGPASSWORD"] = args.db_password
        cmd = [
            "psql",
            "-v",
            "ON_ERROR_STOP=1",
            "-h",
            args.db_host,
            "-p",
            str(args.db_port),
            "-U",
            args.db_user,
            "-d",
            args.db_name,
        ]
    else:
        if not shutil.which("docker"):
            raise RuntimeError("Comando 'docker' non trovato nel PATH.")
        cmd = [
            "docker",
            "compose",
            "-f",
            str(args.compose_file),
            "exec",
            "-T",
            args.service,
            "psql",
            "-v",
            "ON_ERROR_STOP=1",
            "-U",
            args.db_user,
            "-d",
            args.db_name,
        ]

    risultato = subprocess.run(
        cmd,
        input=sql,
        text=True,
        capture_output=True,
        env=env,
        check=False,
    )
    if risultato.returncode != 0:
        dettaglio = risultato.stderr.strip() or risultato.stdout.strip()
        raise RuntimeError(f"Errore durante l'esecuzione SQL (exit {risultato.returncode}): {dettaglio}")
    return risultato.stdout


def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Popola il database locale di NeighborCare con utenti fittizi."
    )
    parser.add_argument(
        "--password",
        default="password",
        help="Password in chiaro da codificare con BCrypt per tutti gli utenti (default: password).",
    )
    parser.add_argument(
        "--compose-file",
        type=Path,
        default=DEFAULT_COMPOSE_FILE,
        help=f"Percorso del file compose.yaml (default: {DEFAULT_COMPOSE_FILE}).",
    )
    parser.add_argument(
        "--service",
        default="database",
        help="Nome del servizio PostgreSQL nel file compose (default: database).",
    )
    parser.add_argument(
        "--local-psql",
        action="store_true",
        help="Usa 'psql' installato localmente invece di 'docker compose exec'.",
    )
    parser.add_argument("--db-host", default=os.environ.get("DB_HOST", "localhost"))
    parser.add_argument("--db-port", type=int, default=int(os.environ.get("DB_PORT", "5432")))
    parser.add_argument("--db-name", default=os.environ.get("DB_NAME", "neighborcare"))
    parser.add_argument("--db-user", default=os.environ.get("DB_USER", "neighborcare"))
    parser.add_argument("--db-password", default=os.environ.get("DB_PASSWORD", "neighborcare_local"))
    parser.add_argument(
        "--dry-run",
        action="store_true",
        help="Stampa lo script SQL generato senza eseguirlo.",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    if not args.password:
        print("Errore: la password non può essere vuota.", file=sys.stderr)
        return 2

    sql = genera_sql(args.password)
    if args.dry_run:
        print(sql)
        return 0

    try:
        output = esegui_sql(sql, args)
    except RuntimeError as errore:
        print(errore, file=sys.stderr)
        return 1

    print(output.strip())
    print("\nCredenziali configurate (password per tutti):", args.password)
    for utente in UTENTI_DEFAULT:
        stato = f" ({utente.stato_neighbor})" if utente.stato_neighbor else ""
        print(f"- {utente.ruolo}{stato}: {utente.email}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
