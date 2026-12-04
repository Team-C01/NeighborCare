package it.unisa.neighborcare.sottosistemi.gestione_comunicazione.service;

import java.util.List;
import java.util.Set;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.unisa.neighborcare.model.dao.ChatDAO;
import it.unisa.neighborcare.model.dao.MessaggioDAO;
import it.unisa.neighborcare.model.dao.RichiestaDAO;
import it.unisa.neighborcare.model.entity.Chat;
import it.unisa.neighborcare.model.entity.Messaggio;
import it.unisa.neighborcare.model.entity.Richiesta;
import it.unisa.neighborcare.model.entity.StatoRichiesta;
import it.unisa.neighborcare.sottosistemi.gestione_utenti.service.AutorizzazioneService;

@Service
public class ChatService {
    private static final Set<StatoRichiesta> STATI_OPERATIVI = Set.of(
        StatoRichiesta.ACCETTATA,
        StatoRichiesta.RITIRATA,
        StatoRichiesta.CONSEGNATA
    );

    private final ChatDAO chatDAO;
    private final MessaggioDAO messaggioDAO;
    private final RichiestaDAO richiestaDAO;
    private final AutorizzazioneService autorizzazioneService;

    public ChatService(
        ChatDAO chatDAO,
        MessaggioDAO messaggioDAO,
        RichiestaDAO richiestaDAO,
        AutorizzazioneService autorizzazioneService
    ) {
        this.chatDAO = chatDAO;
        this.messaggioDAO = messaggioDAO;
        this.richiestaDAO = richiestaDAO;
        this.autorizzazioneService = autorizzazioneService;
    }

    @Transactional
    public ChatAccesso ottieniChat(Integer idRichiesta, Authentication authentication) {
        Richiesta richiesta = richiestaAutorizzata(idRichiesta, authentication);
        verificaNeighborAssegnato(richiesta);
        boolean solaLettura = !STATI_OPERATIVI.contains(richiesta.getStato());
        Chat chat = chatDAO.trovaPerRichiesta(idRichiesta)
            .orElseGet(() -> {
                if (solaLettura) {
                    throw nonDisponibile();
                }
                return creaChat(richiesta);
            });
        return new ChatAccesso(chat, richiesta, solaLettura);
    }

    @Transactional
    public Chat creaChat(Integer idRichiesta, Authentication authentication) {
        Richiesta richiesta = richiestaAutorizzata(idRichiesta, authentication);
        verificaNeighborAssegnato(richiesta);
        if (!STATI_OPERATIVI.contains(richiesta.getStato())) {
            throw nonDisponibile();
        }
        return chatDAO.trovaPerRichiesta(idRichiesta)
            .orElseGet(() -> creaChat(richiesta));
    }

    @Transactional(readOnly = true)
    public List<Messaggio> ottieniMessaggi(ChatAccesso accesso) {
        if (accesso == null || accesso.chat() == null || accesso.chat().getIdChat() == null) {
            throw new IllegalArgumentException("Chat non valida");
        }
        return List.copyOf(messaggioDAO.trovaPerChat(accesso.chat().getIdChat()));
    }

    @Transactional
    public List<Messaggio> ottieniMessaggi(Integer idRichiesta, Authentication authentication) {
        return ottieniMessaggi(ottieniChat(idRichiesta, authentication));
    }

    private Chat creaChat(Richiesta richiesta) {
        Chat chat = new Chat();
        chat.setIdRichiesta(richiesta.getIdRichiesta());
        try {
            chatDAO.crea(chat);
            return chat;
        } catch (DataIntegrityViolationException exception) {
            return chatDAO.trovaPerRichiesta(richiesta.getIdRichiesta())
                .orElseThrow(() -> exception);
        }
    }

    private Richiesta richiestaAutorizzata(Integer idRichiesta, Authentication authentication) {
        if (idRichiesta == null || idRichiesta <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Richiesta non selezionata");
        }
        Richiesta richiesta = richiestaDAO.trovaPerId(idRichiesta)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Richiesta non trovata"));
        if (!autorizzazioneService.partecipanteRichiesta(idRichiesta, authentication)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Non sei partecipante della richiesta");
        }
        return richiesta;
    }

    private void verificaNeighborAssegnato(Richiesta richiesta) {
        if (richiesta.getIdNeighbor() == null) {
            throw nonDisponibile();
        }
    }

    private ResponseStatusException nonDisponibile() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "La chat non è disponibile");
    }
}
