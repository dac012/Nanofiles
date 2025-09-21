package es.um.redes.nanoFiles.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class NFServerSimple {

	private static final int SERVERSOCKET_ACCEPT_TIMEOUT_MILISECS = 1000;
	private static final String STOP_SERVER_COMMAND = "fgstop";
	private ServerSocket serverSocket = null;

	public NFServerSimple(int port) throws IOException {
		/*
		 * TODO: Crear una direción de socket a partir del puerto especificado
		 */
		InetSocketAddress FileServerSocketAddress = new InetSocketAddress(port);
		/*
		 * TODO: Crear un socket servidor y ligarlo a la dirección de socket anterior
		 */
		this.serverSocket = new ServerSocket();
		this.serverSocket.bind(FileServerSocketAddress);
		/*
		 * TODO: (Opcional) Establecer un timeout para que el método accept no espere
		 * indefinidamente
		 */
		this.serverSocket.setSoTimeout(SERVERSOCKET_ACCEPT_TIMEOUT_MILISECS);
	}

	/**
	 * Método para ejecutar el servidor de ficheros en primer plano. Sólo es capaz
	 * de atender una conexión de un cliente. Una vez se lanza, ya no es posible
	 * interactuar con la aplicación a menos que se implemente la funcionalidad de
	 * detectar el comando STOP_SERVER_COMMAND (opcional)
	 * 
	 */
	public void run() {
		/*
		 * TODO: Comprobar que el socket servidor está creado y ligado
		 */

		boolean stopServer = false;
		System.out.println("Enter '" + STOP_SERVER_COMMAND + "' to stop the server");
		BufferedReader command = new BufferedReader(new InputStreamReader(System.in));
		while (!stopServer) {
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
			/*
			 * TODO: (Para poder detener el servidor y volver a aceptar comandos).
			 * Establecer un temporizador en el ServerSocket antes de ligarlo, para
			 * comprobar mediante standardInput.ready()) periódicamente si se ha tecleado el
			 * comando "fgstop", en cuyo caso se cierra el socket servidor y se sale del
			 * bucle (Opcional)
			 */
			Socket socket;
			try {
				socket = serverSocket.accept();
				NFServerComm.serveFilesToClient(socket);
			} catch (IOException e) {
				try {
					if (command.ready() && STOP_SERVER_COMMAND.equals(command.readLine())) {
					    stopServer = true;
					}
				} catch (IOException e1) {
					e1.printStackTrace();
				}
			}
		}
		try {
			serverSocket.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
		System.out.println("NFServerSimple stopped");

	}
}
