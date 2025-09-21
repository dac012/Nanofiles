package es.um.redes.nanoFiles.directory.message;

import java.nio.ByteBuffer;
import java.util.LinkedList;
import java.util.Set;

import es.um.redes.nanoFiles.util.FileInfo;


public class DirMessage {

	public static final int PACKET_MAX_SIZE = 65536;

	public static final byte OPCODE_SIZE_BYTES = 1;

	private byte opcode;

	private String userName;
	
	private int port;
	
	private LinkedList<FileInfo> ficheros;
	
	private LinkedList<String> hash;

	public DirMessage(byte operation) {
		assert (operation == DirMessageOps.OPCODE_LOGIN);
		opcode = operation;
	}


	/*
	 * TODO: Añadir atributos y crear otros constructores específicos para crear
	 * mensajes con otros tipos de datos
	 * 
	 */
	public DirMessage(byte operation, String nick) {
		assert (opcode == DirMessageOps.OPCODE_REGISTER_USERNAME);
		/*
		 * TODO: Añadir al aserto el resto de opcodes de mensajes con los mismos campos
		 * (utilizan el mismo constructor)
		 */
		opcode = operation;
		userName = nick;
	}
	
	public DirMessage(byte operation, String nick, int port, LinkedList<FileInfo> ficheros) {
		assert (opcode == DirMessageOps.OPCODE_FILELIST);
		opcode = operation;
		userName = nick;
		this.port = port;
		this.ficheros = ficheros;
	}
	
	public DirMessage(byte operation, String nick, LinkedList<String> hash) {
		opcode = operation;
		userName = nick;
		this.hash = hash;
	}
	
	/**
	 * Método para obtener el tipo de mensaje (opcode)
	 * @return
	 */
	public byte getOpcode() {
		return opcode;
	}

	public String getUserName() {
		if (userName == null) {
			System.err.println(
					"PANIC: DirMessage.getUserName called but 'userName' field is not defined for messages of type "
							+ DirMessageOps.opcodeToOperation(opcode));
			System.exit(-1);
		}
		return userName;
	}
	
	public int getPort() {
		return port;
	}
	
	public LinkedList<FileInfo> getFicheros() {
		return new LinkedList<FileInfo>(ficheros);
	}
	
	public LinkedList<String> getHash() {
		return new LinkedList<String>(hash);
	}


	/**
	 * Método de clase para parsear los campos de un mensaje y construir el objeto
	 * DirMessage que contiene los datos del mensaje recibido
	 * 
	 * @param data El
	 * @return
	 */
	public static DirMessage buildMessageFromReceivedData(byte[] data) {
		/*
		 * TODO: En función del tipo de mensaje, parsear el resto de campos para extraer
		 * los valores y llamar al constructor para crear un objeto DirMessage que
		 * contenga en sus atributos toda la información del mensaje
		 */
		ByteBuffer bb = ByteBuffer.wrap(data);
		byte opcode = bb.get();
		if(opcode==DirMessageOps.OPCODE_LOGIN || opcode==DirMessageOps.OPCODE_GETUSERS || opcode==DirMessageOps.OPCODE_GETFILES) {
			DirMessage d = new DirMessage(opcode);
			return d;
		} else if(opcode==DirMessageOps.OPCODE_REGISTER_USERNAME || opcode==DirMessageOps.OPCODE_REMOVE_NICKNAME || opcode==DirMessageOps.OPCODE_LOOKUP_USERNAME) {
			int longitud = bb.getInt();
			byte[] datos = new byte[longitud];
			bb.get(datos);
			String cadena = new String(datos);
			DirMessage d = new DirMessage(opcode, cadena);
			return d;
		} else if(opcode==DirMessageOps.OPCODE_SERVE_FILES) {
			int port = bb.getInt();
			int longitudNombre = bb.getInt();
			byte[] bytesNombre = new byte[longitudNombre];
			bb.get(bytesNombre);
			String nombre = new String(bytesNombre);
			int nFicheros = bb.getInt();
			LinkedList<FileInfo> ficheros = new LinkedList<FileInfo>();
			for (int i=0; i<nFicheros; i++) {
				int longitudFileHash = bb.getInt();
				byte[] bytesFileHash = new byte[longitudFileHash];
				bb.get(bytesFileHash);
				String fileHash = new String(bytesFileHash);
				int longitudFileNombre = bb.getInt();
				byte[] bytesFileNombre = new byte[longitudFileNombre];
				bb.get(bytesFileNombre);
				String fileNombre = new String(bytesFileNombre);
				long tamanoFichero = bb.getLong();
				FileInfo fichero = new FileInfo(fileHash, fileNombre, tamanoFichero, "");
				ficheros.add(fichero);
			}
			DirMessage d = new DirMessage(opcode, nombre, port, ficheros);
			return d;
		} else if(opcode==DirMessageOps.OPCODE_REMOVE_FILES) {
			int longitudNombre = bb.getInt();
			byte[] bytesNombre = new byte[longitudNombre];
			bb.get(bytesNombre);
			String nombre = new String(bytesNombre);
			int nFicheros = bb.getInt();
			LinkedList<String> hash = new LinkedList<String>();
			for (int i=0; i<nFicheros; i++) {
				int longitudFileHash = bb.getInt();
				byte[] bytesFileHash = new byte[longitudFileHash];
				bb.get(bytesFileHash);
				String fileHash = new String(bytesFileHash);
				hash.add(fileHash);
			}
			DirMessage d = new DirMessage(opcode, nombre, hash);
			return d;
		}
		return null;
	}

