package es.um.redes.nanoFiles.directory.server;

import java.io.*;
import java.net.*;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;

import es.um.redes.nanoFiles.directory.message.DirMessage;
import es.um.redes.nanoFiles.directory.message.DirMessageOps;
import es.um.redes.nanoFiles.util.FileInfo;

public class DirectoryThread extends Thread {

	/**
	 * Socket de comunicación UDP con el cliente UDP (DirectoryConnector)
	 */
	protected DatagramSocket socket = null;

	/**
	 * Probabilidad de descartar un mensaje recibido en el directorio (para simular
	 * enlace no confiable y testear el código de retransmisión)
	 */
	protected double messageDiscardProbability;

	/**
	 * Estructura para guardar los nicks de usuarios registrados, y la fecha/hora de
	 * registro
	 * 
	 */
	private HashMap<String, LocalDateTime> nicks;
	/**
	 * Estructura para guardar los usuarios servidores (nick, direcciones de socket
	 * TCP)
	 */
	// TCP)
	private HashMap<String, InetSocketAddress> servers;
	/**
	 * Estructura para guardar la lista de ficheros publicados por todos los peers
	 * servidores, cada fichero identificado por su hash
	 */
	private HashMap<String, FileInfo> files;

	public DirectoryThread(int directoryPort, double corruptionProbability) throws SocketException {
		/*
		 * TODO: Crear dirección de socket con el puerto en el que escucha el directorio
		 */
		// TODO: Crear el socket UDP asociado a la dirección de socket anterior
		// HECHO
		socket = new DatagramSocket(directoryPort);
		messageDiscardProbability = corruptionProbability;
		nicks = new HashMap<String, LocalDateTime>();
		servers = new HashMap<String, InetSocketAddress>();
		files = new HashMap<String, FileInfo>();
	}

	public void run() {
		byte[] receptionBuffer = new byte[DirMessage.PACKET_MAX_SIZE];
		DatagramPacket requestPacket = new DatagramPacket(receptionBuffer, receptionBuffer.length);
		InetSocketAddress clientId = null;

		System.out.println("Directory starting...");
		System.out.println("Server listening on socket addresss " + socket.getLocalSocketAddress());

		while (true) {
			try {

				// TODO: Recibimos a través del socket el datagrama con mensaje de solicitud
				// HECHO
				socket.receive(requestPacket);
				// TODO: Averiguamos quién es el cliente
				// HECHO
				clientId = (InetSocketAddress) requestPacket.getSocketAddress();
				// Vemos si el mensaje debe ser descartado por la probabilidad de descarte

				double rand = Math.random();
				if (rand < messageDiscardProbability) {
					System.err.println("Directory DISCARDED datagram from " + clientId);
					continue;
				}

				// Analizamos la solicitud y la procesamos

				if (requestPacket.getLength() > 0) {
					processRequestFromClient(requestPacket.getData(), requestPacket.getLength(),clientId);
				} else {
					System.err.println("Directory received EMPTY datagram from " + clientId);
				}
			} catch (IOException e) {
				e.printStackTrace();
				System.err.println("Directory received EMPTY datagram from " + clientId);				
				break;
			}
		}
		// Cerrar el socket
		socket.close();
	}

	// Método para procesar la solicitud enviada por clientAddr
	public void processRequestFromClient(byte[] data, int lenght, InetSocketAddress clientAddr) throws IOException {
		// TODO: Construir un objeto mensaje (DirMessage) a partir de los datos recibidos
		// PeerMessage.buildMessageFromReceivedData(data)
		DirMessage mensaje = DirMessage.buildMessageFromReceivedData(data);
		
		// TODO: Actualizar estado del directorio y enviar una respuesta en función del
		// tipo de mensaje recibido
		byte opcode = mensaje.getOpcode();
		if(opcode==DirMessageOps.OPCODE_LOGIN) {
			sendLoginOK(clientAddr);
		} else if(opcode==DirMessageOps.OPCODE_REGISTER_USERNAME) {
			sendRegisterOK(clientAddr, mensaje.getUserName());
		} else if(opcode==DirMessageOps.OPCODE_GETUSERS) {
			sendUserList(clientAddr);
		} else if(opcode==DirMessageOps.OPCODE_REMOVE_NICKNAME) {
			sendRemoveNicknameOK(clientAddr, mensaje);
		} else if(opcode==DirMessageOps.OPCODE_SERVE_FILES) {
			sendServeFilesOK(clientAddr, mensaje);
		} else if(opcode==DirMessageOps.OPCODE_REMOVE_FILES) {
			sendRemoveFilesOK(clientAddr, mensaje);
		} else if(opcode==DirMessageOps.OPCODE_GETFILES) {
			sendFileList(clientAddr);
		} else if(opcode==DirMessageOps.OPCODE_LOOKUP_USERNAME) {
			sendUsername(clientAddr, mensaje);
		}
	}

	// Método para enviar la confirmación del registro
	private void sendLoginOK(InetSocketAddress clientAddr) throws IOException {
		// TODO: Construir el datagrama con la respuesta y enviarlo por el socket al cliente
		byte[] responseData = DirMessage.buildLoginOKResponseMessage(servers.size());
		DatagramPacket packetToClient = new DatagramPacket(responseData, responseData.length, clientAddr);
		socket.send(packetToClient);
		System.out.println("Nuevo usuario conectado: " + clientAddr.getHostName());
	}
	
