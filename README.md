# 🚀 PeerLink - Advanced P2P File Sharing

PeerLink is a high-performance, peer-to-peer file sharing application that allows users to share files directly between devices over their local network or via port forwarding using a simple invite code system.

Built with an **Advanced Java NIO Backend** and a **Next.js Frontend**, PeerLink prioritizes speed, concurrency, and security.

## 🌟 Key Features

* **⚡ Zero-Copy File Transfer**: Powered by `java.nio.channels.FileChannel.transferTo()`, bypassing user-space memory entirely for blazing-fast transfers.
* **🌐 Concurrent Downloads**: Utilizes a highly optimized `ExecutorService` (Cached Thread Pool) allowing multiple clients to download the exact same file simultaneously using the same invite code.
* **🔒 Thread-Safe Architecture**: Fully thread-safe backend utilizing `ConcurrentHashMap`.
* **🔥 Modern Frontend**: Built with React, Next.js, and TailwindCSS for a seamless drag-and-drop user experience.
* **🛡️ Smart IPv4/IPv6 Binding**: Bypasses common `localhost` resolution conflicts on modern OSes.

## 📂 Project Structure

- `src/main/java/p2p`: Java backend code
  - `App.java`: Main application entry point
  - `controller/`: HTTP handlers and Multipart Parsing
  - `service/`: Advanced NIO Socket services and thread pools
  - `utils/`: Utility classes for port allocation
- `ui/`: Next.js frontend application
  - `src/app/page.tsx`: Main routing and UI components
  - `next.config.js`: API Proxies

## 🛠️ Prerequisites

- Java 17+ (for the backend)
- Node.js 18+ and npm (for the frontend)
- Docker (optional)

## 🚀 Getting Started

### 🐳 The Easy Way (Docker)

```bash
docker-compose up --build -d
```
*Note: Due to Docker's networking, you may need to map the dynamic port range (`49152-65535`) if you expand this to external clients.*

### 💻 Manual Local Setup

#### 1. Backend Setup

1. Build the Java project:
   ```bash
   mvn clean package
   ```
   *(If you don't have Maven, you can compile `src/main/java/p2p/**/*.java` directly using `javac`)*

2. Run the backend server:
   ```bash
   java -jar target/p2p-1.0-SNAPSHOT.jar
   ```

   The backend API server will start on **port 8081**.

#### 2. Frontend Setup

1. Install dependencies:
   ```bash
   cd ui
   npm install
   ```

2. Run the development server:
   ```bash
   npm run dev
   ```

   The frontend will be available at [http://localhost:3000](http://localhost:3000).

## ⚙️ How It Works

1. **File Upload**:
   - User drags and drops a file in the UI.
   - The file is uploaded to the Java backend via `/api/upload`.
   - The backend stores the file temporarily, dynamically assigns a unique unused port (between `49152` and `65535`) as the **invite code**, and starts a highly-concurrent `ServerSocket` loop.

2. **File Sharing**:
   - The user shares the invite code (port) with another user.

3. **File Download**:
   - The recipient enters the invite code.
   - The Next.js API acts as a secure proxy, hitting `/api/download/{port}`.
   - The Java backend initiates a blazing-fast **Zero-Copy** file transfer over the raw TCP socket directly to the client, without bringing the byte array into JVM memory.

## 🏗️ Architecture Design

```mermaid
classDiagram
    %% Frontend Components
    class NextJSApp {
        +handleFileUpload()
        +handleFileDownload()
    }

    %% Backend Components
    class App {
        +main()
    }
    
    class FileController {
        +UploadHandler
        +DownloadHandler
        +MultipartParser
    }
    
    class FileSharer {
        +ConcurrentHashMap availableFiles
        +ConcurrentHashMap activeServers
        +ExecutorService clientThreadPool
        +offerFile()
        +startFileServer()
        +stopFileServer()
    }
    
    class FileSenderHandler {
        +FileChannel.transferTo()
        +run()
    }

    %% Relationships
    NextJSApp --> FileController : HTTP Proxy
    FileController --> FileSharer : Provisions Port
    FileSharer --> FileSenderHandler : Spawns NIO Thread
```

## 🔐 Security & Production Readiness

While this application is highly optimized for performance using Java NIO, consider the following before deploying to production:
- **Rate-Limiting**: Add robust rate-limiting and maximum file-size restrictions.
- **TLS/HTTPS**: Put the Java API behind a reverse proxy (like Nginx) handling SSL termination.
- **Port Security**: Ensure your VPS firewall only allows Next.js to access ports `49152-65535`.

## 📜 License

MIT License
