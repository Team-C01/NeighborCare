# Test Frame — UC_B_01

Fonti: [UC_B_01 – CreaRichiestaForm](../rad/uc/UC_B_01.md) e [Category Partition](CP_UC_B_01.md).

## Test Frame Approvati

Precondizione comune: il Beneficiario ha effettuato il login all'applicazione, si trova nella schermata principale e seleziona il pulsante per la creazione di una nuova richiesta.  
Azione comune: compilare i campi del modulo e azionare il comando di conferma richiesta.  
Valori validi di base (usati per tutti i campi non sotto test): `Tipologia = Ritiro spesa`, `Descrizione = Ritiro di una spesa già preparata`, `Luogo di ritiro = Via Roma 20, Salerno`, `Luogo di consegna = Via Verdi 15, Salerno`, `Data Ritiro = 23/05/2027`, `Data Consegna = 23/05/2027`, `Fascia oraria ritiro = 10:00 - 11:00`, `Fascia oraria consegna = 11:00 - 12:00`.

| ID frame | Scelta CP | Input | Risultato atteso | Fonte UC |
| --- | --- | --- | --- | --- |
| TF_B_01_01 | `ST1, LD3, FD2, FLR2, VLR2, FLC2, VLC2, FDR2, VDR2, FDC2, VDC2, FR2, FC2` | `Tipologia: NULL` | Errore: Tipologia commissione obbligatoria non selezionata o non valida. Il sistema blocca il salvataggio, non registra la richiesta e mostra un messaggio di errore. | Passo 6, Flusso alt. 6.a1 |
| TF_B_01_02 | `ST2, LD1, FD0, FLR2, VLR2, FLC2, VLC2, FDR2, VDR2, FDC2, VDC2, FR2, FC2` | `Descrizione: "Spesa"` (< 10 caratteri) | Errore: Descrizione inferiore al limite minimo di 10 caratteri. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6 |
| TF_B_01_03 | `ST2, LD2, FD0, FLR2, VLR2, FLC2, VLC2, FDR2, VDR2, FDC2, VDC2, FR2, FC2` | `Descrizione: stringa di 1030 caratteri` (> 1025) | Errore: Descrizione superiore al limite massimo di 1025 caratteri. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6 |
| TF_B_01_04 | `ST2, LD3, FD1, FLR2, VLR2, FLC2, VLC2, FDR2, VDR2, FDC2, VDC2, FR2, FC2` | `Descrizione: "              "` (solo spazi) | Errore: Descrizione composta da soli spazi bianchi. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6 |
| TF_B_01_05 | `ST2, LD3, FD2, FLR1, VLR0, FLC2, VLC2, FDR2, VDR2, FDC2, VDC2, FR2, FC2` | `Luogo di ritiro: NULL` | Errore: Luogo di ritiro obbligatorio mancante o vuoto. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6, Flusso alt. 6.a1 |
| TF_B_01_06 | `ST2, LD3, FD2, FLR2, VLR1, FLC2, VLC2, FDR2, VDR2, FDC2, VDC2, FR2, FC2` | `Luogo di ritiro: "Via Roma"` (incompleto) | Errore: Luogo di ritiro incompleto (manca numero civico o città) o non riconoscibile. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6 |
| TF_B_01_07 | `ST2, LD3, FD2, FLR2, VLR2, FLC1, VLC0, FDR2, VDR2, FDC2, VDC2, FR2, FC2` | `Luogo di consegna: NULL` | Errore: Luogo di consegna obbligatorio mancante o vuoto. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6, Flusso alt. 6.a1 |
| TF_B_01_08 | `ST2, LD3, FD2, FLR2, VLR2, FLC2, VLC1, FDR2, VDR2, FDC2, VDC2, FR2, FC2` | `Luogo di consegna: "Via Verdi"` (incompleto) | Errore: Luogo di consegna incompleto (manca numero civico o città) o non riconoscibile. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6 |
| TF_B_01_09 | `ST2, LD3, FD2, FLR2, VLR2, FLC2, VLC2, FDR1, VDR0, FDC2, VDC2, FR2, FC2` | `Data Ritiro: "2027-05-23"` | Errore: Data Ritiro mancante o con formato diverso da `GG/MM/AAAA`. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6, Flusso alt. 6.a1 |
| TF_B_01_10 | `ST2, LD3, FD2, FLR2, VLR2, FLC2, VLC2, FDR2, VDR1, FDC2, VDC2, FR2, FC2` | `Data Ritiro: "10/10/2025"` | Errore: Data Ritiro precedente alla data odierna. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6 |
| TF_B_01_11 | `ST2, LD3, FD2, FLR2, VLR2, FLC2, VLC2, FDR2, VDR2, FDC1, VDC0, FR2, FC2` | `Data Consegna: NULL` | Errore: Data Consegna mancante o con formato diverso da `GG/MM/AAAA`. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6, Flusso alt. 6.a1 |
| TF_B_01_12 | `ST2, LD3, FD2, FLR2, VLR2, FLC2, VLC2, FDR2, VDR2, FDC2, VDC1, FR2, FC2` | `Data Consegna: "22/05/2027"` (< `Data Ritiro`) | Errore: Data Consegna antecedente alla data odierna o alla Data Ritiro. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6 |
| TF_B_01_13 | `ST2, LD3, FD2, FLR2, VLR2, FLC2, VLC2, FDR2, VDR2, FDC2, VDC2, FR1, FC2` | `Fascia oraria ritiro: NULL` | Errore: Fascia oraria di ritiro obbligatoria non selezionata o non valida. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6, Flusso alt. 6.a1 |
| TF_B_01_14 | `ST2, LD3, FD2, FLR2, VLR2, FLC2, VLC2, FDR2, VDR2, FDC2, VDC2, FR2, FC1` | `Fascia oraria consegna: "09:00 - 10:00"` (< ritiro) | Errore: Fascia oraria di consegna non selezionata, non valida o precedente al ritiro. Il sistema blocca il salvataggio e mostra un messaggio di errore. | Passo 6, Flusso alt. 6.a1 |
| TF_B_01_15 | `ST2, LD3, FD2, FLR2, VLR2, FLC2, VLC2, FDR2, VDR2, FDC2, VDC2, FR2, FC2` | Tutti i valori validi di base | Corretto: Il sistema convalida i dati, registra la nuova richiesta associandole lo stato *“In attesa”* (es. `REQ-23052027-0099`), aggiorna la dashboard del Beneficiario e rende la commissione visibile ai Neighbor della comunità. | Passi 1–6 |
