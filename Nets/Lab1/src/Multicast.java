import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Multicast {

    private static final int DEFAULT_PORT = 8888;
    private static final long UPDATE_INTERVAL_MS = 1000;
    private static final long TIMEOUT_MS = 3 * UPDATE_INTERVAL_MS;
    private static final String MESSAGE_PREFIX = "ALIVE:";

    private final InetAddress group;
    private final int port;
    private final int local_port;
    private final NetworkInterface networkInterface;
    private final Map<String, Long> aliveNodes = new ConcurrentHashMap<>();
    private MulticastSocket sender;
    private MulticastSocket receiver;
    private ScheduledExecutorService executor;

    public Multicast(String groupAddress, int port, int lport) throws Exception {
        this.group = InetAddress.getByName(groupAddress);
        if (!group.isMulticastAddress()) {
            throw new IllegalArgumentException("Not a multicast address: " + group);
        }

        this.port = port;
        local_port = lport;
        this.networkInterface = findNetworkInterface();

        System.out.println("Using network interface: " + networkInterface.getName());
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: java MulticastDiscovery <multicastAddress> [port]");
            System.exit(1);
        }

        String groupAddress = args[0];
        int port = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_PORT;
        int lport = args.length > 2 ? Integer.parseInt(args[2]) : DEFAULT_PORT;

        try {
            Multicast discovery = new Multicast(groupAddress, port, lport);
            discovery.start();
            Runtime.getRuntime().addShutdownHook(new Thread(discovery::stop));
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    private NetworkInterface findNetworkInterface() throws SocketException {
        List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
        List<NetworkInterface> suitableInterfaces = new ArrayList<>();

        for (NetworkInterface iface : interfaces) {
            if (iface.isUp() && !iface.isLoopback() && iface.supportsMulticast()) {
                suitableInterfaces.add(iface);
            }
        }

        suitableInterfaces.sort(Comparator.comparing(NetworkInterface::getName));

        if (!suitableInterfaces.isEmpty()) {
            NetworkInterface selectedInterface = suitableInterfaces.get(0);
            System.out.println("Selected network interface: " + selectedInterface.getName());
            return selectedInterface;
        }

        throw new IllegalStateException("No suitable network interface found");
    }

    public void start() throws Exception {
        setupSocket();
        executor = Executors.newScheduledThreadPool(2);
        executor.scheduleAtFixedRate(this::sendAlive, 0, UPDATE_INTERVAL_MS, TimeUnit.MILLISECONDS);
        executor.scheduleAtFixedRate(this::checkAliveNodes, 0, UPDATE_INTERVAL_MS, TimeUnit.MILLISECONDS);
        new Thread(this::receiveMessages).start();
    }

    private void setupSocket() throws Exception {
//        socket = new MulticastSocket(null);
//        socket.setReuseAddress(true);
        sender = new MulticastSocket(local_port);
        receiver = new MulticastSocket(port);
        System.out.println("SO_REUSEADDR set to: " + sender.getReuseAddress());

//        socket.bind(new InetSocketAddress(local_port));
        System.out.println("Bound to port: " + local_port);

        sender.setNetworkInterface(networkInterface);
        receiver.setNetworkInterface(networkInterface);
        receiver.joinGroup(new InetSocketAddress(group, port), networkInterface);
        System.out.println("Joined multicast group: " + group + ":" + port);
    }

    private void sendAlive() {
        try {
//            String message = MESSAGE_PREFIX + instanceId + ":" + processId;
            byte[] buffer = MESSAGE_PREFIX.getBytes();
            DatagramPacket packet = new DatagramPacket(buffer, buffer.length, group, port);
            sender.send(packet);
//            System.out.println("Sent: " + message);
        } catch (Exception e) {
            System.err.println("Error sending message: " + e.getMessage());
        }
    }

    private void receiveMessages() {
        byte[] buffer = new byte[1024];
        while (!receiver.isClosed()) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                receiver.receive(packet);
                String receivedMessage = new String(packet.getData(), 0, packet.getLength());
//                System.out.println("Received: " + receivedMessage + " from " + packet.getAddress() + ":" + packet.getPort());

                if (receivedMessage.equals(MESSAGE_PREFIX)) {
                    String uniqueKey = packet.getAddress().toString() + ":" + packet.getPort();
//                    System.out.println("Recieved " + uniqueKey);
//                    printAliveNodes();
                    if (!aliveNodes.containsKey(uniqueKey)){
                        aliveNodes.put(uniqueKey, System.currentTimeMillis());
                        printAliveNodes();
                    } else{
                        aliveNodes.put(uniqueKey, System.currentTimeMillis());
                    }

//                    System.out.println("Added to alive nodes: " + uniqueKey);
                }
            } catch (SocketTimeoutException ignored) {
            } catch (Exception e) {
                if (!receiver.isClosed()) {
                    System.err.println("Error receiving message: " + e.getMessage());
                }
            }
        }
    }

    private void checkAliveNodes() {
        long currentTime = System.currentTimeMillis();
        Set<String> toRemove = new HashSet<>();

        aliveNodes.forEach((key, time) -> {
            if (currentTime - time > TIMEOUT_MS) {
                toRemove.add(key);
                System.out.println("Removing inactive node: " + key);
            }
        });

        if (!toRemove.isEmpty()) {
            toRemove.forEach(aliveNodes::remove);
            printAliveNodes();
        }
    }

    private void printAliveNodes() {
        System.out.println("Active instances: " + aliveNodes.keySet());
        System.out.println("Total active: " + aliveNodes.size());
    }

    public void stop() {
        System.out.println("Shutting down instance: ");
        if (executor != null) {
            executor.shutdown();
        }
        if (receiver != null) {
            try {
                receiver.leaveGroup(new InetSocketAddress(group, port), networkInterface);
                System.out.println("Left multicast group");
            } catch (Exception e) {
                System.err.println("Error leaving group: " + e.getMessage());
            }
            receiver.close();
            System.out.println("Socket closed");
        }
        if (sender != null) {
            sender.close();
            System.out.println("Socket closed");
        }
    }
}