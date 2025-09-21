package es.um.redes.nanoFiles.message;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;

import es.um.redes.nanoFiles.client.application.NanoFiles;

/**
 * Clase que modela los mensajes del protocolo de comunicación entre pares para
 * implementar el explorador de ficheros remoto (servidor de ficheros). Estos
 * mensajes son intercambiados entre las clases NFServerComm y NFConnector, y se
 * codifican como texto en formato "campo:valor".
 * 
 * @author rtitos
 *
 */
public class PeerMessage {
	private static final char DELIMITER = ':'; // Define el delimitador
	private static final char END_LINE = '\n'; // Define el carácter de fin de línea
	private static final int PACKET_MAX_LENGTH = 32768;

	/**
	 * Nombre del campo que define el tipo de mensaje (primera línea)
	 */
	private static final String FIELDNAME_OPERATION = "operation";
	/*
	 * TODO: Definir de manera simbólica los nombres de todos los campos que pueden
	 * aparecer en los mensajes de este protocolo (formato campo:valor)
	 */
	private static final String FIELDNAME_FILEHASH = "filehash";
	private static final String FIELDNAME_IDX = "index";
	private static final String FIELDNAME_PARTES = "partes";
	private static final String FIELDNAME_DATA = "data";
	/**
	 * Tipo del mensaje, de entre los tipos definidos en PeerMessageOps.
	 */
	private String operation;
	/*
	 * TODO: Crear un atributo correspondiente a cada uno de los campos de los
	 * diferentes mensajes de este protocolo.
	 */
	private String hash;
	private String idx;
	private String partes;
	private byte[] data;
	/*
	 * TODO: Crear diferentes constructores adecuados para construir mensajes de
	 * diferentes tipos con sus correspondientes argumentos (campos del mensaje)
	 */
	public PeerMessage(String operation, String idx, String partes, byte[] data, String hash) {
		this.operation = operation;
		this.idx = idx;
		this.partes = partes;
		this.data = data;
		this.hash = hash;
	}
	
	public PeerMessage(String operation, String hash, String idx) {
		this.operation = operation;
		this.hash = hash;
		this.idx = idx;
	}
	
	public PeerMessage(String operation) {
		this.operation = operation;
	}
	
	public PeerMessage(String operation, String idx, String partes, String hash) {
		this.operation = operation;
		this.idx = idx;
		this.partes = partes;
		this.hash = hash;
	}
	
	public PeerMessage(String operation, String idx, String partes, byte[] data) {
		this.operation = operation;
		this.idx = idx;
		this.partes = partes;
		this.data = data;
	}

	public String getOperation() {
		return operation;
	}
	
	public String getHash() {
		return hash;
	}
	
	public String getIdx() {
		return idx;
	}
	
	public String getPartes() {
		return partes;
	}
	
	public byte[] getData() {
		return data;
	}

