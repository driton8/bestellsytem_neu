package server;

import model.Artikel;
import model.BestellPosition;
import model.Bestellung;
import model.Kunde;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Datenhaltungsschicht: ALLE Datenbankzugriffe in einer Klasse.
 * Verwendet JDBC mit PreparedStatement.
 */
public class Datenbank {

    private static final String URL = "jdbc:mariadb://localhost:3306/bestellsystem";
    private static final String BENUTZER = "root";
    private static final String PASSWORT = "Driton.08";

    private Connection verbinde() throws SQLException {
        return DriverManager.getConnection(URL, BENUTZER, PASSWORT);
    }

    /** Sucht einen Kunden per E-Mail. Gibt null zurueck, wenn keiner existiert. */
    public Kunde findeKunde(String email) throws SQLException {
        String sql = "SELECT * FROM Kunde WHERE Email = ?";
        try (Connection con = verbinde();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Kunde(
                            rs.getInt("KundenID"),
                            rs.getString("Name"),
                            rs.getString("Vorname"),
                            rs.getString("Email"),
                            rs.getString("Telefon"),
                            rs.getString("Strasse"),
                            rs.getString("PLZ"),
                            rs.getString("Ort"),
                            rs.getDate("Registrierdatum").toLocalDate());
                }
                return null;
            }
        }
    }

    /** Legt einen Kunden an. Die KundenID vergibt die Datenbank (AUTO_INCREMENT). */
    public void speichereKunde(Kunde kunde) throws SQLException {
        String sql = "INSERT INTO Kunde (Name, Vorname, Email, Telefon, Strasse, PLZ, Ort, Registrierdatum) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = verbinde();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, kunde.getName());
            ps.setString(2, kunde.getVorname());
            ps.setString(3, kunde.getEmail());
            ps.setString(4, kunde.getTelefon());
            ps.setString(5, kunde.getStrasse());
            ps.setString(6, kunde.getPlz());
            ps.setString(7, kunde.getOrt());
            ps.setDate(8, Date.valueOf(LocalDate.now()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    kunde.setKundenID(keys.getInt(1));
                }
            }
        }
    }

    /** Laedt alle Artikel (typisierte Liste, siehe Vorlesung Collections/Generics). */
    public List<Artikel> alleArtikel() throws SQLException {
        String sql = "SELECT * FROM Artikel";
        List<Artikel> liste = new ArrayList<>();
        try (Connection con = verbinde();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new Artikel(
                        rs.getInt("ArtikelNr"),
                        rs.getString("Bezeichnung"),
                        rs.getDouble("Preis"),
                        rs.getInt("Lagerbestand"),
                        rs.getInt("Lieferzeit_Tage")));
            }
        }
        return liste;
    }

    /** Laedt einen Artikel per Nummer. Gibt null zurueck, wenn er nicht existiert. */
    public Artikel findeArtikel(int artikelNr) throws SQLException {
        String sql = "SELECT * FROM Artikel WHERE ArtikelNr = ?";
        try (Connection con = verbinde();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, artikelNr);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Artikel(
                            rs.getInt("ArtikelNr"),
                            rs.getString("Bezeichnung"),
                            rs.getDouble("Preis"),
                            rs.getInt("Lagerbestand"),
                            rs.getInt("Lieferzeit_Tage"));
                }
                return null;
            }
        }
    }

    /** Reduziert den Lagerbestand eines Artikels um die bestellte Menge. */
    public void reduziereLagerbestand(int artikelNr, int menge) throws SQLException {
        String sql = "UPDATE Artikel SET Lagerbestand = Lagerbestand - ? WHERE ArtikelNr = ?";
        try (Connection con = verbinde();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, menge);
            ps.setInt(2, artikelNr);
            ps.executeUpdate();
        }
    }

    /** Erhoeht den Lagerbestand wieder (wird bei einer Stornierung aufgerufen). */
    public void erhoeheLagerbestand(int artikelNr, int menge) throws SQLException {
        String sql = "UPDATE Artikel SET Lagerbestand = Lagerbestand + ? WHERE ArtikelNr = ?";
        try (Connection con = verbinde();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, menge);
            ps.setInt(2, artikelNr);
            ps.executeUpdate();
        }
    }


    /** Speichert Bestellung + Positionen. Die BestellNr vergibt die Datenbank. */
    public void speichereBestellung(Bestellung bestellung) throws SQLException {
        String sqlBestellung = "INSERT INTO Bestellung (KundenID, Bestelldatum, Gesamtpreis, Versandtermin, Status) "
                + "VALUES (?, ?, ?, ?, ?)";
        String sqlPosition = "INSERT INTO BestellPosition (BestellNr, ArtikelNr, Menge, Einzelpreis) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection con = verbinde()) {
            // 1. Bestellung speichern und neue BestellNr auslesen
            try (PreparedStatement ps = con.prepareStatement(sqlBestellung, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, bestellung.getKundenID());
                ps.setDate(2, Date.valueOf(bestellung.getBestelldatum()));
                ps.setDouble(3, bestellung.getGesamtpreis());
                ps.setDate(4, Date.valueOf(bestellung.getVersandtermin()));
                ps.setString(5, bestellung.getStatus());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        bestellung.setBestellNr(keys.getInt(1));
                    }
                }
            }
            // 2. Positionen mit der neuen BestellNr speichern
            try (PreparedStatement ps = con.prepareStatement(sqlPosition)) {
                for (BestellPosition p : bestellung.getPositionen()) {
                    ps.setInt(1, bestellung.getBestellNr());
                    ps.setInt(2, p.getArtikelNr());
                    ps.setInt(3, p.getMenge());
                    ps.setDouble(4, p.getEinzelpreis());
                    ps.executeUpdate();
                }
            }
        }
    }

    /** Aendert den Status einer Bestellung ("Storniert" oder "Versendet"). */
    public void aendereStatus(int bestellNr, String neuerStatus) throws SQLException {
        String sql = "UPDATE Bestellung SET Status = ? WHERE BestellNr = ?";
        try (Connection con = verbinde();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, neuerStatus);
            ps.setInt(2, bestellNr);
            ps.executeUpdate();
        }
    }
}