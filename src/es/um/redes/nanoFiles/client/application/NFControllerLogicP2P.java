package es.um.redes.nanoFiles.client.application;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;

import es.um.redes.nanoFiles.client.comm.NFConnector;
import es.um.redes.nanoFiles.server.NFServer;
import es.um.redes.nanoFiles.server.NFServerSimple;
import es.um.redes.nanoFiles.util.FileDigest;

public class NFControllerLogicP2P {
	/**
	 * El servidor de ficheros de este peer
	 */
	private NFServer bgFileServer = null;
	/**
	 * El cliente para conectarse a otros peers
	 */
	NFConnector nfConnector;
	/**
	 * El controlador que permite interactuar con el directorio
	 */
	private NFControllerLogicDir controllerDir;

	protected NFControllerLogicP2P() {
	}

	protected NFControllerLogicP2P(NFControllerLogicDir controller) {
		// Referencia al controlador que gestiona la comunicación con el directorio
		controllerDir = controller;
	}

	/**
	 * Método para ejecutar un servidor de ficheros en primer plano. Debe arrancar
	 * el servidor y darse de alta en el directorio para publicar el puerto en el
	 * que escucha.
	 * 
	 * 
	 * @param port     El puerto en que el servidor creado escuchará conexiones de
	 *                 otros peers
	 * @param nickname El nick de este peer, parar publicar los ficheros al
	 *                 directorio
	 */
	protected void foregroundServeFiles(int port, String nickname) {
		/*
		 * TODO: Las excepciones que puedan lanzarse deben ser capturadas y tratadas en
		 * este método. Si se produce una excepción de entrada/salida (error del que no
		 * es posible recuperarse), se debe informar sin abortar el programa
		 */
		// TODO: Crear objeto servidor NFServerSimple ligado al puerto especificado
		// TODO: Ejecutar servidor en primer plano
		// TODO: Publicar ficheros compartidos al directorio
		try {
			if(bgFileServer==null) {
				if(controllerDir.publishLocalFilesToDirectory(port, nickname)) {
					NFServerSimple serverSimple = new NFServerSimple(port);
					serverSimple.run();
				} else {
					System.out.println("* You must have files than you can share");
				}
			} else {
				System.out.println("* You're already serving files in the background");
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
		controllerDir.removeLocalFilesFromDirectory(nickname);
	}

	/**
	 * Método para ejecutar un servidor de ficheros en segundo plano. Debe arrancar
	 * el servidor y darse de alta en el directorio para publicar el puerto en el
	 * que escucha.
	 * 
	 * @param port     El puerto en que el servidor creado escuchará conexiones de
	 *                 otros peers
	 * @param nickname El nick de este peer, parar publicar los ficheros al
	 *                 directorio
	 */
	protected void backgroundServeFiles(int port, String nickname) {
		/*
		 * TODO: Las excepciones que puedan lanzarse deben ser capturadas y tratadas en
		 * este método. Si se produce una excepción de entrada/salida (error del que no
		 * es posible recuperarse), se debe informar sin abortar el programa
		 */
		// TODO: Comprobar que no existe ya un objeto NFServer previamente creado, en
		// cuyo caso el servidor ya está en marcha
		// TODO: Crear objeto servidor NFServer ligado al puerto especificado
		// TODO: Arrancar un hilo servidor en segundo plano
		// TODO: Publicar ficheros compartidos al directorio
		// TODO: Imprimir mensaje informando de que el servidor está en marcha
		if(bgFileServer==null) {
			try {
				if(controllerDir.publishLocalFilesToDirectory(port, nickname)) {
					bgFileServer = new NFServer(port);
					bgFileServer.startServer();
					System.out.println("* Server is running");
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		} else {
			System.out.println("* You're already serving files in the background");
		}
	}

	/**
	 * Método para establecer una conexión con un peer servidor de ficheros
	 * 
	 * @param nickname El nick del servidor al que conectarse (o su IP:puerto)
	 * @return true si se ha podido establecer la conexión
	 */
	protected boolean browserEnter(String nickname) {
		boolean connected = false;
		/*
		 * TODO: Averiguar si el nickname es en realidad una cadena con IP:puerto, en
		 * cuyo caso no es necesario comunicarse con el directorio.
		 */
		/*
		 * TODO: Crear un objeto NFConnector para establecer la conexión con el peer
		 * servidor de ficheros. Si la conexión se establece con éxito, informar y
		 * devolver verdadero.
		 */
		/*
		 * TODO: Si es un nickname, preguntar al directorio la IP:puerto asociada a
		 * dicho peer servidor. (AMPLIACIÓN)
		 */
		/*
		 * TODO: Comprobar si la respuesta del directorio contiene una IP y puerto
		 * válidos (el peer servidor al que nos queremos conectar ha comunicado
		 * previamente al directorio el puerto en el que escucha). En caso contrario,
		 * informar y devolver falso. (AMPLIACIÓN)
		 */
		if(nickname.contains(":")) {
			int idx = nickname.indexOf(":");
            String ip = nickname.substring(0,idx);
            int puerto = Integer.parseInt(nickname.substring(idx+1));
            InetSocketAddress address = new InetSocketAddress(ip, puerto);
            try {
            	nfConnector = new NFConnector(address);
            	connected = true;
            } catch (IOException e) {
            	connected = false;
            }
		} else {
			InetSocketAddress address = controllerDir.lookupUserInDirectory(nickname);
			if(address!=null) {
				try {
	            	nfConnector = new NFConnector(address);
	            	connected = true;
	            } catch (IOException e) {
	            	connected = false;
	            }
			} else {
				connected = false;
			}
		}
		return connected;
	}

	/**
	 * Método para descargar un fichero del peer servidor de ficheros al que nos
	 * hemos conectador mediante browser Enter
	 * 
	 * @param targetFileHash El hash del fichero a descargar
	 * @param localFileName  El nombre con el que se guardará el fichero descargado
	 */
	protected void browserDownloadFile(String targetFileHash, String localFileName) {
		/*
		 * TODO: Usar el NFConnector creado por browserEnter para descargar el fichero
		 * mediante el método "download". Se debe comprobar si ya existe un fichero con
		 * el mismo nombre en esta máquina, en cuyo caso se informa y no se realiza la
		 * descarga
		 */
		File fichero = new File(localFileName);
		if(fichero.exists()) {
			System.out.println("* El nombre del fichero ya existe en la maquina");
		} else {
			try {
				fichero.createNewFile();
				if(nfConnector.download(targetFileHash, fichero)) {
					System.out.println("El fichero " + fichero.getName() + " ha sido descargado correctamente,"
                            + " su longitud es: " + fichero.length() + " y su filehash es: " 
                            + FileDigest.getChecksumHexString(FileDigest.computeFileChecksum(fichero.getAbsolutePath())));
				} else {
					System.out.println("* No se ha podido descargar el fichero");
					fichero.delete();
				}
			} catch (IOException e) {
				System.out.println("* No se ha podido crear el fichero");
			}
		}
	}

	protected void browserClose() {
		/*
		 * TODO: Cerrar el explorador de ficheros remoto (informar al servidor de que se
		 * va a desconectar)
		 */
		nfConnector.close();
	}

	protected void browserQueryFiles() {
		/*
		 * TODO: Crear un objeto NFConnector y guardarlo el atributo correspondiente
		 * para ser usado por otros métodos de esta clase mientras se está en una sesión
		 * del explorador de ficheros remoto.
		 * 
		 */
	}
}
