package tn.assurance.sinistre.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import tn.assurance.sinistre.appel.AppelRefuseException;
import tn.assurance.sinistre.appel.ContratClient;
import tn.assurance.sinistre.appel.ServiceIndisponibleException;
import tn.assurance.sinistre.banque.BanqueAdapter;
import tn.assurance.sinistre.banque.EtatPaiement;
import tn.assurance.sinistre.banque.PaiementRefuseException;
import tn.assurance.sinistre.model.Compensation;
import tn.assurance.sinistre.model.Sinistre;
import tn.assurance.sinistre.model.TypeSinistre;

class SagaIndemnisationTest {

    private static final String REF = "SIN-7-1";
    private static final String RIB = "12345678901234567890";
    private static final BigDecimal DEMANDE = new BigDecimal("3900");
    private static final ServiceIndisponibleException PANNE = new ServiceIndisponibleException("test", null);

    private final SagaJournal journal = mock(SagaJournal.class);
    private final ContratClient contrats = mock(ContratClient.class);
    private final BanqueAdapter banque = mock(BanqueAdapter.class);
    private final SagaIndemnisation saga = new SagaIndemnisation();
    private final Sinistre sinistre = new Sinistre(1L, 3L, "sami@mail.tn", TypeSinistre.ACCIDENT,
            LocalDate.now(), "Choc arrière", RIB);

    @BeforeEach
    void preparer() throws Exception {
        saga.journal = journal;
        saga.contrats = contrats;
        saga.banque = banque;
        sinistre.setReference(REF);
        sinistre.setMontantDemande(DEMANDE);
        when(journal.lire(any())).thenReturn(sinistre);
        when(contrats.reserver(1L, REF, TypeSinistre.ACCIDENT, DEMANDE)).thenReturn(DEMANDE);
        when(banque.ordonnerVirement(anyString(), anyString(), any())).thenReturn(EtatPaiement.EXECUTE);
        when(banque.annulerVirement(REF)).thenReturn(EtatPaiement.ANNULE);
        when(banque.genererQuittance(REF)).thenReturn("QUI-1");
    }

    @Test
    void casNormal() {
        saga.executer(7L);
        verify(contrats).confirmer(1L, REF);
        verify(journal).terminerSucces(any(), eq(DEMANDE), eq("QUI-1"));
        verify(contrats, never()).liberer(any(), any());
    }

    @Test
    void leMontantPayeEstCeluiQueLePlafondPermet() throws Exception {
        BigDecimal restant = new BigDecimal("3500");
        when(contrats.reserver(1L, REF, TypeSinistre.ACCIDENT, DEMANDE)).thenReturn(restant);
        saga.executer(7L);
        verify(banque).ordonnerVirement(REF, RIB, restant);
        verify(journal).terminerSucces(any(), eq(restant), any());
    }

    @Test
    void echecDeReservation_aucunVirement() throws Exception {
        when(contrats.reserver(any(), any(), any(), any())).thenThrow(PANNE);
        doThrow(new AppelRefuseException(404, "RESERVATION_INTROUVABLE", "")).when(contrats).liberer(1L, REF);
        saga.executer(7L);
        verify(banque, never()).ordonnerVirement(any(), any(), any());
        verify(journal).terminerEchec(any());
    }

    @Test
    void virementRefuse_plafondLibereSansAnnulation() throws Exception {
        when(banque.ordonnerVirement(any(), any(), any())).thenThrow(new PaiementRefuseException("RIB refusé"));
        saga.executer(7L);
        verify(contrats).liberer(1L, REF);
        verify(banque, never()).annulerVirement(any());
        verify(journal).terminerEchec(any());
    }

    @Test
    void delaiDepasseMaisVirementExecute_laSagaContinue() throws Exception {
        when(banque.ordonnerVirement(any(), any(), any())).thenThrow(PANNE);
        when(banque.consulterStatut(REF)).thenReturn(EtatPaiement.EXECUTE);
        saga.executer(7L);
        verify(journal).terminerSucces(any(), eq(DEMANDE), eq("QUI-1"));
        verify(contrats, never()).liberer(any(), any());
    }

    @Test
    void banqueInjoignable_onNeDefaitRienEtOnReprendraPlusTard() throws Exception {
        when(banque.ordonnerVirement(any(), any(), any())).thenThrow(PANNE);
        when(banque.consulterStatut(REF)).thenThrow(PANNE);
        saga.executer(7L);
        verify(contrats, never()).liberer(any(), any());
        verify(journal, never()).terminerEchec(any());
        verify(journal, never()).terminerSucces(any(), any(), any());
    }

    @Test
    void echecDeConfirmation_virementAnnulePuisPlafondLibere() {
        doThrow(PANNE).when(contrats).confirmer(1L, REF);
        saga.executer(7L);
        InOrder ordre = inOrder(banque, contrats, journal);
        ordre.verify(banque).annulerVirement(REF);
        ordre.verify(contrats).liberer(1L, REF);
        ordre.verify(journal).terminerEchec(any());
    }

    @Test
    void annulationImpossible_lePlafondResteReserve() {
        doThrow(PANNE).when(contrats).confirmer(1L, REF);
        when(banque.annulerVirement(REF)).thenThrow(PANNE);
        saga.executer(7L);
        verify(contrats, never()).liberer(any(), any());
        verify(journal, never()).terminerEchec(any());
    }

    @Test
    void repriseDUneCompensation_neRelancePasLePaiement() throws Exception {
        sinistre.setCompensation(Compensation.ANNULER_ET_LIBERER);
        saga.executer(7L);
        verify(banque, never()).ordonnerVirement(any(), any(), any());
        verify(banque).annulerVirement(REF);
        verify(journal).terminerEchec(any());
    }

    @Test
    void echecDeQuittance_troisEssaisPuisTraitementManuel() {
        when(banque.genererQuittance(REF)).thenThrow(PANNE);
        saga.executer(7L);
        verify(banque, times(3)).genererQuittance(REF);
        verify(journal).terminerSucces(any(), eq(DEMANDE), eq(null));
    }
}
