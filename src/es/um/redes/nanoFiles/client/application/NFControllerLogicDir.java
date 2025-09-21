package es.um.redes.nanoFiles.client.application;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.LinkedList;

import es.um.redes.nanoFiles.directory.connector.DirectoryConnector;
import es.um.redes.nanoFiles.util.FileInfo;

public class NFControllerLogicDir {
	// Conector para enviar y recibir mensajes del directorio
	private DirectoryConnector directoryConnector;

	/**
	 * Método para conectar con el directorio y obtener el número de peers que están
	 * sirviendo ficheros
	 * 
	 * @param directoryHostname el nombre de host/IP en el que se está ejecutando el
	 *                          directorio
	 * @return true si se ha conseguido contactar con el directorio. 
	 */
	boolean logIntoDirectory(String directoryHostname) {
		/*
		 * TODO: Debe crear un objeto DirectoryConnector a partir del parámetro
		 * directoryHostname y guardarlo en el atributo correspondiente. A continuación,
		 * utilizarlo para comunicarse con el directorio y realizar tratar de realizar
		 * el "login", informar por pantalla del éxito/fracaso y devolver dicho valor
		 */
		int result = -1;
		try {
			directoryConnector = new DirectoryConnector(directoryHostname);
			result = directoryConnector.logIntoDirectory();
			//mensajeVuelta = directoryConnector.sendAndReceiveDatagrams(mensajeIda);
		} catch (IOException e) {
			e.printStackTrace();
		}
		if(result!=-1) {
			System.out.println("Numero de usuarios sirviendo ficheros: " + result);
			return true;
		} else {
			System.out.println("LOGIN FAIL");
			return false;
		}
	}

	/**
	 * Método para registrar el nick del usuario en el directorio
	 * 
	 * @param nickname el nombre de usuario a registrar
	 * @return true si el nick es válido (no contiene ":") y se ha registrado
	 *         nickname correctamente con el directorio (no estaba duplicado), falso
	 *         en caso contrario.
	 */
	boolean registerNickInDirectory(String nickname) {
		/*
		 * TODO: Registrar un nick. Comunicarse con el directorio (a través del
		 * directoryConnector) para solicitar registrar un nick. Debe informar por
		 * pantalla si el registro fue exitoso o fallido, y devolver dicho valor
		 * booleano. Se debe comprobar antes que el nick no contiene el carácter ':'.
		 */
		if(nickname.contains(":")) {
			System.out.println("El nombre de usuario no puede contener el caracter ':'.");
			return false;
		}
		boolean result = false;
		result = directoryConnector.registerNickname(nickname);
		if(result) {
			System.out.println("REGISTER COMPLETADO");
			return true;
		} else {
			System.out.println("REGISTER FAIL");
			return false;
		}
	}

	/**
	 * Método para obtener de entre los peer servidores registrados en el directorio
	 * la IP:puerto del peer con el nick especificado
	 * 
	 * @param nickname el nick del peer por cuya IP:puerto se pregunta
	 * @return La dirección de socket del peer identificado por dich nick, o null si
	 *         no se encuentra ningún peer con ese nick.
	 */
	InetSocketAddress lookupUserInDirectory(String nickname) {
		/*
		 * TODO: Obtener IP:puerto asociada a nickname. Comunicarse con el directorio (a
		 * través del directoryConnector) para preguntar la dirección de socket en la
		 * que el peer con 'nickname' está sirviendo ficheros. Si no se obtiene una
		 * respuesta con IP:puerto válidos, se debe devolver null.
		 */
		String cadena = directoryConnector.encuentraUsuario(nickname);
		if(cadena!=null) {
			int idx = cadena.indexOf(":");
	        String ip = cadena.substring(0,idx);
	        int puerto = Integer.parseInt(cadena.substring(idx+1));
	        InetSocketAddress peerAddr = new InetSocketAddress(ip, puerto);
	        return peerAddr;
		} else {
			return null;
		}
	}

	/**
	 * Método para publicar la lista de ficheros que este peer está compartiendo.
	 * 
	 * @param port     El puerto en el que este peer escucha solicitudes de conexión
	 *                 de otros peers.
	 * @param nickname El nick de este peer, que será asociado a lista de ficheros y
	 *                 su IP:port
	 */
	boolean publishLocalFilesToDirectory(int port, String nickname) {
		/*
		 * TODO: Enviar la lista de ficheros servidos. Comunicarse con el directorio (a
		 * través del directoryConnector) para enviar la lista de ficheros servidos por
		 * este peer con nick 'nickname' en el puerto 'port'. Los ficheros de la carpeta
		 * local compartida están disponibles en NanoFiles.db).
		 */
		boolean exito = false;
		FileInfo[] ficheros = NanoFiles.db.getFiles();
		if(ficheros.length==0) {
			return exito;
		}
		exito = directoryConnector.enviarFicheros(port, nickname, ficheros);
		return exito;
	}
	
	void removeLocalFilesFromDirectory(String nickname) {
		FileInfo[] ficheros = NanoFiles.db.getFiles();
		if(!directoryConnector.borrarFicheros(nickname, ficheros)) {
			System.out.println("* The files could not be deleted");
		}
	}

	/**
	 * Método para obtener y mostrar la lista de nicks registrados en el directorio
	 */
	void getUserListFromDirectory() {
		/*
		 * TODO: Obtener la lista de usuarios registrados. Comunicarse con el directorio
		 * (a través del directoryConnector) para obtener la lista de nicks registrados
		 * e imprimirla por pantalla.
		 */
		byte data[] = directoryConnector.getUserList();
		if(data!=null) {
			String userlist = new String(data);
			System.out.println(userlist);
		} else {
			System.out.println("* UserList Fail");
		}
	}

	/**
	 * Método para obtener y mostrar la lista de ficheros que los peer servidores
	 * han publicado al directorio
	 */
	void getFileListFromDirectory() {
		/*
		 * TODO: Obtener la lista de ficheros servidos. Comunicarse con el directorio (a
		 * través del directoryConnector) para obtener la lista de ficheros e imprimirla
		 * por pantalla.
		 */
		LinkedList<FileInfo> ficheros = directoryConnector.getFileList();
		if(ficheros==null) {
			System.out.println("* There is no uploaded file");
		} else {
			for(FileInfo fichero : ficheros) {
				System.out.println("========================================================================\n" +
									"* Name: " + fichero.fileName +
									"\n* Size: " + fichero.fileSize +
									"\n* Hash: " + fichero.fileHash);
			}
			System.out.println("========================================================================");
		}
	}

	/**
	 * Método para desconectarse del directorio (cerrar sesión) 
	 */
	public void logout(String nickname) {
		/*
		 * TODO: Dar de baja el nickname. Al salir del programa, se debe dar de baja el
		 * nick registrado con el directorio y cerrar el socket usado por el
		 * directoryConnector.
		 */
		if(directoryConnector!=null) {
			if(directoryConnector.quitDirectory(nickname)) {
				directoryConnector = null;
				System.out.println("* Logout done");
			} else {
				System.out.println("* Logout not done");
			}
		} else {
			System.out.println("* Logout not done");
		}
	}
	
	public void quit(String nickname) {
		if(directoryConnector!=null) {
			directoryConnector.quitDirectory(nickname);
		}
		System.out.println("* Quit done");
	}
}
