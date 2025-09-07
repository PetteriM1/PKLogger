package pklogger;

import cn.nukkit.network.protocol.DataPacket;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.ConcurrentLinkedQueue;

public class Logger extends Thread {

    private File logFile;
    private final String logPath;
    private volatile boolean shutdown;
    private final ConcurrentLinkedQueue<String> logBuffer = new ConcurrentLinkedQueue<>();

    Logger(String logFile) {
        logPath = logFile;
        initialize();
        start();
    }

    void shutdown() {
        synchronized (this) {
            shutdown = true;
            interrupt();
        }
    }

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("y-M-d HH:mm:ss [");

    void print(boolean send, DataPacket pk) {
        logBuffer.add(DATE_FORMAT.format(new Date()) + (send ? "Send] " : "Receive] ") + pk.toString());
    }

    @Override
    public void run() {
        do {
            waitForMessage();
            flushBuffer(logFile);
        } while (!shutdown);
        flushBuffer(logFile);
        synchronized (this) {
            notify();
        }
    }

    private void initialize() {
        logFile = new File(logPath);
        if (!logFile.exists()) {
            try {
                logFile.createNewFile();
            } catch (IOException ignored) {}
        }
    }

    private void waitForMessage() {
        while (logBuffer.isEmpty()) {
            try {
                synchronized (this) {
                    wait(25000);
                }
                Thread.sleep(5);
            } catch (InterruptedException ignore) {}
        }
    }

    private void flushBuffer(File logFile) {
        try (Writer writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(logFile, true), StandardCharsets.UTF_8), 4096)) {
            while (!logBuffer.isEmpty()) {
                String message = logBuffer.poll();
                if (message != null) {
                    writer.write(message);
                    writer.write("\r\n");
                }
            }
            writer.flush();
        } catch (Exception ignored) {
        }
    }
}
