package server;



import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

/**
 * Startet den RMI-Server:
 * 1. RMI-Registry auf Port 1099 erzeugen
 * 2. Den Bestelldienst unter dem Namen "Bestelldienst" registrieren
 * Danach koennen Clients den Dienst per Naming.lookup finden.
 */
public class Server {

    public static void main(String[] args) throws Exception {
        Registry registry = LocateRegistry.createRegistry(1099);
        registry.rebind("Bestelldienst", new BestelldienstImpl());

        System.out.println("Server gestartet. Bestelldienst auf Port 1099 registriert.");
    }
}
