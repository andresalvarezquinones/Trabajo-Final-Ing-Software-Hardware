public class AlertObserver implements TransportObserver {   //alertobserver implementa interfaz de transportobserver para recibir alertas sobre precio y tiempo de transporte

    private double maxCost; //costo maximo
    private int maxETA; //tiempo maximo

    private Logger logger;

    public AlertObserver(double maxCost, int maxETA) {  //constructor para maximos de tiempo y costo

        this.maxCost = maxCost;
        this.maxETA = maxETA;

        logger = Logger.getInstance(); //definis instancia de logger para enviar alertas
    }

    @Override
    public void onUpdate(TransportSnapshot snapshot) {  //metodo para advertencias en logger si se superan maximos

        if (snapshot.getCost() > maxCost) {     //si costo de transporte > costo maximo, loguea una advertencia

            logger.logWarning("Costo muy alto: $" + String.format("%.2f", snapshot.getCost()));

        }

        if (snapshot.getEta() > maxETA) {   //si tiempo de llegada > tiempo maximo, loguea un error

            logger.logError(
                    "ETA demasiado alto: " + snapshot.getEta() + " min");
        }
    }
}



