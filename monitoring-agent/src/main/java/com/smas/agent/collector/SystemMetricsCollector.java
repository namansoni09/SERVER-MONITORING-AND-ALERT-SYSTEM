package com.smas.agent.collector;

import com.smas.agent.model.MetricSnapshot;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.time.Instant;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.software.os.OSFileStore;
import oshi.software.os.OperatingSystem;

/**
 * Collects real-time CPU, RAM, disk, network latency, and OS uptime metrics via OSHI.
 */
public class SystemMetricsCollector {

    private static final Logger log = LoggerFactory.getLogger(SystemMetricsCollector.class);

    private final SystemInfo systemInfo;
    private final HardwareAbstractionLayer hardware;
    private final OperatingSystem os;
    private final CentralProcessor processor;
    private final String serverName;
    private final String latencyHost;
    private final int latencyPort;
    private final int latencyTimeoutMs;

    private long[] previousCpuTicks;

    public SystemMetricsCollector(
            String serverName, String latencyHost, int latencyPort, int latencyTimeoutMs) {
        this.systemInfo = new SystemInfo();
        this.hardware = systemInfo.getHardware();
        this.os = systemInfo.getOperatingSystem();
        this.processor = hardware.getProcessor();
        this.serverName = serverName;
        this.latencyHost = latencyHost;
        this.latencyPort = latencyPort;
        this.latencyTimeoutMs = latencyTimeoutMs;
        this.previousCpuTicks = processor.getSystemCpuLoadTicks();
    }

    /**
     * Collects a complete metric snapshot from the local machine.
     */
    public MetricSnapshot collect() {
        double cpuUsage = collectCpuUsage();

        GlobalMemory memory = hardware.getMemory();
        long totalMemory = memory.getTotal();
        long availableMemory = memory.getAvailable();
        long usedMemory = Math.max(0L, totalMemory - availableMemory);
        double memoryUsage = totalMemory > 0 ? roundTwoDecimals((usedMemory * 100.0) / totalMemory) : 0.0;

        long[] diskStats = collectDiskStats();
        long totalDisk = diskStats[0];
        long usedDisk = diskStats[1];
        double diskUsage = totalDisk > 0 ? roundTwoDecimals((usedDisk * 100.0) / totalDisk) : 0.0;

        Double latencyMs = measureNetworkLatency();
        boolean networkAvailable = latencyMs != null;

        String hostname = resolveHostname();
        String ipAddress = resolveLocalIpAddress();
        String operatingSystem = os.toString();
        long uptimeSeconds = os.getSystemUptime();

        return new MetricSnapshot(
                serverName,
                hostname,
                ipAddress,
                operatingSystem,
                cpuUsage,
                totalMemory,
                usedMemory,
                memoryUsage,
                totalDisk,
                usedDisk,
                diskUsage,
                networkAvailable,
                latencyMs,
                uptimeSeconds,
                Instant.now());
    }

    private synchronized double collectCpuUsage() {
        // OSHI calculates CPU load between two tick arrays separated by a brief interval.
        if (previousCpuTicks == null) {
            previousCpuTicks = processor.getSystemCpuLoadTicks();
            sleepQuietly(500);
        }
        long[] currentTicks = processor.getSystemCpuLoadTicks();
        double load = processor.getSystemCpuLoadBetweenTicks(previousCpuTicks);
        if (Double.isNaN(load) || load < 0.0) {
            sleepQuietly(500);
            currentTicks = processor.getSystemCpuLoadTicks();
            load = processor.getSystemCpuLoadBetweenTicks(previousCpuTicks);
        }
        previousCpuTicks = currentTicks;
        double percent = Math.max(0.0, Math.min(100.0, load * 100.0));
        return roundTwoDecimals(percent);
    }

    private long[] collectDiskStats() {
        long total = 0L;
        long usable = 0L;
        Set<String> seenMounts = new HashSet<>();

        for (OSFileStore store : os.getFileSystem().getFileStores()) {
            long storeTotal = store.getTotalSpace();
            if (storeTotal <= 0) {
                continue;
            }
            String key = store.getMount();
            if (key != null && !seenMounts.add(key)) {
                continue;
            }
            total += storeTotal;
            usable += Math.max(0L, store.getUsableSpace());
        }

        long used = Math.max(0L, total - usable);
        return new long[] {total, used};
    }

    private Double measureNetworkLatency() {
        if (latencyHost == null || latencyHost.isBlank()) {
            return null;
        }
        long startNanos = System.nanoTime();
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(latencyHost, latencyPort), latencyTimeoutMs);
            double elapsedMs = (System.nanoTime() - startNanos) / 1_000_000.0;
            return roundTwoDecimals(elapsedMs);
        } catch (IOException ex) {
            log.debug("TCP latency probe to {}:{} failed: {}", latencyHost, latencyPort, ex.getMessage());
            return null;
        }
    }

    private String resolveHostname() {
        String host = os.getNetworkParams().getHostName();
        if (host != null && !host.isBlank()) {
            return host;
        }
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (IOException ex) {
            return "unknown-host";
        }
    }

    private String resolveLocalIpAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (!iface.isUp() || iface.isLoopback() || iface.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
            return InetAddress.getLocalHost().getHostAddress();
        } catch (IOException ex) {
            return "127.0.0.1";
        }
    }

    private static double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
