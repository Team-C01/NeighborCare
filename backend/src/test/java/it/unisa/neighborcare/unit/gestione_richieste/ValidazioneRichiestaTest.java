package it.unisa.neighborcare.unit.gestione_richieste;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.CampoObbligatorioStrategy;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.FasciaOrariaValidationStrategy;
import it.unisa.neighborcare.sottosistemi.gestione_richieste.service.ValidatoreCampo;

class ValidazioneRichiestaTest {
    @Test
    void strategiaCampoObbligatorioRifiutaValoriAssentiOSpazi() {
        CampoObbligatorioStrategy strategia = new CampoObbligatorioStrategy();

        assertFalse(strategia.valida(null));
        assertFalse(strategia.valida(""));
        assertFalse(strategia.valida(" \t "));
        assertTrue(strategia.valida("Ritiro spesa"));
    }

    @Test
    void strategiaFasciaOrariaAccettaSoloIntervalliDiUnOra() {
        FasciaOrariaValidationStrategy strategia = new FasciaOrariaValidationStrategy();

        assertTrue(strategia.valida("10:00 - 11:00"));
        assertTrue(strategia.valida("18:00 - 19:00"));
        assertFalse(strategia.valida(null));
        assertFalse(strategia.valida("10:00 - 10:30"));
        assertFalse(strategia.valida("19:00 - 20:00"));
        assertFalse(strategia.valida("intervallo non valido"));
    }

    @Test
    void contestoStrategyDelegaAllaStrategiaConfigurata() {
        ValidatoreCampo validatore = new ValidatoreCampo();
        validatore.setStrategia(new CampoObbligatorioStrategy());

        assertTrue(validatore.eseguiValidazione("Valore presente"));
        assertFalse(validatore.eseguiValidazione("   "));
    }
}
