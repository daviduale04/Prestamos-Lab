package ec.edu.upse.equipos.application;

public class OperacionRechazadaException extends RuntimeException {
    private final int codigoHttp;

    public OperacionRechazadaException(int codigoHttp, String message) {
        super(message);
        this.codigoHttp = codigoHttp;
    }

    public int getCodigoHttp() {
        return codigoHttp;
    }
}