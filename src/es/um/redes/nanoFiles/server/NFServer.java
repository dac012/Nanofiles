package es.um.redes.nanoFiles.server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Servidor que se ejecuta en un hilo propio. Creará objetos
 * {@link NFServerThread} cada vez que se conecte un cliente.
 */
public class NFServer implements Runnable {

	private ServerSocket serverSocket = null;

	public NFServer(int port) throws IOException {
		/*
		 * TODO: Crear una direción de socket a partir del puerto especificado
		 */
		InetSocketAddress FileServerSocketAddress = new InetSocketAddress(port);
		/*
		 * TODO: Crear un socket servidor y ligarlo a la dirección de socket anterior
		 */
		this.serverSocket = new ServerSocket();
		this.serverSocket.bind(FileServerSocketAddress);
	}

	/**
	 * Método que ejecuta el hilo principal del servidor (creado por startServer).
	 * 
	 * @see java.lang.Runnable#run()
	 */
	public void run() {
			while (true) {
				/*
				 * TODO: Usar el socket servidor para esperar conexiones de otros peers que
				 * soliciten descargar ficheros
				 */
				/*
				 * TODO: Al establecerse la conexión con un peer, la comunicación con dicho
				 * cliente se hace en el método NFServerComm.serveFilesToClient(socket), al cual
				 * hay que pasarle el objeto Socket devuelto por accept (retorna un nuevo socket
				 * para hablar directamente con el nuevo cliente conectado)
				 */
				Socket socket;
				try {
					socket = serverSocket.accept();
					NFServerThread sHilo = new NFServerThread(socket);
					sHilo.start();
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
	}

	/**
	 * Método que crea un hilo de esta clase y lo ejecuta en segundo plano,
	 * empezando por el método "run".
	 */
	public void startServer() {
		new Thread(this).start();
	}

	/**
	 * Método que detiene el servidor, cierra el socket servidor y termina los hilos
	 * que haya ejecutándose
	 */
	public void stopServer() {
	}
}
