public class Main
{

    public static void main(String[] args)
    {

        TransportMonitor monitor = new TransportMonitor();  //ya no recibe estrategia en el constructor

        ConsolePrinter printer = new ConsolePrinter();

        AlertObserver alert = new AlertObserver(5000, 40); //SON VALORES A MODO DE EJEMPLO, SON SOLO PARA TESTEAR EL ALERTOBSERVER!!!

        monitor.subscribe(printer);

        monitor.subscribe(alert);

        monitor.addFase(new TaxiStrategy(), 4);         //4 ciclos de taxi (aca se ve que es mas comodo usar la clase Fase en vez de listas)

        monitor.addFase(new BicicletaStrategy(), 3);    //3 ciclos de bicicleta

        monitor.addFase(new ColectivoStrategy(), 3);    //3 ciclos de colectivo

        monitor.start(2000);
    }
}