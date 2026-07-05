package server;

import model.Artikel;
import model.BestellPosition;
import model.Bestellung;
import model.Kunde;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Logikschicht: Implementierung des Remote-Interface (RMI) mit der Geschaeftslogik.
 * Nimmt die Aufrufe des Clients entgegen, fuehrt die Logik aus
 * (Verfuegbarkeit, Gesamtpreis, Versandtermin, Stornierungsregel, Lagerbestand)
 * und nutzt fuer alle Daten die Klasse Datenbank.
 * Datenbankfehler (SQLException) werden in RemoteException verpackt,
 * damit der Client davon erfaehrt.
 */
public class BestelldienstImpl extends UnicastRemoteObject implements Bestelldienst {

    private Datenbank datenbank = new Datenbank();

    public BestelldienstImpl() throws RemoteException {
        super();
    }

    @Override
    public boolean istKundeRegistriert(String email) throws RemoteException {
        try {
            return datenbank.findeKunde(email) != null;
        } catch (SQLException e) {
            throw new RemoteException("Datenbankfehler bei istKundeRegistriert", e);
        }
    }

    @Override
    public Kunde findeKunde(String email) throws RemoteException {
        try {
            return datenbank.findeKunde(email);
        } catch (SQLException e) {
            throw new RemoteException("Datenbankfehler bei findeKunde", e);
        }
    }

    @Override
    public Kunde registriereKunde(Kunde kunde) throws RemoteException {
        try {
            datenbank.speichereKunde(kunde);
            return kunde;
        } catch (SQLException e) {
            throw new RemoteException("Datenbankfehler bei registriereKunde", e);
        }
    }

    @Override
    public List<Artikel> holeAlleArtikel() throws RemoteException {
        try {
            return datenbank.alleArtikel();
        } catch (SQLException e) {
            throw new RemoteException("Datenbankfehler bei holeAlleArtikel", e);
        }
    }

    /**
     * Loest die Bestellung aus (Schritte 8-12 der Aufgabenstellung):
     * Verfuegbarkeit pruefen, Gesamtpreis berechnen,
     * Versandtermin = heute + laengste Lieferzeit, Bestellung speichern
     * (die Bestellnummer vergibt die Datenbank),
     * danach den Lagerbestand der bestellten Artikel reduzieren.
     * Der Warenkorb ist eine Map: ArtikelNr -> Menge.
     */
    @Override
    public Bestellung loeseBestellungAus(int kundenID, Map<Integer, Integer> warenkorb)
            throws RemoteException, ArtikelNichtVerfuegbarException {
        try {
            double gesamtpreis = 0;
            int laengsteLieferzeit = 0;

            Bestellung bestellung = new Bestellung(0, kundenID, LocalDate.now(), 0, LocalDate.now(), "Offen");

            for (Map.Entry<Integer, Integer> eintrag : warenkorb.entrySet()) {
                int artikelNr = eintrag.getKey();
                int menge = eintrag.getValue();

                Artikel artikel = datenbank.findeArtikel(artikelNr);

                // Verfuegbarkeit pruefen -> sonst eigene checked Exception
                if (artikel == null || artikel.getLagerbestand() < menge) {
                    throw new ArtikelNichtVerfuegbarException(
                            "Artikel Nr. " + artikelNr + " ist nicht in ausreichender Menge verfuegbar!");
                }

                gesamtpreis = gesamtpreis + (artikel.getPreis() * menge);

                // Der Artikel mit der laengsten Lieferzeit bestimmt den Versandtermin
                if (artikel.getLieferzeitTage() > laengsteLieferzeit) {
                    laengsteLieferzeit = artikel.getLieferzeitTage();
                }

                bestellung.getPositionen().add(
                        new BestellPosition(0, artikelNr, menge, artikel.getPreis()));
            }

            // Berechnete Werte setzen und speichern
            bestellung.setGesamtpreis(gesamtpreis);
            bestellung.setVersandtermin(LocalDate.now().plusDays(laengsteLieferzeit));
            datenbank.speichereBestellung(bestellung);

            // Lagerbestand der bestellten Artikel reduzieren
            for (Map.Entry<Integer, Integer> eintrag : warenkorb.entrySet()) {
                datenbank.reduziereLagerbestand(eintrag.getKey(), eintrag.getValue());
            }

            return bestellung;

        } catch (SQLException e) {
            throw new RemoteException("Datenbankfehler bei loeseBestellungAus", e);
        }
    }

    /**
     * Stornieren ist nur bis zum Versandtermin erlaubt (Schritt 14).
     * Bei erfolgreicher Stornierung wird der Lagerbestand wieder zurueckgebucht.
     */
    @Override
    public boolean storniereBestellung(Bestellung bestellung) throws RemoteException {
        try {
            if (LocalDate.now().isAfter(bestellung.getVersandtermin())) {
                return false; // Frist abgelaufen
            }
            datenbank.aendereStatus(bestellung.getBestellNr(), "Storniert");

            // Lagerbestand wieder zurueckbuchen
            for (BestellPosition p : bestellung.getPositionen()) {
                datenbank.erhoeheLagerbestand(p.getArtikelNr(), p.getMenge());
            }

            bestellung.setStatus("Storniert");
            return true;
        } catch (SQLException e) {
            throw new RemoteException("Datenbankfehler bei storniereBestellung", e);
        }
    }

    /** Markiert die Bestellung als versendet (Schritt 15). */
    @Override
    public void versendeBestellung(Bestellung bestellung) throws RemoteException {
        try {
            datenbank.aendereStatus(bestellung.getBestellNr(), "Versendet");
            bestellung.setStatus("Versendet");
        } catch (SQLException e) {
            throw new RemoteException("Datenbankfehler bei versendeBestellung", e);
        }
    }
}