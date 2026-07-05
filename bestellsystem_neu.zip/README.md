# Bestellsystem (Java RMI + JDBC + MariaDB) - einfache Version

Nur 3 Pakete, 10 Klassen. Die drei Schichten der Architektur:

    Client (Praesentation)  ->  BestelldienstImpl (Logik)  ->  Datenbank (Datenhaltung)
                            RMI                          JDBC

## Pakete und Klassen

| Paket   | Klasse                          | Aufgabe                                        |
|---------|--------------------------------|------------------------------------------------|
| client  | Client                          | Menues, Tastatureingaben, RMI-Aufrufe          |
| server  | Server                          | Startet RMI-Registry (Port 1099)               |
| server  | Bestelldienst                   | Remote-Interface (was der Server anbietet)     |
| server  | BestelldienstImpl               | Geschaeftslogik (Preis, Verfuegbarkeit, Termin)|
| server  | Datenbank                       | ALLE JDBC-Zugriffe in einer Klasse             |
| server  | ArtikelNichtVerfuegbarException | Eigene checked Exception                       |
| model   | Kunde, Artikel, Bestellung, BestellPosition | Datenklassen (Serializable)        |

## Einrichtung

1. Schema einspielen:   mysql -u root -p < sql/schema.sql
2. mariadb-java-client-3.5.9.jar in den Ordner lib/ legen
3. Passwort pruefen in: src/server/Datenbank.java
4. Ordner in VS Code oeffnen, warten bis "Java: Ready"

## Starten

1. Run and Debug -> "Server starten"  (warten auf "Server gestartet...")
2. Run and Debug -> "Client starten"  (Eingaben im integrierten Terminal)

## Getestet

Registrierung, Wiedererkennung per E-Mail, Bestellung mit korrektem
Gesamtpreis und Versandtermin (= heute + laengste Lieferzeit),
Stornierung, Versand, Verfuegbarkeits-Exception, Tippfehler-Schutz.
