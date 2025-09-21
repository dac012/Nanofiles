package es.um.redes.nanoFiles.server;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.Socket;

import es.um.redes.nanoFiles.message.PeerMessage;
import es.um.redes.nanoFiles.message.PeerMessageOps;

public class NFServerComm {

	public static void serveFilesToClient(Socket socket) {
		boolean clientConnected = true;
		// Bucle para atender mensajes del cliente
		try {
			/*
			 * TODO: Crear dis/dos a partir del socket
			 */
			DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
			DataInputStream dis = new DataInputStream(socket.getInputStream());
			while (clientConnected) { // Bucle principal del servidor
				// TODO: Leer un mensaje de socket y convertirlo a un objeto PeerMessage
				String data = dis.readUTF();
				PeerMessage message = PeerMessage.fromString(data);
				/*
				 * TODO: Actuar en función del tipo de mensaje recibido. Se pueden crear
				 * métodos en esta clase, cada uno encargado de procesar/responder un tipo de petición.
				 */
				switch (message.getOperation()) {
				case PeerMessageOps.OP_FILE_NOT_FOUND:
					String respuesta = message.toEncodedString();
					dos.writeUTF(respuesta);
					break;
				case PeerMessageOps.OP_FILE_FOUND:
					String hash = message.getHash();
					int idx = Integer.parseInt(message.getIdx());
					int partes = Integer.parseInt(message.getPartes());
					while(idx<partes) {
						respuesta = message.toEncodedString();
						dos.writeUTF(respuesta);
						idx++;
						if(idx<partes) {
							message = new PeerMessage(PeerMessageOps.OP_DOWNLOAD, String.valueOf(idx), String.valueOf(partes), hash);
							respuesta = message.toEncodedString();
							message = PeerMessage.fromString(respuesta);
						}
					}
					break;
				case PeerMessageOps.OP_CLOSE:
					clientConnected = false;
					break;
				}
			}
			socket.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

}