	/**
	 * Método que convierte un mensaje codificado como una cadena de caracteres, a
	 * un objeto de la clase PeerMessage, en el cual los atributos correspondientes
	 * han sido establecidos con el valor de los campos del mensaje.
	 * 
	 * @param message El mensaje recibido por el socket, como cadena de caracteres
	 * @return Un objeto PeerMessage que modela el mensaje recibido (tipo, valores,
	 *         etc.)
	 * @throws IOException 
	 */
	public static PeerMessage fromString(String message) throws IOException {
		/*
		 * TODO: Usar un bucle para parsear el mensaje línea a línea, extrayendo para
		 * cada línea el nombre del campo y el valor, usando el delimitador DELIMITER, y
		 * guardarlo en variables locales.
		 */
		BufferedReader reader = new BufferedReader(new StringReader(message));
		HashMap<String,String> mensajeLinea = new HashMap<String,String>();
		String line = "";
		do {
			try {
				line = reader.readLine();
			} catch (IOException e) {
				e.printStackTrace();
			}
			if(!line.equals("")) {
				int idx = line.indexOf(DELIMITER); //Posición del delimitador
				String field = line.substring(0, idx).toLowerCase(); //a minúsculas
				String value = line.substring(idx+1).trim(); //trim() borra espacios
				if (field.equals(FIELDNAME_DATA)) {
					byte[] fileData = java.util.Base64.getDecoder().decode(value);
					value = new String(fileData);
				}
				mensajeLinea.put(field, value);
			}
		} while(!line.equals(""));
		/*
		 * TODO: En función del tipo del mensaje, llamar a uno u otro constructor con
		 * los argumentos apropiados, para establecer los atributos correpondiente, y
		 * devolver el objeto creado. Se debe detectar que sólo aparezcan los campos
		 * esperados para cada tipo de mensaje.
		 */
		switch (mensajeLinea.get(FIELDNAME_OPERATION)) {
		case PeerMessageOps.OP_DOWNLOAD:
			String hash = mensajeLinea.get(FIELDNAME_FILEHASH);
			String ruta = NanoFiles.db.lookupFilePath(hash);
			if(ruta==null) {
				return new PeerMessage(PeerMessageOps.OP_FILE_NOT_FOUND);
			} else {
				File fichero = new File(ruta);
				long tamanoFichero = fichero.length();
				int partes = (int) Math.ceil((double) tamanoFichero/(double) PACKET_MAX_LENGTH);
				int idx = Integer.parseInt(mensajeLinea.get(FIELDNAME_IDX));
				FileInputStream fis = new FileInputStream(fichero);
				long bytesRestantes = fichero.length() - (idx * PACKET_MAX_LENGTH);
                int bytesLeer = (int) Math.min(bytesRestantes, PACKET_MAX_LENGTH);
                byte[] data = new byte[bytesLeer];
                fis.skip(idx * PACKET_MAX_LENGTH);
                fis.read(data);
                fis.close();
                return new PeerMessage(PeerMessageOps.OP_FILE_FOUND, String.valueOf(idx), String.valueOf(partes), data, hash);
			}
		case PeerMessageOps.OP_CLOSE:
			PeerMessage pClose = new PeerMessage(PeerMessageOps.OP_CLOSE);
			return pClose;
		case PeerMessageOps.OP_QUERYFILES:
			PeerMessage pQueryfiles = new PeerMessage(PeerMessageOps.OP_QUERYFILES);
			return pQueryfiles;
		case PeerMessageOps.OP_FILE_FOUND:
			PeerMessage pFF = new PeerMessage(PeerMessageOps.OP_FILE_FOUND, mensajeLinea.get(FIELDNAME_IDX), mensajeLinea.get(FIELDNAME_PARTES), mensajeLinea.get(FIELDNAME_DATA).getBytes());
			return pFF;
		case PeerMessageOps.OP_FILE_NOT_FOUND:
			PeerMessage pFNF = new PeerMessage(PeerMessageOps.OP_FILE_NOT_FOUND);
			return pFNF;
		}
		return null;
	}

	/**
	 * Método que devuelve una cadena de caracteres con la codificación del mensaje
	 * según el formato campo:valor, a partir del tipo y los valores almacenados en
	 * los atributos.
	 * 
	 * @return La cadena de caracteres con el mensaje a enviar por el socket.
	 */
	public String toEncodedString() {
		/*
		 * TODO: En función del tipo de mensaje, crear una cadena con el tipo y
		 * concatenar el resto de campos necesarios usando los valores de los atributos
		 * del objeto.
		 */
		StringBuffer sb = new StringBuffer();
		byte[] fileData;
		String str;
		switch (this.operation) {
		case PeerMessageOps.OP_DOWNLOAD:
			str = this.operation;
			sb.append(FIELDNAME_OPERATION + DELIMITER + str + END_LINE);
			
			str = this.hash;
			sb.append(FIELDNAME_FILEHASH + DELIMITER + str + END_LINE);
			
			str = this.idx;
			sb.append(FIELDNAME_IDX + DELIMITER + str + END_LINE);
			
			sb.append(END_LINE);
			break;
		case PeerMessageOps.OP_CLOSE:
			str = this.operation;
			sb.append(FIELDNAME_OPERATION + DELIMITER + str + END_LINE);
			sb.append(END_LINE);
			break;
		case PeerMessageOps.OP_QUERYFILES:
			str = operation;
			sb.append(FIELDNAME_OPERATION + DELIMITER + str + END_LINE);
			sb.append(END_LINE);
			break;
		case PeerMessageOps.OP_FILE_NOT_FOUND:
			str = this.operation;
			sb.append(FIELDNAME_OPERATION + DELIMITER + str + END_LINE);
			sb.append(END_LINE);
			break;
		case PeerMessageOps.OP_FILE_FOUND:
			str = operation;
			sb.append(FIELDNAME_OPERATION + DELIMITER + str + END_LINE);
			
			str = this.idx;
			sb.append(FIELDNAME_IDX + DELIMITER + str + END_LINE);
			
			str = this.partes;
			sb.append(FIELDNAME_PARTES + DELIMITER + str + END_LINE);
			
			fileData = new String(this.data).getBytes();
			str = java.util.Base64.getEncoder().encodeToString(fileData);
			sb.append(FIELDNAME_DATA + DELIMITER + str + END_LINE);
			
			str = this.hash;
			sb.append(FIELDNAME_FILEHASH + DELIMITER + str + END_LINE);
			
			sb.append(END_LINE);
			break;
		}
		return sb.toString();
	}
}
