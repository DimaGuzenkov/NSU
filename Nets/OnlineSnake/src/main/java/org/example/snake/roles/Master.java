package org.example.snake.roles;

import org.example.snake.DiscoveredGame;
import org.example.snake.config.GameConfig;
import org.example.snake.entities.Player;
import org.example.snake.game.GameEngine;
import org.example.snake.game.GameState;
import org.example.snake.messages.NetworkManager;
import org.example.snake.protocol.SnakesProto;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class Master extends Role {
    private final GameEngine gameEngine;

    private final Map<InetSocketAddress, Integer> playersAddress = new ConcurrentHashMap<>();
    private final Map<Integer, SnakesProto.Direction> pendingDirections = new ConcurrentHashMap<>();
    private int maxId = 0;

    public Master(GameConfig config, NetworkManager networkManager, int playerId, String playerName,
                  OnRoleChangeListener listener, GameState state){
        super(config, networkManager, playerId, playerName, listener, null);
//        this.masterAddress = null;
        role = NodeRole.MASTER;
        gameEngine = new GameEngine(config);
        gameEngine.setState(state);
    }

    public Master(GameConfig config, NetworkManager networkManager, String playerName, OnRoleChangeListener listener){
        super(config, networkManager, 0, playerName, listener, null);
        playerId = generateNewPlayerId();
        role = NodeRole.MASTER;
        gameEngine = new GameEngine(config);
//        masterAddress = null;

        Player player = new Player(playerId, playerName, new InetSocketAddress("", 0), role.toProtobuf(), SnakesProto.PlayerType.HUMAN);
        gameEngine.addPlayer(player);
        startScheduledTasks();
    }

    private void updatePlayers() {
        var masterId = 0;
        System.out.println("My id as master " + playerId);
        System.out.println("My address as master " + (myAddress == null ? "null" : myAddress));
        for (var player: gameEngine.getState().getPlayers()){
            System.out.println(player);
            var address = player.getAddress();
            if (address == null) {
                masterId = player.getId();
                continue;
            }

            if (address.equals(myAddress)){
                player.setRole(SnakesProto.NodeRole.MASTER);
                continue;
            }

            if (player.getRole() == SnakesProto.NodeRole.MASTER) {
                masterId = player.getId();
                continue;
            }

//            if (address.equals(masterAddress) && player.getRole() == SnakesProto.NodeRole.MASTER){
//                masterId = player.getId();
//                continue;
//            }
//
//            if (address.equals(new InetSocketAddress("", 0)) && player.getRole() == SnakesProto.NodeRole.MASTER) {
//                masterId = player.getId();
//                continue;
//            }
//            networkManager.addPlayerAddress(player.getId(), address);
            playersAddress.put(address, player.getId());
            networkManager.sendRoleChangeMessage(player.getId(), address, SnakesProto.NodeRole.MASTER, player.getRole());
        }

        gameEngine.removePlayer(masterId);
    }

    private void startScheduledTasks() {
        scheduler.scheduleAtFixedRate(this::checkNodeActivity, 0, config.getStateDelayMs() / 5, TimeUnit.MILLISECONDS);
        scheduler.scheduleAtFixedRate(this::updateGame, 0, config.getStateDelayMs(), TimeUnit.MILLISECONDS);
        scheduler.scheduleAtFixedRate(this::resendMessages, config.getStateDelayMs() / 10, config.getStateDelayMs() / 10, TimeUnit.MILLISECONDS);
        scheduler.scheduleAtFixedRate(() ->
        {System.out.println("Anounce");
                networkManager.sendGameAnnouncement(createGameAnnouncement());},
                0, 1, TimeUnit.SECONDS);
    }

    private void updateGame() {
        try {
            var deads = gameEngine.update(new HashMap<>(pendingDirections));
            pendingDirections.clear();

            var deputyIsDead = false;
            var masterIsDead = false;
            for (var player: deads) {
                if (player.getId() == playerId)
                    masterIsDead = true;
                else if (player.getAddress().equals(deputyAddress))
                {
                    deputyIsDead = true;
                } else {
                    networkManager.sendRoleChangeMessage(player.getId(), player.getAddress(), role.toProtobuf(), SnakesProto.NodeRole.VIEWER);
                }
            }

            if (deputyIsDead)
                selectNewDeputy();

            updateDeputyFromState(gameEngine.getState().toProtobuf());
            if (deputyAddress == null) {
                selectNewDeputy();
            }

            SnakesProto.GameState state = gameEngine.getState().toProtobuf();

            if (state.getStateOrder() != lastStateOrder) {
                lastStateOrder = state.getStateOrder();
                var map = new HashMap<Integer, InetSocketAddress>();
                for (var player: gameEngine.getState().getPlayers()) {
                    if (player.getRole() != SnakesProto.NodeRole.MASTER) {
                        map.put(player.getId(), player.getAddress());
                    }
                }

                networkManager.broadcastState(state, playerId, map);
            }

            if (masterIsDead) {
                if (deputyAddress == null) {
                    listener.leaveGame();
                } else {
                    masterAddress = deputyAddress;
                    System.out.println("Master is dead");
                    networkManager.sendRoleChangeMessage(playersAddress.get(deputyAddress), deputyAddress, SnakesProto.NodeRole.VIEWER, SnakesProto.NodeRole.MASTER);
                    listener.onRoleChangeRequest(NodeRole.VIEWER);
                }
            }

        } catch (Exception e) {
            System.err.println("Ошибка при обновлении игры: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void handleJoinRequest(SnakesProto.GameMessage.JoinMsg joinMsg, InetSocketAddress sender, long msgSeq) {
        System.out.println("Обработка запроса присоединения от " + sender + ", имя: " + joinMsg.getPlayerName());

        if (!gameEngine.canAcceptNewPlayers()) {
            networkManager.sendError("Нет места для новых игроков", sender);
            return;
        }

        int newPlayerId = generateNewPlayerId();
        Player newPlayer = new Player(newPlayerId, joinMsg.getPlayerName(), sender,
                joinMsg.getRequestedRole(), SnakesProto.PlayerType.HUMAN);

        boolean success = gameEngine.addPlayer(newPlayer);
        if (success) {
            networkManager.sendAck(msgSeq, playerId, newPlayerId, sender);
//            networkManager.addPlayerAddress(newPlayerId, sender);
            playersAddress.put(sender, newPlayerId);
            updateNodeActivity(sender);

            System.out.println("Игрок " + joinMsg.getPlayerName() + " присоединился с ID: " + newPlayerId);

            if (deputyAddress == null && newPlayer.getRole() == SnakesProto.NodeRole.NORMAL) {
                appointDeputy(newPlayerId, sender);
            }
        } else {
            networkManager.sendError("Не удалось добавить игрока", sender);
            System.err.println("Не удалось добавить игрока " + joinMsg.getPlayerName());
        }
    }

    @Override
    public void handlePing(SnakesProto.GameMessage message, InetSocketAddress sender) {
        updateNodeActivity(sender);
        networkManager.sendAck(message.getMsgSeq(), playerId, message.getSenderId(), sender);
    }

    @Override
    public void handleDiscover(InetSocketAddress sender) {
        networkManager.sendGameAnnouncement(createGameAnnouncement(), sender);
    }

    @Override
    public void sendSteerMessage(SnakesProto.Direction direction) {
        pendingDirections.put(playerId, direction);
    }

    @Override
    public void handleSteerMessage(SnakesProto.GameMessage message, InetSocketAddress sender) {
        pendingDirections.put(playersAddress.get(sender), message.getSteer().getDirection());
        networkManager.sendAck(message.getMsgSeq(), playerId, message.getSenderId(), sender);
    }

    @Override
    public void handleRoleChange(InetSocketAddress sender, SnakesProto.NodeRole role) {
        var player = findPlayer(sender);
        if (player != null){
            if (player.getRole() == SnakesProto.NodeRole.DEPUTY) {
                selectNewDeputy();
            }
            player.setRole(role);
            gameEngine.getState().getSnakeByPlayerId(player.getId()).setState(SnakesProto.GameState.Snake.SnakeState.ZOMBIE);
        }
    }

    @Override
    public void start() {
        updatePlayers();
        updateId();
        startScheduledTasks();
    }

    private void updateId() {
        for (var player: gameEngine.getState().getPlayers()) {
            if (player.getId() > maxId)
                maxId = player.getId();
        }
    }

//    @Override
//    public void updateNodeActivity(InetSocketAddress address) {
//        if (myAddress == null && findPlayer(address) == null) {
//            myAddress = address;
//            gameEngine.getState().getPlayer(playerId).setAddress(address);
//            System.out.println("My master address " + myAddress);
//        }
//        super.updateNodeActivity(address);
//    }

    private Player findPlayer(InetSocketAddress address) {
        for (var player: gameEngine.getState().getPlayers()) {
            if (player.getAddress().equals(address)) {
                return player;
            }
        }

        return null;
    }

    protected void checkNodeActivity(List<InetSocketAddress> adds) {
        boolean deputyDisconnected = false;
        for (var address: adds){
            Integer playerId = playersAddress.get(address);
            if (playerId != null) {
                System.out.println("Игрок " + playerId + " отключился по таймауту");

                Player player = gameEngine.getState().getPlayer(playerId);
                if (player != null && player.getRole() == SnakesProto.NodeRole.DEPUTY) {
                    deputyDisconnected = true;
                }

                gameEngine.getState().getSnakeByPlayerId(playerId).setState(SnakesProto.GameState.Snake.SnakeState.ZOMBIE);
                gameEngine.removePlayer(playerId);
                playersAddress.remove(address);
//                networkManager.removePlayerAddress(playerId);
            }
        }

        if (deputyDisconnected) {
            selectNewDeputy();
        }
    }


    private void appointDeputy(int playerId, InetSocketAddress address) {
        Player player = gameEngine.getState().getPlayer(playerId);
        if (player != null) {
            player.setRole(SnakesProto.NodeRole.DEPUTY);
            deputyAddress = address;
            System.out.println("Назначен новый депутат: " + player.getName());

            networkManager.sendRoleChangeMessage(playerId, address,
                    SnakesProto.NodeRole.MASTER, SnakesProto.NodeRole.DEPUTY);
        }
    }

    private void selectNewDeputy() {
        for (Player player : gameEngine.getState().getPlayers()) {
            if (player.getRole() == SnakesProto.NodeRole.NORMAL && player.getId() != playerId) {
//                InetSocketAddress address = networkManager.getPlayerAddress(player.getId());
                var address = player.getAddress();
                if (address != null) {
                    appointDeputy(player.getId(), address);
                    break;
                }
            }
        }

//        if (deputyAddress == null) {
//            System.out.println("Не удалось выбрать нового депутата");
//        }
    }

    private SnakesProto.GameAnnouncement createGameAnnouncement() {
        return SnakesProto.GameAnnouncement.newBuilder()
                .setGameName("Игра-" + playerName)
                .setConfig(config.toProtobuf())
                .setPlayers(gameEngine.getState().getPlayersProto())
                .setCanJoin(gameEngine.canAcceptNewPlayers())
                .build();
    }

    private int generateNewPlayerId() {
        return ++maxId;
    }

    public GameState getState() {
        return gameEngine.getState();
    }
}