	private void sendRegisterOK(InetSocketAddress clientAddr, String nick) throws IOException {
		if(nicks.containsKey(nick)) {
			byte[] responseData = DirMessage.buildRegisterFAILResponseMessage();
			DatagramPacket packetToClient = new DatagramPacket(responseData, responseData.length, clientAddr);
			socket.send(packetToClient);
			System.out.println("Usuario " + clientAddr.getHostName() + " se ha intentado registrar como " + nick + " pero el nombre ya esta en uso");
		} else {
			nicks.put(nick, LocalDateTime.now());
			byte[] responseData = DirMessage.buildRegisterOKResponseMessage(nick);
			DatagramPacket packetToClient = new DatagramPacket(responseData, responseData.length, clientAddr);
			socket.send(packetToClient);
			System.out.println("Usuario " + clientAddr.getHostName() + " registrado como " + nick);
		}
	}
	
	private void sendUserList(InetSocketAddress clientAddr) throws IOException {
		HashSet<String> userServers = new HashSet<String>();
		for(String nick : nicks.keySet()) {
			if(servers.containsKey(nick)) {
				userServers.add(nick + " *SERVER*");
			} else {
				userServers.add(nick);
			}
		}
		byte[] responseData = DirMessage.buildGetUserListResponseMessage(userServers);
		DatagramPacket packetToClient = new DatagramPacket(responseData, responseData.length, clientAddr);
		socket.send(packetToClient);
		System.out.println("Lista de usuarios solicitada");
	}

	private void sendRemoveNicknameOK(InetSocketAddress clientAddr, DirMessage mensaje) throws IOException {
		nicks.remove(mensaje.getUserName());
		servers.remove(mensaje.getUserName());
		byte[] responseData = DirMessage.buildRemoveNicknameOKResponseMessage();
		DatagramPacket packetToClient = new DatagramPacket(responseData, responseData.length, clientAddr);
		socket.send(packetToClient);
		System.out.println("Usuario desconectado: " + mensaje.getUserName());
	}
	
	private void sendServeFilesOK(InetSocketAddress clientAddr, DirMessage mensaje) throws IOException {
		if(!nicks.containsKey(mensaje.getUserName()) || mensaje.getFicheros().isEmpty()) {
			byte[] responseData = DirMessage.buildEnviarFicherosFAILResponseMessage();
			DatagramPacket packetToClient = new DatagramPacket(responseData, responseData.length, clientAddr);
			socket.send(packetToClient);
			System.out.println("Ficheros de " + mensaje.getUserName() + " no se han podido guardar");
		} else {
			InetSocketAddress portSocket = new InetSocketAddress(mensaje.getPort());
			servers.put(mensaje.getUserName(), portSocket);
			for (FileInfo fichero : mensaje.getFicheros()) {
				files.put(fichero.fileHash, fichero);
			}
			byte[] responseData = DirMessage.buildEnviarFicherosOKResponseMessage();
			DatagramPacket packetToClient = new DatagramPacket(responseData, responseData.length, clientAddr);
			socket.send(packetToClient);
			System.out.println("Ficheros de " + mensaje.getUserName() + " guardados correctamente, ahora " + mensaje.getUserName() + " actua como servidor");
		}
	}
	
	private void sendRemoveFilesOK(InetSocketAddress clientAddr, DirMessage mensaje) throws IOException {
		servers.remove(mensaje.getUserName());
		for (String hash : mensaje.getHash()) {
			files.remove(hash);
		}
		byte[] responseData = DirMessage.buildBorrarFicherosOKResponseMessage();
		DatagramPacket packetToClient = new DatagramPacket(responseData, responseData.length, clientAddr);
		socket.send(packetToClient);
		System.out.println("Ficheros de " + mensaje.getUserName() + " eliminados, " + mensaje.getUserName() + " ya no actua como servidor");
	}
	
	private void sendFileList(InetSocketAddress clientAddr) throws IOException {
		LinkedList<FileInfo> ficheros = new LinkedList<FileInfo>(files.values());
		byte[] responseData = DirMessage.buildGetFileListResponseMessage(ficheros);
		DatagramPacket packetToClient = new DatagramPacket(responseData, responseData.length, clientAddr);
		socket.send(packetToClient);
		System.out.println("Lista de ficheros solicitada");
	}
	
	private void sendUsername(InetSocketAddress clientAddr, DirMessage mensaje) throws IOException {
		if(servers.containsKey(mensaje.getUserName())) {
			String data = new String(servers.get(mensaje.getUserName()).getHostString() + ":" + servers.get(mensaje.getUserName()).getPort());
			byte[] responseData = DirMessage.buildLookUpUserOKResponseMessage(data);
			DatagramPacket packetToClient = new DatagramPacket(responseData, responseData.length, clientAddr);
			socket.send(packetToClient);
			System.out.println("IP:Puerto de " + mensaje.getUserName() + " solicitados");
		} else {
			byte[] responseData = DirMessage.buildLookUpUserFAILResponseMessage();
			DatagramPacket packetToClient = new DatagramPacket(responseData, responseData.length, clientAddr);
			socket.send(packetToClient);
			System.out.println("No se ha podido encontrar un par IP:Puerto asociado a " + mensaje.getUserName());
		}
	}
}