	/**
	 * Método para construir una solicitud de ingreso en el directorio
	 * 
	 * @return El array de bytes con el mensaje de solicitud de login
	 */
	public static byte[] buildLoginRequestMessage() {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES);
		bb.put(DirMessageOps.OPCODE_LOGIN);
		return bb.array();
	}

	/**
	 * Método para construir una respuesta al ingreso del peer en el directorio
	 * 
	 * @param numServers El número de peer registrados como servidor en el
	 *                   directorio
	 * @return El array de bytes con el mensaje de solicitud de login
	 */
	public static byte[] buildLoginOKResponseMessage(int numServers) {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES + Integer.BYTES);
		bb.put(DirMessageOps.OPCODE_LOGIN_OK);
		bb.putInt(numServers);
		return bb.array();
	}

	/**
	 * Método que procesa la respuesta a una solicitud de login
	 * 
	 * @param data El mensaje de respuesta recibido del directorio
	 * @return El número de peer servidores registrados en el directorio en el
	 *         momento del login, o -1 si el login en el servidor ha fallado
	 */
	public static int processLoginResponse(byte[] data) {
		ByteBuffer buf = ByteBuffer.wrap(data);
		byte opcode = buf.get();
		if (opcode == DirMessageOps.OPCODE_LOGIN_OK) {
			return buf.getInt(); // Return number of available file servers
		} else {
			return -1;
		}
	}

	/*
	 * TODO: Crear métodos buildXXXXRequestMessage/buildXXXXResponseMessage para
	 * construir mensajes de petición/respuesta
	 */
	// public static byte[] buildXXXXXXXResponseMessage(byte[] responseData)
	
	/*
	 * TODO: Crear métodos processXXXXRequestMessage/processXXXXResponseMessage para
	 * parsear el mensaje recibido y devolver un objeto según el tipo de dato que
	 * contiene, o boolean si es únicamente éxito fracaso.
	 */
	// public static boolean processXXXXXXXResponseMessage(byte[] responseData)
	
	public static byte[] buildRegisterRequestMessage(String nick) {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES + Integer.BYTES + nick.length());
		bb.put(DirMessageOps.OPCODE_REGISTER_USERNAME);
		bb.putInt(nick.length());
		bb.put(nick.getBytes());
		return bb.array();
	}
	
	public static byte[] buildRegisterOKResponseMessage(String nick) {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES + Integer.BYTES + nick.length());
		bb.put(DirMessageOps.OPCODE_REGISTER_USERNAME_OK);
		bb.putInt(nick.length());
		bb.put(nick.getBytes());
		return bb.array();
	}
	
	public static byte[] buildRegisterFAILResponseMessage() {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES);
		bb.put(DirMessageOps.OPCODE_REGISTER_USERNAME_FAIL);
		return bb.array();
	}
	
	public static boolean processRegisterResponseMessage(byte[] data) {
		ByteBuffer bb = ByteBuffer.wrap(data);
		byte opcode = bb.get();
		if (opcode == DirMessageOps.OPCODE_REGISTER_USERNAME_OK) {
			return true;
		} else {
			return false;
		}
	}
	
	public static byte[] buildGetUserListRequestMessage() {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES);
		bb.put(DirMessageOps.OPCODE_GETUSERS);
		return bb.array();
	}
	
	public static byte[] buildGetUserListResponseMessage(Set<String> userlist) {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES + Integer.BYTES + userlist.toString().length());
		bb.put(DirMessageOps.OPCODE_USERLIST);
		bb.putInt(userlist.toString().length());
		bb.put(userlist.toString().getBytes());
		return bb.array();
	}
	
	public static byte[] processGetUserListResponseMessage(byte[] data) {
		ByteBuffer bb = ByteBuffer.wrap(data);
		byte opcode = bb.get();
		if(opcode == DirMessageOps.OPCODE_USERLIST) {
			int longitud = bb.getInt();
			byte userlist[] = new byte[longitud];
			bb.get(userlist);
			return userlist;
		} else {
			return null;
		}
	}
	
	public static byte[] buildRemoveNicknameRequestMessage(String nickname) {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES + Integer.BYTES + nickname.length());
		bb.put(DirMessageOps.OPCODE_REMOVE_NICKNAME);
		bb.putInt(nickname.length());
		bb.put(nickname.getBytes());
		return bb.array();
	}
	
	public static byte[] buildRemoveNicknameOKResponseMessage() {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES);
		bb.put(DirMessageOps.OPCODE_REMOVE_NICKNAME_OK);
		return bb.array();
	}
	
	public static boolean processRemoveNicknameResponseMessage(byte[] data) {
		ByteBuffer bb = ByteBuffer.wrap(data);
		byte opcode = bb.get();
		if(opcode == DirMessageOps.OPCODE_REMOVE_NICKNAME_OK) {
			return true;
		} else {
			return false;
		}
	}
	
	public static byte[] buildEnviarFicherosRequestMessage(int port, String nickname, FileInfo[] ficheros) {
		byte[] datosNick = nickname.getBytes();
        int longitudNick = datosNick.length;
        int longitudFilesHash = 0;
        int bytesLongitudFilesHash = 0; 
        int longitudFilesName = 0; 
        int bytesLongitudFilesName = 0;
        int longitudFichero = 0; 
        for(FileInfo file : ficheros) {
            byte[] data = file.fileHash.getBytes(); 
            bytesLongitudFilesHash = bytesLongitudFilesHash + data.length;
            longitudFilesHash = longitudFilesHash + Integer.BYTES;
            data = file.fileName.getBytes();
            bytesLongitudFilesName = bytesLongitudFilesName + data.length;
            longitudFilesName = longitudFilesName + Integer.BYTES;
            longitudFichero = longitudFichero + Long.BYTES; 
        }
        ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES + Integer.BYTES + Integer.BYTES +
                longitudNick + Integer.BYTES + bytesLongitudFilesHash + longitudFilesHash + bytesLongitudFilesName 
                + longitudFilesName + longitudFichero); 


        bb.put(DirMessageOps.OPCODE_SERVE_FILES); 
        bb.putInt(port);
        bb.putInt(longitudNick); 
        bb.put(datosNick);
        bb.putInt(ficheros.length); 

        for(FileInfo file : ficheros) {
            byte[] data = file.fileHash.getBytes(); 
            int longitudData = data.length; 
            bb.putInt(longitudData); 
            bb.put(data);
            data = file.fileName.getBytes();
            longitudData = data.length;
            bb.putInt(longitudData);
            bb.put(data);
            bb.putLong(file.fileSize); 
        }

        return bb.array();
	}
	
	public static byte[] buildEnviarFicherosOKResponseMessage() {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES);
		bb.put(DirMessageOps.OPCODE_SERVE_FILES_OK);
		return bb.array();
	}
	
	public static byte[] buildEnviarFicherosFAILResponseMessage() {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES);
		bb.put(DirMessageOps.OPCODE_SERVE_FILES_FAIL);
		return bb.array();
	}
	
	public static boolean processEnviarFicherosResponseMessage(byte[] data) {
		ByteBuffer bb = ByteBuffer.wrap(data);
		byte opcode = bb.get();
		if (opcode == DirMessageOps.OPCODE_SERVE_FILES_OK) {
			return true;
		} else {
			return false;
		}
	}
	
	public static byte[] buildBorrarFicherosRequestMessage(String nickname, FileInfo[] ficheros) {
		byte[] datosNick = nickname.getBytes();
        int longitudNick = datosNick.length;
        int longitudFilesHash = 0;
        int bytesLongitudFilesHash = 0;
        for(FileInfo file : ficheros) {
            byte[] data = file.fileHash.getBytes(); 
            bytesLongitudFilesHash += data.length;
            longitudFilesHash += Integer.BYTES;
        }
        ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES + Integer.BYTES +
                longitudNick + Integer.BYTES + bytesLongitudFilesHash + longitudFilesHash); 

        bb.put(DirMessageOps.OPCODE_REMOVE_FILES);
        bb.putInt(longitudNick); 
        bb.put(datosNick);
        bb.putInt(ficheros.length); 

        for(FileInfo file : ficheros) {
            byte[] data = file.fileHash.getBytes(); 
            int longitudData = data.length; 
            bb.putInt(longitudData); 
            bb.put(data);
        }

        return bb.array();
	}
	
	public static byte[] buildBorrarFicherosOKResponseMessage() {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES);
		bb.put(DirMessageOps.OPCODE_REMOVE_FILES_OK);
		return bb.array();
	}
	
	public static boolean processBorrarFicherosResponseMessage(byte[] data) {
		ByteBuffer bb = ByteBuffer.wrap(data);
		byte opcode = bb.get();
		if (opcode == DirMessageOps.OPCODE_REMOVE_FILES_OK) {
			return true;
		} else {
			return false;
		}
	}
	
	public static byte[] buildGetFileListRequestMessage() {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES);
		bb.put(DirMessageOps.OPCODE_GETFILES);
		return bb.array();
	}
	
	public static byte[] buildGetFileListResponseMessage(LinkedList<FileInfo> ficheros) {
		if(ficheros.size()==0) {
			ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES);
			bb.put(DirMessageOps.OPCODE_FILELIST_FAIL);
			return bb.array();
		} else {
			int longitudFilesHash = 0;
	        int bytesLongitudFilesHash = 0; 
	        int longitudFilesName = 0; 
	        int bytesLongitudFilesName = 0;
	        int longitudFichero = 0; 
	        for(FileInfo file : ficheros) {
	            byte[] data = file.fileHash.getBytes(); 
	            bytesLongitudFilesHash = bytesLongitudFilesHash + data.length;
	            longitudFilesHash = longitudFilesHash + Integer.BYTES;
	            data = file.fileName.getBytes();
	            bytesLongitudFilesName = bytesLongitudFilesName + data.length;
	            longitudFilesName = longitudFilesName + Integer.BYTES;
	            longitudFichero = longitudFichero + Long.BYTES; 
	        }
			ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES + Integer.BYTES + bytesLongitudFilesHash + 
					longitudFilesHash + bytesLongitudFilesName + longitudFilesName + longitudFichero);
			bb.put(DirMessageOps.OPCODE_FILELIST);
	        bb.putInt(ficheros.size()); 
	        for(FileInfo file : ficheros) {
	            byte[] data = file.fileHash.getBytes(); 
	            int longitudData = data.length; 
	            bb.putInt(longitudData); 
	            bb.put(data);
	            data = file.fileName.getBytes();
	            longitudData = data.length;
	            bb.putInt(longitudData);
	            bb.put(data);
	            bb.putLong(file.fileSize); 
	        }
	        return bb.array();
		}
	}
		
	public static LinkedList<FileInfo> processGetFileListResponseMessage(byte[] data) {
		ByteBuffer bb = ByteBuffer.wrap(data);
		byte opcode = bb.get();
		if(opcode == DirMessageOps.OPCODE_FILELIST) {
			LinkedList<FileInfo> ficheros = new LinkedList<FileInfo>();
			int nFicheros = bb.getInt();
			for(int i=0; i<nFicheros; i++) {
				int hashLongitud = bb.getInt();
				byte[] bytesHash = new byte[hashLongitud];
				bb.get(bytesHash);
				String hash = new String(bytesHash);
				int nombreLongitud = bb.getInt();
				byte[] bytesNombre = new byte[nombreLongitud];
				bb.get(bytesNombre);
				String nombre = new String(bytesNombre);
				long size = bb.getLong();
				FileInfo fichero = new FileInfo(hash, nombre, size, "");
				ficheros.add(fichero);
			}
			return ficheros;
		} else {
			return null;
		}
	}
	
	public static byte[] buildLookUpUserRequestMessage(String nickname) {
		byte[] datosNick = nickname.getBytes();
        int longitudNick = datosNick.length;
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES + Integer.BYTES + longitudNick);
		bb.put(DirMessageOps.OPCODE_LOOKUP_USERNAME);
		bb.putInt(longitudNick);
		bb.put(datosNick);
		return bb.array();
	}
	
	public static byte[] buildLookUpUserOKResponseMessage(String data) {
		byte[] datos = data.getBytes();
		int longitudDatos = datos.length;
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES + Integer.BYTES + longitudDatos);
		bb.put(DirMessageOps.OPCODE_LOOKUP_USERNAME_FOUND);
		bb.putInt(longitudDatos);
		bb.put(datos);
		return bb.array();
	}
	
	public static byte[] buildLookUpUserFAILResponseMessage() {
		ByteBuffer bb = ByteBuffer.allocate(DirMessage.OPCODE_SIZE_BYTES);
		bb.put(DirMessageOps.OPCODE_LOOKUP_USERNAME_NOTFOUND);
		return bb.array();
	}
	
	public static String processLookUpUserResponseMessage(byte[] data) {
		ByteBuffer bb = ByteBuffer.wrap(data);
		byte opcode = bb.get();
		if(opcode==DirMessageOps.OPCODE_LOOKUP_USERNAME_FOUND) {
			int longitudDatos = bb.getInt();
			byte[] bytesDatos = new byte[longitudDatos];
			bb.get(bytesDatos);
			String datos = new String(bytesDatos);
			return datos;
		} else {
			return null;
		}
	}
}
