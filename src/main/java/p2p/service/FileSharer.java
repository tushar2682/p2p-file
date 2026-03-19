package p2p.service;

import p2p.utils.UploadUtils;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.channels.WritableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FileSharer {

    private final ConcurrentHashMap<Integer, String> availableFiles;
    private final ConcurrentHashMap<Integer, ServerSocket> activeServers;
    private final ExecutorService clientThreadPool;

    public FileSharer() {
        this.availableFiles = new ConcurrentHashMap<>();
        this.activeServers = new ConcurrentHashMap<>();
        // Use a cached thread pool to handle concurrent client downloads optimally
        this.clientThreadPool = Executors.newCachedThreadPool();
    }

    public int offerFile(String filePath) {
        int port;
        while (true) {
            port = UploadUtils.generateCode();
            if (!availableFiles.containsKey(port)) {
                try {
                    java.net.InetAddress bindAddress = java.net.InetAddress.getByName("127.0.0.1");
                    ServerSocket serverSocket = new ServerSocket(port, 50, bindAddress);
                    activeServers.put(port, serverSocket);
                    availableFiles.put(port, filePath);
                    return port;
                } catch (IOException e) {
                    // Port is likely already in use by another process. Try again.
                }
            }
        }
    }

    public void startFileServer(int port) {
        String filePath = availableFiles.get(port);
        if (filePath == null) {
            System.err.println("No file associated with port: " + port);
            return;
        }

        ServerSocket serverSocket = activeServers.get(port);
        if (serverSocket == null) {
            System.err.println("Server socket not found for port: " + port);
            return;
        }

        try {
            Path path = Paths.get(filePath);
            System.out.println("Started Advanced File Server. Serving '" + path.getFileName() + "' on port " + port);

            while (!serverSocket.isClosed()) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    System.out.println("Client connected: " + clientSocket.getInetAddress() + " for port " + port);
                    clientThreadPool.submit(new FileSenderHandler(clientSocket, filePath));
                } catch (SocketException e) {
                    // Socket was likely closed via stopFileServer
                    System.out.println("Server socket closed on port " + port);
                } catch (IOException e) {
                    System.err.println("Error accepting client connection on port " + port + ": " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("Error running file server on port " + port + ": " + e.getMessage());
        }
    }

    public void stopFileServer(int port) {
        ServerSocket serverSocket = activeServers.remove(port);
        availableFiles.remove(port);
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
                System.out.println("Stopped File Server on port " + port);
            } catch (IOException e) {
                System.err.println("Error closing server socket on port " + port + ": " + e.getMessage());
            }
        }
    }

    public void shutdown() {
        activeServers.keySet().forEach(this::stopFileServer);
        clientThreadPool.shutdownNow();
    }

    private static class FileSenderHandler implements Runnable {
        private final Socket clientSocket;
        private final String filePath;

        public FileSenderHandler(Socket clientSocket, String filePath) {
            this.clientSocket = clientSocket;
            this.filePath = filePath;
        }

        @Override
        public void run() {

            try (FileChannel fileChannel = FileChannel.open(Paths.get(filePath), StandardOpenOption.READ);
                    WritableByteChannel outChannel = Channels.newChannel(clientSocket.getOutputStream())) {

                Path path = Paths.get(filePath);
                String filename = path.getFileName().toString();
                // Send exactly one line for the header to maintain compatibility with
                // FileController
                String header = "Filename: " + filename + "\n";
                outChannel.write(ByteBuffer.wrap(header.getBytes(StandardCharsets.UTF_8)));

                long size = fileChannel.size();
                long position = 0;

                long startTime = System.currentTimeMillis();
                while (position < size) {
                    long transferred = fileChannel.transferTo(position, size - position, outChannel);
                    if (transferred <= 0) {
                        break;
                    }
                    position += transferred;
                }
                long duration = System.currentTimeMillis() - startTime;

                System.out.printf("Advanced zero-copy transfer completed: '%s' to %s (Size: %d bytes, Time: %d ms)%n",
                        filename, clientSocket.getInetAddress(), size, duration);

            } catch (IOException e) {
                System.err.println("Error sending file over NIO to client: " + e.getMessage());
            } finally {
                try {
                    clientSocket.close();
                } catch (IOException e) {
                    System.err.println("Error closing client socket: " + e.getMessage());
                }
            }
        }
    }
}
