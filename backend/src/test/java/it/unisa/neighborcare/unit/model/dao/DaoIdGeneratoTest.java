package it.unisa.neighborcare.unit.model.dao;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import it.unisa.neighborcare.model.dao.BeneficiarioDAOImpl;
import it.unisa.neighborcare.model.dao.ComunitaDAOImpl;
import it.unisa.neighborcare.model.dao.UtenteRegistratoDAOImpl;
import it.unisa.neighborcare.model.dao.UtenteRegistratoDAO;
import it.unisa.neighborcare.model.entity.Beneficiario;
import it.unisa.neighborcare.model.entity.Comunita;
import it.unisa.neighborcare.model.entity.UtenteRegistrato;

class DaoIdGeneratoTest {
    @Test
    void comunitaRifiutaUnIdGeneratoNullo() {
        ComunitaDAOImpl comunitaDAO = new ComunitaDAOImpl(mock(JdbcTemplate.class));

        assertThrows(RuntimeException.class, () -> comunitaDAO.inserisci(new Comunita()));
    }

    @Test
    void utenteRegistratoRifiutaUnIdGeneratoNullo() {
        UtenteRegistratoDAOImpl utenteRegistratoDAO =
                new UtenteRegistratoDAOImpl(mock(JdbcTemplate.class));

        assertThrows(
                RuntimeException.class,
                () -> utenteRegistratoDAO.inserisci(new UtenteRegistrato())
        );
    }

    @Test
    void beneficiarioRifiutaUnIdUtenteNulloPrimaDiAccedereAiDati() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        UtenteRegistratoDAO utenteRegistratoDAO = mock(UtenteRegistratoDAO.class);
        BeneficiarioDAOImpl beneficiarioDAO =
                new BeneficiarioDAOImpl(jdbcTemplate, utenteRegistratoDAO);

        assertThrows(
                RuntimeException.class,
                () -> beneficiarioDAO.inserisciConUtenteEsistente(new Beneficiario())
        );

        verifyNoInteractions(jdbcTemplate);
    }
}
