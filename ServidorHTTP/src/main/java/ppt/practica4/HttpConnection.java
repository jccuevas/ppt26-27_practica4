package ppt.practica4;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.Socket;
import java.util.logging.Level;
import java.util.logging.Logger;


/**
 * *****************************************************************************
 * Protocolos de Transporte Grado en Ingeniería Telemática Departamento de
 * Ingeniería de Telecomunicación Univerisdad de Jaén
 *
 *******************************************************************************
 * Práctica 4. Implementación de un servidor socket TCP para un protocolo de
 * aplicación estándar en Java Fichero: HttpConnection.java Versión: 2.0 Fecha:
 * 11/2025 Descripción: Clase sencilla de atención al protocolo HTTP/1.1 Autor:
 * Juan Carlos Cuevas Martínez
 *
 *******************************************************************************
 * Alumno 1: Alumno 2:
 * ******************************************************************************
 */
/**
 * Clase que implementa la interfaz Runnable para ser ejecutada en una hebra que
 * gestiones una conexión entrante el un servidor HTTP/1.1 Esta clase solo está
 * previto que implemente el comando GET
 *
 * @author jccuevas
 */
public class HttpConnection implements Runnable {

    //Parámetros globales del servicio
    public static final String DOCUMENT_ROOT = "./www";
    public static final String DEFAULT_DOCUMENT = "/index.html";

    public static final int HTTP_1_1_REQUEST_PARAMETERS = 0;//CAMBIAR
    public static final String CRLF = "\r\n";//Fin de línea

    Socket socket = null;

    public HttpConnection(Socket s) {
        socket = s;
    }

    @Override
    public void run() {
        String path = DEFAULT_DOCUMENT;
        DataOutputStream dos = null;
        try {
            System.out.println("Incoming HTTP connection with " + socket.getInetAddress().toString());
            dos = new DataOutputStream(socket.getOutputStream());

            BufferedReader bis = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            String line = bis.readLine();//Se obtiene la línea de petición/request line
            //METHOD PATH VERSION
            String request_line = line;//Se guarda para mostrarla más tarde
            String host_field = "";//Para guardar la cabecera Host

            if (line != null) {
                System.out.println("Leido[" + line.length() + "]: " + line);

                //Se leen todas las cabeceras hasta la línea en blanco o fin
                //del buffer
                while (!(line = bis.readLine()).equals("") && line != null) {
                    System.out.println("Leido[" + line.length() + "]: " + line);

                    //TAREA 2 Buscamos la cabecera HOST
                    if (line.startsWith("Host:")) {
                        String partes[] = line.split(":");
                        if (partes.length == 2) {
                            System.out.println("Cabecera host: " + partes[1]);
                            host_field = partes[1].trim();
                        }
                    }

                }

                //TAREA 2. Analiazar la línea de petición, MÉTODO SP RUTA SP VERSIÓN
                String requestParts[] = request_line.split(" ");

                /*
                if (requestParts.length != 3) throw new HTTPException400("Parámetros incorrectos");
                 */
                if (requestParts.length == 3) {
                    //if (requestParts.length != 3) throw new HTTPException400("Línea de petición errónea");
                    //TAREA 2. Comprobar versión 
                    //TAREA 2.Extraer el método
                    String method = requestParts[0];//Método
                    String version = requestParts[2];//Versión
                    String contentType = "text/html";

                    if (method.compareToIgnoreCase("get") == 0) {
                        String fileName = "";

                        //TAREA 2. Extraer la ruta y recurso
                        if (requestParts[1].compareToIgnoreCase("/") == 0) {
                            path = DEFAULT_DOCUMENT;
                        } else {
                            path = requestParts[1];
                            if (!path.startsWith("/")) {
                                path = "/" + path;
                            }
                        }

                        fileName = DOCUMENT_ROOT + "/" + host_field + path;
                        System.out.println("Recurso:" + fileName);
                        byte[] data = readFile(fileName);
                        //Pendiente controlar el error con IF o excepción.

                        contentType = getContentType(path);
                        // Esto se debe eliminar solo está para responder al cliente
                        // con una respuesta básica para comprobar conectividad
                        //String msg = "<html><head><meta charset='utf-8'></head><body><p>Práctica 4</p><body></html>" + CRLF;
                        dos.write(("HTTP/1.1 200 OK" + CRLF).getBytes());
                        dos.write(("Connection: close" + CRLF).getBytes());
                        dos.write(("Content-Type: " + contentType + CRLF).getBytes());
                        dos.write(("Content-Length: " + data.length + CRLF).getBytes());
                        dos.write((CRLF).getBytes());
                        dos.write(data);
                        dos.flush();
                    } else {
                        dos.write(("HTTP/1.1 405 Method not allowed" + CRLF).getBytes());
                        dos.write(("Connection: close" + CRLF).getBytes());
                        dos.write((CRLF).getBytes());
                        dos.flush();
                    }
                    //Eliminar hasta aquí
                } else {
                    dos.write(("HTTP/1.1 400 Bad request" + CRLF).getBytes());
                    dos.write(("Connection: close" + CRLF).getBytes());
                    dos.write((CRLF).getBytes());
                    dos.flush();

                }

            }
            /*
            catch (HTTPException400 ex400) {
                dos.write(("HTTP/1.1 400 Bad request" + CRLF).getBytes());
                dos.write(("Connection: close" + CRLF).getBytes());
                dos.write((CRLF).getBytes());
                dos.flush();
            }
             */
        } catch (HTTPException404 ex404) {
            Logger.getLogger(HttpConnection.class.getName()).log(Level.SEVERE, null, ex404);
            try {
                dos.write(("HTTP/1.1 404 Not found" + CRLF).getBytes());
                dos.write(("Connection: close" + CRLF).getBytes());
                dos.write((CRLF).getBytes());
                dos.flush();
            } catch (IOException ex2) {
                Logger.getLogger(HttpConnection.class.getName()).log(Level.SEVERE, null, ex2);
            }
        } catch (IOException ex) {
            Logger.getLogger(HttpConnection.class.getName()).log(Level.SEVERE, null, ex);
        } finally {
            try {
                dos.close();
                socket.close();
            } catch (IOException ex) {
                Logger.getLogger(HttpConnection.class.getName()).log(Level.SEVERE, null, ex);
            }
        }

    }

    private byte[] readFile(String path) throws HTTPException404 {

        FileInputStream fis = null;
        byte[] data;
        try {

            File file = new File(path);
            fis = new FileInputStream(file);
            data = new byte[(int) file.length()];
            fis.read(data);
            return data;
        } catch (FileNotFoundException ex) {
            System.getLogger(HttpConnection.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            throw new HTTPException404("Fichero no existe");
        } catch (IOException ex) {
            System.getLogger(HttpConnection.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            throw new HTTPException404("Error de lectura");
        } finally {
            try {
                fis.close();
            } catch (IOException ex) {
                System.getLogger(HttpConnection.class.getName()).log(System.Logger.Level.ERROR, (String) null, ex);
            }
        }
    }

    public String getContentType(String path) {

        String type = "text/plain";
        path = path.toLowerCase();
        if (path.compareToIgnoreCase("/") == 0 || path.endsWith(".html") || path.endsWith(".htm")) {
            type = "text/html";
        } else if (path.endsWith(",.jpg") || path.endsWith(",.jpeg")) {
            type = "img/jpeg";

        }

        return type;
    }
}

