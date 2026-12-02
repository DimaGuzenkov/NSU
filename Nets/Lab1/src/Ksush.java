import java.io.IOException;
import java.net.*;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Ksush {
    private static int PORT;
    private static final long HEARTBEAT_INTERVAL_MS = 5000;
    private static final long TIMEOUT_MS = 15000;
    private static final String MESSAGE = "ALIVE";

    private final InetAddress group;
    private final MulticastSocket socket;
    private final Map<InetAddress, Long> aliveHosts = Collections.synchronizedMap(new HashMap<>());
    private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(2);

    public Ksush(String multicastAddress, int port) throws IOException {
        PORT = port;
        group = InetAddress.getByName(multicastAddress);
        socket = new MulticastSocket(PORT);

        if (group instanceof Inet6Address) {
            System.out.println("Using IPv6 multicast");
        } else {
            System.out.println("Using IPv4 multicast");
        }

        socket.joinGroup(new InetSocketAddress(group, PORT), NetworkInterface.getByInetAddress(getLocalAddress()));

        socket.setLoopbackMode(false);
        startSending();
        startReceiving();
        startTimeoutChecker();
    }

    public static void main(String[] args) throws IOException, InterruptedException {
//        String multicastDiscovery = args[0];
        int port = Integer.parseInt(args[0]);
        Ksush md = new Ksush("224.0.2.10", port);
//        MulticastDiscovery md = new MulticastDiscovery("ff02::1");

        md.getLocalAddress();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            md.close();
            System.out.println("shutting down.");
        }));
        System.out.println("Discovery started");
        Thread.currentThread().join();
    }

    InetAddress getLocalAddress() throws SocketException {
        Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
        while (interfaces.hasMoreElements()) {
            NetworkInterface ni = interfaces.nextElement();
            Enumeration<InetAddress> addresses = ni.getInetAddresses();
            while (addresses.hasMoreElements()) {
                InetAddress addr = addresses.nextElement();
//                System.out.println(addr);
                if (!addr.isLoopbackAddress() && !addr.isLinkLocalAddress()) {
                    System.out.println(String.valueOf(addr));
                    return addr;
                }
            }
        }
        throw new SocketException("No ok address found(");
    }

    private void startSending() {
        executor.scheduleAtFixedRate(() -> {
            try {
                byte[] buf = MESSAGE.getBytes();
                DatagramPacket packet = new DatagramPacket(buf, buf.length, group, PORT);
                socket.send(packet);
                System.out.println("Sent heartbeat from " + PORT);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }, 0, HEARTBEAT_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    private void startReceiving() {
        new Thread(() -> {
            byte[] buf = new byte[256];
            while (true) {
                System.out.println("recive");
                DatagramPacket packet = new DatagramPacket(buf, buf.length);
                try {
                    socket.receive(packet);
                    InetAddress sender = packet.getAddress();
                    long now = System.currentTimeMillis();
                    aliveHosts.put(sender, now);
                    if(aliveHosts.containsKey(sender)) {
                        printAliveHosts();
                    }
                    System.out.println("Received from " + packet.getSocketAddress());
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }).start();
    }
    private void printAliveHosts() {
        synchronized (aliveHosts) {
            if (aliveHosts.isEmpty()) {
                System.out.println("No copies");
            } else {
                System.out.println("Alive copies:");
                for (InetAddress addr : aliveHosts.keySet()){
                    System.out.println(addr.getHostAddress());
                };
            }
        }
    }
    void close() {
        executor.shutdownNow();
        try {
            socket.leaveGroup(new InetSocketAddress(group, PORT), NetworkInterface.getByInetAddress(getLocalAddress()));
        } catch (IOException e) {
            e.printStackTrace();
        }
        socket.close();
    }

    private void startTimeoutChecker() {
        executor.scheduleAtFixedRate(() -> {
            long now = System.currentTimeMillis();
            boolean changed = false;
            synchronized (aliveHosts) {
                Iterator<Map.Entry<InetAddress, Long>> it = aliveHosts.entrySet().iterator();
                while (it.hasNext()) {
                    Map.Entry<InetAddress, Long> entry = it.next();
                    if (now - entry.getValue() > TIMEOUT_MS) {
                        it.remove();
                        changed = true;
                    }
                }
            }
            if (changed) {
                printAliveHosts();
            }
        }, 0, HEARTBEAT_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }



}
