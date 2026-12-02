package org.example.snake.roles;

import org.example.snake.DiscoveredGame;
import org.example.snake.game.GameState;
import org.example.snake.messages.NetworkManager;
import org.example.snake.protocol.SnakesProto;

import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;

public class MenuPlayer extends Role{
    private NodeRole newRole;

    public MenuPlayer(NetworkManager networkManager, String playerName, OnRoleChangeListener listener) {
        super(null, networkManager, 0, playerName, listener, null);
        role = NodeRole.MENU;
    }

    public void handleRoleChange(SnakesProto.GameMessage message, InetSocketAddress sender) { }

    @Override
    public GameState getState() {
        return null;
    }

    @Override
    public void joinGame(DiscoveredGame game, SnakesProto.NodeRole role) {
        masterAddress = game.getMasterAddress();
        newRole = NodeRole.fromProtobuf(role);
        config = game.getConfig();

        System.out.println("Присоединяемся к игре: " + game.getGameName() + " как " + role + " к " + masterAddress);
        networkManager.sendJoinMessage(playerName, game.getGameName(), role, masterAddress);
    }

    @Override
    public void start() {
        scheduler.scheduleAtFixedRate(networkManager::sendDiscoverMessage, 0, 2, TimeUnit.SECONDS);
        scheduler.scheduleAtFixedRate(this::resendMessages, 100, 100, TimeUnit.MILLISECONDS);
    }

    @Override
    public void handleAckMessage(SnakesProto.GameMessage message) {
        if (newRole == null) {
            return;
        }

        super.handleAckMessage(message);
        playerId = message.getReceiverId();
        System.out.println("My id " + playerId);
        listener.onRoleChangeRequest(newRole);
    }
}
