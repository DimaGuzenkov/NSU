package org.example.snake.game;

import org.example.snake.DiscoveredGame;
import org.example.snake.config.GameConfig;
import org.example.snake.messages.NetworkManager;
import org.example.snake.protocol.SnakesProto;
import org.example.snake.roles.NodeRole;
import org.example.snake.roles.OnRoleChangeListener;
import org.example.snake.roles.Role;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class GameManager implements OnRoleChangeListener {
    private Role player;
    private IGameListener listener;
    private final Map<DiscoveredGame, Long> discoveredGames = new ConcurrentHashMap<>();

    public GameManager(String playerName) throws IOException {
        var networkManager = new NetworkManager();
        networkManager.setGameManager(this);
        player = Role.createBeginingRole(networkManager, playerName, this);
        networkManager.start();
        player.start();
    }

    public void leaveGame() {
        player.leaveGame();
        player = player.changeRole(NodeRole.MENU);
        discoveredGames.clear();
        listener.leaveGame();
        player.start();
    }

    public void stop() {
        player.leaveGame();
        player.stop();
        player.stopNetworkManager();
    }

    public void createNewGame(GameConfig config) {
        player.setConfig(config);
        player = player.changeRole(NodeRole.MASTER);
//        player.start();
    }

    public void joinGame(DiscoveredGame game, SnakesProto.NodeRole role) {
        player.joinGame(game, role);
    }

    public void handleIncomingMessage(SnakesProto.GameMessage message, InetSocketAddress sender) {
//        System.out.println(message.getTypeCase() + " from " + sender);
        if (!message.hasDiscover() && !message.hasJoin() && !message.hasAnnouncement()) {
            player.updateNodeActivity(sender);
        }

        switch (message.getTypeCase()) {
            case STATE:
//                System.out.println(message.getState());
                player.handleStateMessage(message, sender);
                break;

            case STEER:
                player.handleSteerMessage(message, sender);
                break;

            case JOIN:
                player.handleJoinRequest(message.getJoin(), sender, message.getMsgSeq());
                break;

            case ANNOUNCEMENT:
                updateDiscoveredGames(message.getAnnouncement(), sender);
                break;

            case ACK:
                player.handleAckMessage(message);
                break;

            case ROLE_CHANGE:
                System.out.println("Sender " + message.getRoleChange().getSenderRole() + " r " + message.getRoleChange().getReceiverRole());
                player.handleRoleChange(message, sender);
                break;

            case ERROR:
                player.handleErrorMessage(message);
                break;

            case DISCOVER:
                player.handleDiscover(sender);
                break;

            case PING:
                player.handlePing(message, sender);
                break;
        }
    }

//    private void handleAckMessage(SnakesProto.GameMessage message, InetSocketAddress sender) {
//        player.handleAckMessage(message);
//    }

    public void sendSteerCommand(SnakesProto.Direction direction) {
        player.sendSteerMessage(direction);
    }

    private void updateDiscoveredGames(SnakesProto.GameMessage.AnnouncementMsg announcement, InetSocketAddress sender) {
        if (sender.equals(player.getMyAddress())) return;

        discoveredGames.clear();
        for (SnakesProto.GameAnnouncement game : announcement.getGamesList()) {
            discoveredGames.put(new DiscoveredGame(
                    game.getGameName(),
                    sender,
                    game.getPlayers().getPlayersCount(),
                    GameConfig.fromProtobuf(game.getConfig())
            ), System.currentTimeMillis());
        }
    }

    public boolean isGameRunning() {
        return player.getRole() != NodeRole.MENU;
    }

    public SnakesProto.GameState getGameState() {
        return player.getState() != null ? player.getState().toProtobuf() : null;
    }

    public List<DiscoveredGame> getDiscoveredGames() {
        return new ArrayList<>(discoveredGames.keySet());
    }

    public int getPlayerId() {
        return player.getPlayerId();
    }

    public String getPlayerName() {
        return player.getPlayerName();
    }

    public GameConfig getConfig() {
        return player.getConfig();
    }

    public SnakesProto.NodeRole getCurrentRole() {
        return player.getRole().toProtobuf();
    }

    public void setListener(IGameListener listener) {
        this.listener = listener;
    }

    @Override
    public void onRoleChangeRequest(NodeRole newRole) {
        if (newRole == player.getRole()) return;
        player = player.changeRole(newRole);
        player.start();
    }
}