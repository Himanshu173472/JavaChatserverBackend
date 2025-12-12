import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashSet;
import java.util.Set;

/*
   Main class to start the chat server.
 */
public class ChatServer {

    public static void main(String[] args) {
            // The port the server will listen on.
        int port = 5000;
        new Server(port).startServer();
    }
}

/*
  The Server class handles incoming client connections
  and manages all active chat clients.
 */
class Server {
    private final int port;
    // A set to store all client handlers for broadcasting messages.
    private final Set<ClientHandler> clientHandlers = new HashSet<>();

    public Server(int port) {
        this.port = port;
    }

    public void startServer() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Chat Server started on port " + port);
            // The server runs indefinitely, waiting for new clients.
            while (true) {
                // Accepts a new client connection.
                Socket clientSocket = serverSocket.accept();
                System.out.println("New client connected: " + clientSocket.getInetAddress().getHostAddress());

                // Creates a new handler for the client on a separate thread.
                ClientHandler clientHandler = new ClientHandler(clientSocket, this);
                clientHandlers.add(clientHandler);
                new Thread(clientHandler).start();
            }
        } catch (IOException e) {
            System.err.println("Error starting server on port " + port);
            e.printStackTrace();
        }
    }

    /*
       Sends a message to every connected client except the one who sent it.
     */
    public void broadcastMessage(String message, ClientHandler excludeClient) {
        for (ClientHandler client : clientHandlers) {
            if (client != excludeClient) {
                client.sendMessage(message);
            }
        }
    }

    /*
      Removes a client from the set when they disconnect.
     */
    public void removeClient(ClientHandler clientHandler) {
        clientHandlers.remove(clientHandler);
        System.out.println("Client disconnected. Total clients: " + clientHandlers.size());
    }
}

/*
   The ClientHandler class manages a single client connection.
   It runs on its own thread to listen for and handle messages.
 */
class ClientHandler implements Runnable {
    private final Socket clientSocket;
    private final Server server;
    private PrintWriter out;
    private BufferedReader in;

    public ClientHandler(Socket socket, Server server) {
        this.clientSocket = socket;
        this.server = server;
    }

    public void run() {
        try {
            // Setup input and output streams for communication.
            out = new PrintWriter(clientSocket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

            String message;
            // Continuously read messages from the client.
            while ((message = in.readLine()) != null) {
                System.out.println("Received message: " + message);
                // Broadcast the message to other clients.
                server.broadcastMessage(message, this);
            }
        } catch (IOException e) {
            // This usually happens when a client disconnects unexpectedly.
            System.out.println("Client connection closed.");
        } finally {
            // Clean up resources.
            server.removeClient(this);
            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (clientSocket != null) clientSocket.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /*
      Sends a message to this specific client.
     */
    public void sendMessage(String message) {
        out.println(message);
    }
}